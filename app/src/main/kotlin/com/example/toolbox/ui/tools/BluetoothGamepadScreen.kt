package com.example.toolbox.ui.tools

import com.example.toolbox.ui.main.Tool

import com.example.toolbox.ui.theme.toolboxScreenBackground

import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.example.toolbox.ui.theme.CircleShape
import com.example.toolbox.ui.theme.HorizontalHexagonShape
import com.example.toolbox.ui.theme.currentHexagonIconButtons
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.toolbox.ui.theme.ToolboxTheme
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// =================================================================================================
// Gamepad input actions abstraction (keeps UI previewable and decoupled from ViewModel)
// =================================================================================================

/** All input the gamepad UI can emit. Implemented by [BluetoothRemoteViewModel] in production. */
interface GamepadInputActions {
  fun setButton(button: GamepadButton, pressed: Boolean)
  fun updateDpad(previous: Set<GamepadButton>, current: Set<GamepadButton>) {
    for (button in previous - current) {
      setButton(button, false)
    }
    for (button in current - previous) {
      setButton(button, true)
    }
  }
  fun setLeftJoystick(x: Float, y: Float)
  fun setRightJoystick(x: Float, y: Float)
}

private class ViewModelGamepadActions(private val vm: BluetoothRemoteViewModel) : GamepadInputActions {
  override fun setButton(button: GamepadButton, pressed: Boolean) = vm.setGamepadButton(button, pressed)
  override fun updateDpad(previous: Set<GamepadButton>, current: Set<GamepadButton>) = vm.setGamepadDpad(current)
  override fun setLeftJoystick(x: Float, y: Float) = vm.setLeftJoystick(x, y)
  override fun setRightJoystick(x: Float, y: Float) = vm.setRightJoystick(x, y)
}

internal object NoOpGamepadActions : GamepadInputActions {
  override fun setButton(button: GamepadButton, pressed: Boolean) = Unit
  override fun setLeftJoystick(x: Float, y: Float) = Unit
  override fun setRightJoystick(x: Float, y: Float) = Unit
}

// =================================================================================================
// Entry point
// =================================================================================================

private const val GAMEPAD_PREFS_NAME = "bluetooth_gamepad_prefs"
private const val PREF_FLIP_ABXY = "flip_abxy"

@Composable
private fun GamepadFlipAbxyToolbarButton(
  flipped: Boolean,
  onToggle: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  IconToggleButton(
    checked = flipped,
    onCheckedChange = {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      onToggle()
    },
    colors = IconButtonDefaults.iconToggleButtonColors(
      contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
      checkedContentColor = MaterialTheme.colorScheme.primary,
    ),
    modifier = Modifier.testTag("bt_gamepad_flip_abxy"),
  ) {
    Icon(
      imageVector = Icons.Default.SwapHoriz,
      contentDescription = if (flipped) {
        "Flip AB/XY buttons (flipped)"
      } else {
        "Flip AB/XY buttons"
      },
    )
  }
}

@Composable
fun BluetoothGamepadScreen(modifier: Modifier = Modifier) {
  val haptic = LocalHapticFeedback.current
  if (LocalInspectionMode.current) {
    var previewDemoConnected by remember { mutableStateOf(false) }
    var previewFlipAbxy by remember { mutableStateOf(true) }
    Column(
      modifier = modifier
        .fillMaxSize()
        .toolboxScreenBackground(MaterialTheme.colorScheme.background)
        .testTag("bt_gamepad_screen"),
    ) {
      BluetoothToolToolbar(
        title = Tool.BLUETOOTH_GAMEPAD.title,
        subtitle = if (previewDemoConnected) {
          "Connected • Demo Gamepad (HID Simulator)"
        } else {
          "Select a paired device or tap + to add"
        },
        icon = Icons.Default.SportsEsports,
        actions = {
          if (previewDemoConnected) {
            BluetoothConnectedToolbarActions(
              isDemo = true,
              onDisconnect = { previewDemoConnected = false },
              extraActions = {
                GamepadFlipAbxyToolbarButton(
                  flipped = previewFlipAbxy,
                  onToggle = { previewFlipAbxy = !previewFlipAbxy },
                )
              },
            )
          }
        },
      )
      if (previewDemoConnected) {
        GamepadControlContent(
          deviceName = "Demo Gamepad (HID Simulator)",
          actions = NoOpGamepadActions,
          onDisconnect = { previewDemoConnected = false },
          isDemo = true,
          showToolbar = false,
          flipAbxy = previewFlipAbxy,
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
          modifier = Modifier.weight(1f),
          title = "Bluetooth Gamepad",
          icon = Icons.Default.SportsEsports,
          onStartDemo = { previewDemoConnected = true },
          showToolbar = false,
        )
      }
    }
    return
  }

  val context = LocalContext.current
  val application = context.applicationContext as Application
  val viewModel: BluetoothRemoteViewModel = viewModel { BluetoothRemoteViewModel(application) }
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val actions = remember(viewModel) { ViewModelGamepadActions(viewModel) }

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
  val prefs = remember(context) {
    context.getSharedPreferences(GAMEPAD_PREFS_NAME, Context.MODE_PRIVATE)
  }
  var flipAbxy by remember(prefs) {
    mutableStateOf(prefs.getBoolean(PREF_FLIP_ABXY, true))
  }
  val toggleFlipAbxy: () -> Unit = {
    val next = !flipAbxy
    flipAbxy = next
    prefs.edit().putBoolean(PREF_FLIP_ABXY, next).apply()
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .testTag("bt_gamepad_screen"),
  ) {
    BluetoothToolToolbar(
      title = Tool.BLUETOOTH_GAMEPAD.title,
      subtitle = if (connectedState != null) {
        "Connected • ${connectedState.device.name}"
      } else {
        "Select a paired device or tap + to add"
      },
      icon = Icons.Default.SportsEsports,
      actions = {
        if (connectedState != null) {
          BluetoothConnectedToolbarActions(
            isDemo = connectedState.isDemo,
            onDisconnect = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.disconnect()
            },
            extraActions = {
              GamepadFlipAbxyToolbarButton(
                flipped = flipAbxy,
                onToggle = toggleFlipAbxy,
              )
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
      label = "gamepad_screen",
    ) { connected ->
      val currentConnected = state.connection as? RemoteConnection.Connected
      if (connected && currentConnected != null) {
        GamepadControlContent(
          deviceName = currentConnected.device.name,
          actions = actions,
          onDisconnect = viewModel::disconnect,
          isDemo = currentConnected.isDemo,
          showToolbar = false,
          flipAbxy = flipAbxy,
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
          title = "Bluetooth Gamepad",
          icon = Icons.Default.SportsEsports,
          onStartDemo = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.startDemoMode(
              deviceName = "Demo Gamepad (HID Simulator)",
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
// Screen 2: Gamepad controller surface
// =================================================================================================

@Composable
internal fun GamepadControlContent(
  deviceName: String,
  actions: GamepadInputActions,
  onDisconnect: () -> Unit,
  modifier: Modifier = Modifier,
  isDemo: Boolean = false,
  showToolbar: Boolean = true,
  flipAbxy: Boolean = true,
  onToggleFlipAbxy: (() -> Unit)? = null,
) {
  BackHandler {
    onDisconnect()
  }

  var localFlipAbxy by remember(flipAbxy) { mutableStateOf(flipAbxy) }
  val effectiveFlipAbxy = if (onToggleFlipAbxy != null) flipAbxy else localFlipAbxy
  val handleToggleFlipAbxy = onToggleFlipAbxy ?: { localFlipAbxy = !localFlipAbxy }

  // Keep the display awake while the gamepad is in use.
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
        title = Tool.BLUETOOTH_GAMEPAD.title,
        subtitle = "Connected • $deviceName",
        icon = Icons.Default.SportsEsports,
        actions = {
          BluetoothConnectedToolbarActions(
            isDemo = isDemo,
            onDisconnect = onDisconnect,
            extraActions = {
              GamepadFlipAbxyToolbarButton(
                flipped = effectiveFlipAbxy,
                onToggle = handleToggleFlipAbxy,
              )
            },
          )
        },
      )
    }

    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .weight(1f)
        .padding(horizontal = 16.dp, vertical = 12.dp)
        .testTag("bt_gamepad_view"),
    ) {
      val isLandscape = maxWidth > maxHeight

      if (isLandscape) {
        val availableControlsHeight = (maxHeight - 52.dp).coerceAtLeast(96.dp)
        val landscapePadSize = minOf(
          144.dp,
          availableControlsHeight,
          (maxWidth - 108.dp) * 0.26f,
        ).coerceAtLeast(96.dp)
        val landscapeStickSize = minOf(
          136.dp,
          availableControlsHeight * 0.94f,
          (maxWidth - 108.dp) * 0.24f,
        ).coerceAtLeast(88.dp)

        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          // Top bar: Left shoulder (LT + LB) & Right shoulder (RB + RT)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TriggerButton(
                label = "LT",
                contentDescription = "Left trigger",
                button = GamepadButton.LEFT_TRIGGER,
                isLeft = true,
                actions = actions,
                modifier = Modifier
                  .width(76.dp)
                  .height(44.dp)
                  .testTag("bt_gamepad_lt"),
              )
              BumperButton(
                label = "LB",
                contentDescription = "Left bumper",
                button = GamepadButton.LEFT_BUMPER,
                actions = actions,
                modifier = Modifier
                  .width(76.dp)
                  .height(44.dp)
                  .testTag("bt_gamepad_lb"),
              )
            }

            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              BumperButton(
                label = "RB",
                contentDescription = "Right bumper",
                button = GamepadButton.RIGHT_BUMPER,
                actions = actions,
                modifier = Modifier
                  .width(76.dp)
                  .height(44.dp)
                  .testTag("bt_gamepad_rb"),
              )
              TriggerButton(
                label = "RT",
                contentDescription = "Right trigger",
                button = GamepadButton.RIGHT_TRIGGER,
                isLeft = false,
                actions = actions,
                modifier = Modifier
                  .width(76.dp)
                  .height(44.dp)
                  .testTag("bt_gamepad_rt"),
              )
            }
          }

          // Main landscape controls: Left D-Pad + Left Joystick + Minus/Plus + Right Joystick + ABXY
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            GamepadDPad(
              actions = actions,
              size = landscapePadSize,
            )
            GamepadJoystick(
              label = "L",
              contentDescription = "Left joystick",
              onMove = actions::setLeftJoystick,
              size = landscapeStickSize,
              modifier = Modifier
                .align(Alignment.Bottom)
                .testTag("bt_gamepad_left_joystick"),
            )
            MinusPlusCluster(actions = actions)
            GamepadJoystick(
              label = "R",
              contentDescription = "Right joystick",
              onMove = actions::setRightJoystick,
              size = landscapeStickSize,
              modifier = Modifier
                .align(Alignment.Bottom)
                .testTag("bt_gamepad_right_joystick"),
            )
            GamepadFaceButtons(
              actions = actions,
              size = landscapePadSize,
              flipAbxy = effectiveFlipAbxy,
            )
          }
        }
      } else {
        val availablePortraitHeight = (maxHeight - 112.dp).coerceAtLeast(200.dp)
        val portraitPadSize = minOf(
          156.dp,
          (maxWidth - 16.dp) / 2f,
          availablePortraitHeight * 0.51f,
        ).coerceAtLeast(104.dp)
        val portraitStickSize = minOf(
          148.dp,
          (maxWidth - 16.dp) / 2f,
          availablePortraitHeight * 0.48f,
        ).coerceAtLeast(96.dp)

        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.SpaceBetween,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // ---- Shoulder Section: Triggers (LT / RT), Bumpers (LB / RB), and Minus / Plus ----
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            // Triggers Row (LT & RT)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TriggerButton(
                label = "LT",
                contentDescription = "Left trigger",
                button = GamepadButton.LEFT_TRIGGER,
                isLeft = true,
                actions = actions,
                modifier = Modifier
                  .width(124.dp)
                  .height(46.dp)
                  .testTag("bt_gamepad_lt"),
              )
              TriggerButton(
                label = "RT",
                contentDescription = "Right trigger",
                button = GamepadButton.RIGHT_TRIGGER,
                isLeft = false,
                actions = actions,
                modifier = Modifier
                  .width(124.dp)
                  .height(46.dp)
                  .testTag("bt_gamepad_rt"),
              )
            }

            // Bumpers Row (LB & RB) with Minus (-) and Plus (+) in the center
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              BumperButton(
                label = "LB",
                contentDescription = "Left bumper",
                button = GamepadButton.LEFT_BUMPER,
                actions = actions,
                modifier = Modifier
                  .width(104.dp)
                  .height(42.dp)
                  .testTag("bt_gamepad_lb"),
              )

              MinusPlusCluster(actions = actions)

              BumperButton(
                label = "RB",
                contentDescription = "Right bumper",
                button = GamepadButton.RIGHT_BUMPER,
                actions = actions,
                modifier = Modifier
                  .width(104.dp)
                  .height(42.dp)
                  .testTag("bt_gamepad_rb"),
              )
            }
          }

          // ---- Middle Row: Left D-Pad & Right A / B / X / Y Diamond ----
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            GamepadDPad(
              actions = actions,
              size = portraitPadSize,
            )
            GamepadFaceButtons(
              actions = actions,
              size = portraitPadSize,
              flipAbxy = effectiveFlipAbxy,
            )
          }

          // ---- Bottom Row: Left Joystick & Right Joystick ----
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            GamepadJoystick(
              label = "L",
              contentDescription = "Left joystick",
              onMove = actions::setLeftJoystick,
              size = portraitStickSize,
              modifier = Modifier.testTag("bt_gamepad_left_joystick"),
            )
            GamepadJoystick(
              label = "R",
              contentDescription = "Right joystick",
              onMove = actions::setRightJoystick,
              size = portraitStickSize,
              modifier = Modifier.testTag("bt_gamepad_right_joystick"),
            )
          }
        }
      }
    }
  }
}

// =================================================================================================
// Triggers (LT / RT), Bumpers (LB / RB), and Minus / Plus (Select / Start)
// =================================================================================================

@Composable
private fun TriggerButton(
  label: String,
  contentDescription: String,
  button: GamepadButton,
  isLeft: Boolean,
  actions: GamepadInputActions,
  modifier: Modifier = Modifier,
) {
  val shape: Shape = if (currentHexagonIconButtons()) {
    HorizontalHexagonShape
  } else if (isLeft) {
    RoundedCornerShape(topStart = 22.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
  } else {
    RoundedCornerShape(topStart = 10.dp, topEnd = 22.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
  }
  PressableSurface(
    onPress = { actions.setButton(button, true) },
    onRelease = { actions.setButton(button, false) },
    contentDescription = contentDescription,
    shape = shape,
    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    modifier = modifier,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.ExtraBold,
    )
  }
}

@Composable
private fun BumperButton(
  label: String,
  contentDescription: String,
  button: GamepadButton,
  actions: GamepadInputActions,
  modifier: Modifier = Modifier,
) {
  val shape: Shape = if (currentHexagonIconButtons()) {
    HorizontalHexagonShape
  } else {
    RoundedCornerShape(14.dp)
  }
  PressableSurface(
    onPress = { actions.setButton(button, true) },
    onRelease = { actions.setButton(button, false) },
    contentDescription = contentDescription,
    shape = shape,
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor = MaterialTheme.colorScheme.onSurface,
    modifier = modifier,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun MinusPlusCluster(
  actions: GamepadInputActions,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    PressableButton(
      onPress = { actions.setButton(GamepadButton.MINUS, true) },
      onRelease = { actions.setButton(GamepadButton.MINUS, false) },
      contentDescription = "Minus",
      size = 40.dp,
      containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
      contentColor = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.testTag("bt_gamepad_minus"),
    ) {
      Icon(
        imageVector = Icons.Default.Remove,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
      )
    }

    PressableButton(
      onPress = { actions.setButton(GamepadButton.PLUS, true) },
      onRelease = { actions.setButton(GamepadButton.PLUS, false) },
      contentDescription = "Plus",
      size = 40.dp,
      containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
      contentColor = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.testTag("bt_gamepad_plus"),
    ) {
      Icon(
        imageVector = Icons.Default.Add,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

// =================================================================================================
// Left D-Pad (8-way with equal 45° sectors, rolling support, rim indicator & bridging corner chevrons)
// =================================================================================================

internal enum class DpadSector(
  val centerAngleDeg: Float,
  val buttons: Set<GamepadButton>,
) {
  RIGHT(0f, setOf(GamepadButton.DPAD_RIGHT)),
  DOWN_RIGHT(45f, setOf(GamepadButton.DPAD_DOWN, GamepadButton.DPAD_RIGHT)),
  DOWN(90f, setOf(GamepadButton.DPAD_DOWN)),
  DOWN_LEFT(135f, setOf(GamepadButton.DPAD_DOWN, GamepadButton.DPAD_LEFT)),
  LEFT(180f, setOf(GamepadButton.DPAD_LEFT)),
  UP_LEFT(-135f, setOf(GamepadButton.DPAD_UP, GamepadButton.DPAD_LEFT)),
  UP(-90f, setOf(GamepadButton.DPAD_UP)),
  UP_RIGHT(-45f, setOf(GamepadButton.DPAD_UP, GamepadButton.DPAD_RIGHT)),
}

private const val DPAD_DEAD_ZONE_RATIO = 0.20f
private const val DPAD_HALF_SECTOR_DEG = 22.5f
private const val DPAD_HYSTERESIS_DEG = 3.5f

private fun angularDistanceDeg(a: Float, b: Float): Float {
  var diff = (a - b) % 360f
  if (diff > 180f) diff -= 360f
  if (diff < -180f) diff += 360f
  return abs(diff)
}

/**
 * Maps a touch [offset] inside (or rolling around) a square D-Pad box of [sizePx] into the
 * active set of cardinal [GamepadButton]s (`1` button for cardinals, `2` for diagonals, or empty
 * in the center dead-zone / outside initial bounds).
 *
 * Uses 8 equal 45° sectors. When [allowOutsideBounds] is true (during an active roll/drag),
 * touches that sweep outside the circular outer radius remain active along their angle.
 * When [previousButtons] is non-empty, applies a small angular hysteresis window to prevent
 * sector boundary flicker while rolling.
 */
internal fun gamepadDpadButtonsForOffset(
  offset: Offset,
  sizePx: Float,
  allowOutsideBounds: Boolean = false,
  previousButtons: Set<GamepadButton> = emptySet(),
): Set<GamepadButton> {
  if (sizePx <= 0f) return emptySet()
  val radius = sizePx / 2f
  val dx = offset.x - radius
  val dy = offset.y - radius
  val dist = sqrt(dx * dx + dy * dy)
  if (!allowOutsideBounds && dist > radius) return emptySet()
  // Small center hub dead-zone
  if (dist < radius * DPAD_DEAD_ZONE_RATIO) return emptySet()

  val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()

  if (previousButtons.isNotEmpty()) {
    val previousSector = DpadSector.entries.firstOrNull { it.buttons == previousButtons }
    if (previousSector != null &&
      angularDistanceDeg(angleDeg, previousSector.centerAngleDeg) <= DPAD_HALF_SECTOR_DEG + DPAD_HYSTERESIS_DEG
    ) {
      return previousSector.buttons
    }
  }

  val normalized = ((angleDeg % 360f) + 360f) % 360f
  val sectorIndex = (((normalized + DPAD_HALF_SECTOR_DEG) % 360f) / 45f).toInt().coerceIn(0, 7)
  return DpadSector.entries[sectorIndex].buttons
}

internal fun gamepadDpadButtonForOffset(offset: Offset, sizePx: Float): GamepadButton? {
  val buttons = gamepadDpadButtonsForOffset(offset, sizePx)
  return buttons.singleOrNull()
}

@Composable
private fun GamepadDPad(
  actions: GamepadInputActions,
  size: Dp,
  modifier: Modifier = Modifier,
) {
  val housingColor = MaterialTheme.colorScheme.surfaceContainerLow
  val crossColor = MaterialTheme.colorScheme.surfaceContainerHigh
  val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
  val activeBridgeColor = MaterialTheme.colorScheme.primaryContainer
  val primaryColor = MaterialTheme.colorScheme.primary
  val haptics = LocalHapticFeedback.current
  val coroutineScope = rememberCoroutineScope()
  val currentActions by rememberUpdatedState(actions)
  var activeButtons by remember { mutableStateOf<Set<GamepadButton>>(emptySet()) }
  val heldButtonsRef = remember { arrayOf<Set<GamepadButton>>(emptySet()) }
  var touchOffset by remember { mutableStateOf<Offset?>(null) }

  DisposableEffect(Unit) {
    onDispose {
      val held = heldButtonsRef[0]
      if (held.isNotEmpty()) {
        heldButtonsRef[0] = emptySet()
        currentActions.updateDpad(held, emptySet())
      }
    }
  }

  val upPressed = GamepadButton.DPAD_UP in activeButtons
  val downPressed = GamepadButton.DPAD_DOWN in activeButtons
  val leftPressed = GamepadButton.DPAD_LEFT in activeButtons
  val rightPressed = GamepadButton.DPAD_RIGHT in activeButtons

  val upLeftActive = upPressed && leftPressed
  val upRightActive = upPressed && rightPressed
  val downLeftActive = downPressed && leftPressed
  val downRightActive = downPressed && rightPressed

  val cornerOffset = size * 0.27f

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(housingColor)
      .border(1.dp, outlineColor, CircleShape)
      .testTag("bt_gamepad_dpad")
      .pointerInput(Unit) {
        var releaseJob: Job? = null
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          down.consume()
          releaseJob?.cancel()
          releaseJob = null
          val sizePx = this.size.width.toFloat()
          val previouslyActive = heldButtonsRef[0]
          val initial = gamepadDpadButtonsForOffset(
            offset = down.position,
            sizePx = sizePx,
            allowOutsideBounds = false,
            previousButtons = emptySet(),
          )
          var current: Set<GamepadButton> = initial
          heldButtonsRef[0] = initial
          activeButtons = initial
          touchOffset = down.position
          if (initial != previouslyActive) {
            currentActions.updateDpad(previouslyActive, initial)
          }
          if (initial.isNotEmpty()) {
            haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
          }
          val pressStartTime = System.currentTimeMillis()
          var completedNormally = false

          try {
            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              if (!change.pressed) {
                change.consume()
                break
              }
              change.consume()
              touchOffset = change.position
              val next = gamepadDpadButtonsForOffset(
                offset = change.position,
                sizePx = sizePx,
                allowOutsideBounds = true,
                previousButtons = current,
              )
              if (next != current) {
                currentActions.updateDpad(current, next)
                current = next
                heldButtonsRef[0] = next
                activeButtons = next
                if (next.isNotEmpty()) {
                  haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                }
              }
            }
            completedNormally = true
          } finally {
            touchOffset = null
            val releasedButtons = heldButtonsRef[0]
            if (releasedButtons.isNotEmpty()) {
              val elapsed = System.currentTimeMillis() - pressStartTime
              if (completedNormally && elapsed < 45L && coroutineScope.isActive) {
                // No try/finally here: if a new gesture cancels this job it already reconciles
                // heldButtonsRef synchronously, and DisposableEffect releases on dispose. A finally
                // block would run after the new press and wrongly release it.
                releaseJob = coroutineScope.launch {
                  delay(45L - elapsed)
                  activeButtons = emptySet()
                  val stillHeld = heldButtonsRef[0]
                  if (stillHeld.isNotEmpty()) {
                    heldButtonsRef[0] = emptySet()
                    currentActions.updateDpad(stillHeld, emptySet())
                  }
                }
              } else {
                activeButtons = emptySet()
                heldButtonsRef[0] = emptySet()
                currentActions.updateDpad(releasedButtons, emptySet())
              }
            } else {
              activeButtons = emptySet()
            }
          }
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    // Draw cross background, diagonal bridging arcs, and Option B dynamic rim/thumb indicator
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(this.size.width / 2f, this.size.height / 2f)
      val outerRadius = this.size.minDimension / 2f
      val bridgeRadius = outerRadius * 0.68f
      val bridgeTopLeft = Offset(center.x - bridgeRadius, center.y - bridgeRadius)
      val bridgeSize = Size(bridgeRadius * 2f, bridgeRadius * 2f)

      val armThickness = this.size.width * 0.34f
      val armLength = this.size.width * 0.88f
      val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())
      // Vertical arm
      drawRoundRect(
        color = crossColor,
        topLeft = Offset((this.size.width - armThickness) / 2f, (this.size.height - armLength) / 2f),
        size = Size(armThickness, armLength),
        cornerRadius = corner,
      )
      // Horizontal arm
      drawRoundRect(
        color = crossColor,
        topLeft = Offset((this.size.width - armLength) / 2f, (this.size.height - armThickness) / 2f),
        size = Size(armLength, armThickness),
        cornerRadius = corner,
      )

      // Active diagonal bridge bands connecting the two lit cardinal arms through the corner chevron
      val bridgeStroke = Stroke(width = 20.dp.toPx(), cap = StrokeCap.Round)
      if (upRightActive) {
        drawArc(
          color = activeBridgeColor,
          startAngle = -90f,
          sweepAngle = 90f,
          useCenter = false,
          topLeft = bridgeTopLeft,
          size = bridgeSize,
          style = bridgeStroke,
        )
      }
      if (downRightActive) {
        drawArc(
          color = activeBridgeColor,
          startAngle = 0f,
          sweepAngle = 90f,
          useCenter = false,
          topLeft = bridgeTopLeft,
          size = bridgeSize,
          style = bridgeStroke,
        )
      }
      if (downLeftActive) {
        drawArc(
          color = activeBridgeColor,
          startAngle = 90f,
          sweepAngle = 90f,
          useCenter = false,
          topLeft = bridgeTopLeft,
          size = bridgeSize,
          style = bridgeStroke,
        )
      }
      if (upLeftActive) {
        drawArc(
          color = activeBridgeColor,
          startAngle = 180f,
          sweepAngle = 90f,
          useCenter = false,
          topLeft = bridgeTopLeft,
          size = bridgeSize,
          style = bridgeStroke,
        )
      }

      // Option B: Dynamic outer rim arc & floating thumb contact indicator while pressing/rolling
      val currentTouch = touchOffset
      val activeSector = DpadSector.entries.firstOrNull { it.buttons == activeButtons }
      if (activeSector != null) {
        val contactAngleDeg = if (currentTouch != null) {
          val dx = currentTouch.x - center.x
          val dy = currentTouch.y - center.y
          if (sqrt(dx * dx + dy * dy) >= outerRadius * DPAD_DEAD_ZONE_RATIO) {
            Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
          } else {
            activeSector.centerAngleDeg
          }
        } else {
          activeSector.centerAngleDeg
        }

        val rimInset = 3.dp.toPx()
        drawArc(
          color = primaryColor,
          startAngle = contactAngleDeg - 22.5f,
          sweepAngle = 45f,
          useCenter = false,
          topLeft = Offset(rimInset, rimInset),
          size = Size(this.size.width - rimInset * 2f, this.size.height - rimInset * 2f),
          style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
        )
      }

      if (currentTouch != null && activeButtons.isNotEmpty()) {
        val dx = currentTouch.x - center.x
        val dy = currentTouch.y - center.y
        val dist = sqrt(dx * dx + dy * dy)
        val maxContactRadius = outerRadius * 0.76f
        val clampedCenter = if (dist > maxContactRadius && dist > 0f) {
          Offset(
            center.x + (dx / dist) * maxContactRadius,
            center.y + (dy / dist) * maxContactRadius,
          )
        } else {
          currentTouch
        }
        drawCircle(
          color = primaryColor.copy(alpha = 0.22f),
          radius = 13.dp.toPx(),
          center = clampedCenter,
        )
        drawCircle(
          color = primaryColor.copy(alpha = 0.55f),
          radius = 6.dp.toPx(),
          center = clampedCenter,
        )
      }
    }

    // 4 Diagonal Corner Chevrons that bridge adjacent cardinal directions
    GamepadDPadCornerChevron(
      label = "Up Left",
      buttons = DpadSector.UP_LEFT.buttons,
      dirX = -1f,
      dirY = -1f,
      isPressed = upLeftActive,
      isAdjacentPressed = upPressed || leftPressed,
      actions = actions,
      modifier = Modifier.offset(x = -cornerOffset, y = -cornerOffset),
      tag = "bt_gamepad_dpad_up_left",
    )
    GamepadDPadCornerChevron(
      label = "Up Right",
      buttons = DpadSector.UP_RIGHT.buttons,
      dirX = 1f,
      dirY = -1f,
      isPressed = upRightActive,
      isAdjacentPressed = upPressed || rightPressed,
      actions = actions,
      modifier = Modifier.offset(x = cornerOffset, y = -cornerOffset),
      tag = "bt_gamepad_dpad_up_right",
    )
    GamepadDPadCornerChevron(
      label = "Down Left",
      buttons = DpadSector.DOWN_LEFT.buttons,
      dirX = -1f,
      dirY = 1f,
      isPressed = downLeftActive,
      isAdjacentPressed = downPressed || leftPressed,
      actions = actions,
      modifier = Modifier.offset(x = -cornerOffset, y = cornerOffset),
      tag = "bt_gamepad_dpad_down_left",
    )
    GamepadDPadCornerChevron(
      label = "Down Right",
      buttons = DpadSector.DOWN_RIGHT.buttons,
      dirX = 1f,
      dirY = 1f,
      isPressed = downRightActive,
      isAdjacentPressed = downPressed || rightPressed,
      actions = actions,
      modifier = Modifier.offset(x = cornerOffset, y = cornerOffset),
      tag = "bt_gamepad_dpad_down_right",
    )

    GamepadDPadArrow(
      icon = Icons.Default.KeyboardArrowUp,
      label = "Up",
      button = GamepadButton.DPAD_UP,
      isPressed = upPressed,
      actions = actions,
      alignment = Alignment.TopCenter,
      tag = "bt_gamepad_dpad_up",
    )
    GamepadDPadArrow(
      icon = Icons.Default.KeyboardArrowDown,
      label = "Down",
      button = GamepadButton.DPAD_DOWN,
      isPressed = downPressed,
      actions = actions,
      alignment = Alignment.BottomCenter,
      tag = "bt_gamepad_dpad_down",
    )
    GamepadDPadArrow(
      icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
      label = "Left",
      button = GamepadButton.DPAD_LEFT,
      isPressed = leftPressed,
      actions = actions,
      alignment = Alignment.CenterStart,
      tag = "bt_gamepad_dpad_left",
    )
    GamepadDPadArrow(
      icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      label = "Right",
      button = GamepadButton.DPAD_RIGHT,
      isPressed = rightPressed,
      actions = actions,
      alignment = Alignment.CenterEnd,
      tag = "bt_gamepad_dpad_right",
    )

    // Center pivot dimple
    Box(
      modifier = Modifier
        .size(20.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
  }
}

@Composable
private fun BoxScope.GamepadDPadCornerChevron(
  label: String,
  buttons: Set<GamepadButton>,
  dirX: Float,
  dirY: Float,
  isPressed: Boolean,
  isAdjacentPressed: Boolean,
  actions: GamepadInputActions,
  modifier: Modifier = Modifier,
  tag: String,
) {
  val chevronColor = when {
    isPressed -> MaterialTheme.colorScheme.onPrimaryContainer
    isAdjacentPressed -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
  }

  Box(
    modifier = modifier
      .align(Alignment.Center)
      .size(24.dp)
      .semantics {
        role = Role.Button
        contentDescription = label
        onClick {
          actions.updateDpad(emptySet(), buttons)
          actions.updateDpad(buttons, emptySet())
          true
        }
      }
      .testTag(tag),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(10.dp)) {
      val cx = this.size.width / 2f
      val cy = this.size.height / 2f
      val tipOffset = this.size.width * 0.26f
      val armLength = this.size.width * 0.42f
      val tipX = cx + dirX * tipOffset
      val tipY = cy + dirY * tipOffset
      val path = Path().apply {
        moveTo(tipX - dirX * armLength, tipY)
        lineTo(tipX, tipY)
        lineTo(tipX, tipY - dirY * armLength)
      }
      drawPath(
        path = path,
        color = chevronColor,
        style = Stroke(
          width = if (isPressed) 1.75.dp.toPx() else 1.25.dp.toPx(),
          cap = StrokeCap.Round,
          join = StrokeJoin.Round,
        ),
      )
    }
  }
}

@Composable
private fun BoxScope.GamepadDPadArrow(
  icon: ImageVector,
  label: String,
  button: GamepadButton,
  isPressed: Boolean,
  actions: GamepadInputActions,
  alignment: Alignment,
  tag: String,
) {
  val contentColor = if (isPressed) {
    MaterialTheme.colorScheme.onPrimaryContainer
  } else {
    MaterialTheme.colorScheme.onSurface
  }
  val containerColor = if (isPressed) {
    MaterialTheme.colorScheme.primaryContainer
  } else {
    Color.Transparent
  }
  Box(
    modifier = Modifier
      .align(alignment)
      .padding(6.dp)
      .size(48.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(containerColor)
      .semantics {
        role = Role.Button
        contentDescription = label
        onClick {
          actions.setButton(button, true)
          actions.setButton(button, false)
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
      modifier = Modifier.size(30.dp),
    )
  }
}

// =================================================================================================
// A / B / X / Y Face Buttons Diamond
// =================================================================================================

@Composable
private fun GamepadFaceButtons(
  actions: GamepadInputActions,
  size: Dp,
  flipAbxy: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val buttonSize = (size * 0.35f).coerceIn(34.dp, 50.dp)
  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(MaterialTheme.colorScheme.surfaceContainerLow)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), CircleShape)
      .padding(6.dp)
      .testTag("bt_gamepad_abxy"),
  ) {
    // Y: Left when flipped, Top when unflipped
    FaceActionButton(
      label = "Y",
      button = GamepadButton.Y,
      actions = actions,
      size = buttonSize,
      containerColor = MaterialTheme.colorScheme.secondaryContainer,
      contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      modifier = Modifier
        .align(if (flipAbxy) Alignment.CenterStart else Alignment.TopCenter)
        .testTag("bt_gamepad_y"),
    )
    // X: Top when flipped, Left when unflipped
    FaceActionButton(
      label = "X",
      button = GamepadButton.X,
      actions = actions,
      size = buttonSize,
      containerColor = MaterialTheme.colorScheme.secondaryContainer,
      contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      modifier = Modifier
        .align(if (flipAbxy) Alignment.TopCenter else Alignment.CenterStart)
        .testTag("bt_gamepad_x"),
    )
    // B: Bottom when flipped, Right when unflipped
    FaceActionButton(
      label = "B",
      button = GamepadButton.B,
      actions = actions,
      size = buttonSize,
      containerColor = MaterialTheme.colorScheme.tertiaryContainer,
      contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
      modifier = Modifier
        .align(if (flipAbxy) Alignment.BottomCenter else Alignment.CenterEnd)
        .testTag("bt_gamepad_b"),
    )
    // A: Right when flipped, Bottom when unflipped
    FaceActionButton(
      label = "A",
      button = GamepadButton.A,
      actions = actions,
      size = buttonSize,
      containerColor = MaterialTheme.colorScheme.primaryContainer,
      contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      modifier = Modifier
        .align(if (flipAbxy) Alignment.CenterEnd else Alignment.BottomCenter)
        .testTag("bt_gamepad_a"),
    )
  }
}

@Composable
private fun FaceActionButton(
  label: String,
  button: GamepadButton,
  actions: GamepadInputActions,
  size: Dp,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  PressableButton(
    onPress = { actions.setButton(button, true) },
    onRelease = { actions.setButton(button, false) },
    contentDescription = label,
    size = size,
    containerColor = containerColor,
    contentColor = contentColor,
    modifier = modifier,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.ExtraBold,
    )
  }
}

// =================================================================================================
// Left & Right Analog Joysticks
// =================================================================================================

/**
 * Converts a touch [offset] inside a square joystick box of [sizePx] into normalized
 * `(x, y)` coordinates in `[-1f, 1f]`, clamped to the unit circle.
 */
internal fun joystickVectorForOffset(offset: Offset, sizePx: Float): Pair<Float, Float> {
  if (sizePx <= 0f) return 0f to 0f
  val radius = sizePx / 2f
  val rawX = (offset.x - radius) / radius
  val rawY = (offset.y - radius) / radius
  val mag = sqrt(rawX * rawX + rawY * rawY)
  return if (mag > 1f) {
    (rawX / mag) to (rawY / mag)
  } else {
    rawX.coerceIn(-1f, 1f) to rawY.coerceIn(-1f, 1f)
  }
}

@Composable
private fun GamepadJoystick(
  label: String,
  contentDescription: String,
  onMove: (Float, Float) -> Unit,
  size: Dp,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val currentOnMove by rememberUpdatedState(onMove)
  var stickVector by remember { mutableStateOf(0f to 0f) }
  var isDragging by remember { mutableStateOf(false) }
  val isDeflectedRef = remember { booleanArrayOf(false) }

  DisposableEffect(Unit) {
    onDispose {
      if (isDeflectedRef[0]) {
        isDeflectedRef[0] = false
        currentOnMove(0f, 0f)
      }
    }
  }

  val animatedX by animateFloatAsState(
    targetValue = stickVector.first,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "joystick_x_$label",
  )
  val animatedY by animateFloatAsState(
    targetValue = stickVector.second,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "joystick_y_$label",
  )

  val thumbSize = size * 0.44f
  val maxTravelDp = (size - thumbSize) / 2f
  val maxTravelPx = with(LocalDensity.current) { maxTravelDp.toPx() }

  val baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
  val ringColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
  val activeColor = MaterialTheme.colorScheme.primary
  val thumbContainerColor = if (isDragging) {
    MaterialTheme.colorScheme.primary
  } else {
    MaterialTheme.colorScheme.primaryContainer
  }
  val thumbContentColor = if (isDragging) {
    MaterialTheme.colorScheme.onPrimary
  } else {
    MaterialTheme.colorScheme.onPrimaryContainer
  }

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(baseColor)
      .border(1.dp, ringColor, CircleShape)
      .semantics {
        this.contentDescription = contentDescription
      }
      .pointerInput(Unit) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          down.consume()
          isDragging = true
          isDeflectedRef[0] = true
          haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
          try {
            val sizePx = minOf(this.size.width, this.size.height).toFloat()
            val initial = joystickVectorForOffset(down.position, sizePx)
            stickVector = initial
            currentOnMove(initial.first, initial.second)

            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              if (!change.pressed) {
                change.consume()
                break
              }
              change.consume()
              val next = joystickVectorForOffset(change.position, sizePx)
              if (next != stickVector) {
                stickVector = next
                currentOnMove(next.first, next.second)
              }
            }
          } finally {
            isDragging = false
            stickVector = 0f to 0f
            isDeflectedRef[0] = false
            currentOnMove(0f, 0f)
          }
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(this.size.width / 2f, this.size.height / 2f)
      val outerRadius = this.size.minDimension / 2f

      // Subtle inner concentric ring
      drawCircle(
        color = ringColor,
        radius = outerRadius * 0.62f,
        center = center,
        style = Stroke(width = 1.dp.toPx()),
      )

      // Crosshair tick lines
      val tickInset = outerRadius * 0.14f
      val tickEnd = outerRadius * 0.32f
      drawLine(
        color = ringColor,
        start = Offset(center.x, tickInset),
        end = Offset(center.x, tickEnd),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round,
      )
      drawLine(
        color = ringColor,
        start = Offset(center.x, this.size.height - tickInset),
        end = Offset(center.x, this.size.height - tickEnd),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round,
      )
      drawLine(
        color = ringColor,
        start = Offset(tickInset, center.y),
        end = Offset(tickEnd, center.y),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round,
      )
      drawLine(
        color = ringColor,
        start = Offset(this.size.width - tickInset, center.y),
        end = Offset(this.size.width - tickEnd, center.y),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round,
      )

      // Active stem vector line when deflected
      val displayX = if (isDragging) stickVector.first else animatedX
      val displayY = if (isDragging) stickVector.second else animatedY
      if (abs(displayX) > 0.02f || abs(displayY) > 0.02f) {
        drawLine(
          color = activeColor.copy(alpha = 0.5f),
          start = center,
          end = Offset(
            center.x + displayX * maxTravelPx,
            center.y + displayY * maxTravelPx,
          ),
          strokeWidth = 4.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
    }

    val displayX = if (isDragging) stickVector.first else animatedX
    val displayY = if (isDragging) stickVector.second else animatedY

    // Thumbstick cap
    Surface(
      shape = CircleShape,
      color = thumbContainerColor,
      contentColor = thumbContentColor,
      tonalElevation = 6.dp,
      border = BorderStroke(
        width = 2.dp,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
      ),
      modifier = Modifier
        .size(thumbSize)
        .offset {
          IntOffset(
            x = (displayX * maxTravelPx).roundToInt(),
            y = (displayY * maxTravelPx).roundToInt(),
          )
        },
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = label,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

// =================================================================================================
// Previews
// =================================================================================================

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun BluetoothGamepadDeviceListPreview() {
  ToolboxTheme {
    BluetoothGamepadScreen()
  }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun BluetoothGamepadControlPreview() {
  ToolboxTheme {
    Surface {
      GamepadControlContent(
        deviceName = "Living Room TV",
        actions = NoOpGamepadActions,
        onDisconnect = {},
      )
    }
  }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 400)
@Composable
private fun BluetoothGamepadControlLandscapePreview() {
  ToolboxTheme {
    Surface {
      GamepadControlContent(
        deviceName = "Living Room TV",
        actions = NoOpGamepadActions,
        onDisconnect = {},
      )
    }
  }
}
