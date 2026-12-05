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


const val FEEDBACK_DEVIL_ANGEL_EASTER_EGG_CHANCE = 0.2f
const val FEEDBACK_DEVIL_ANGEL_EASTER_EGG_COOLDOWN_MS = 3L * 60L * 60L * 1_000L // 3 hours (10,800,000 ms)
const val DONATE_DEFAULT_BUTTON_TEXT = "Donate"
const val DONATE_EASTER_EGG_CHANCE = 0.2f
const val DONATE_EASTER_EGG_MESSAGE_POOL_CHANCE = 0.60f
const val DONATE_TOP_POSITION_EASTER_EGG_CHANCE = 0.05f
const val DONATE_EASTER_EGG_VIEW_DURATION_MS = 2_000L
const val DONATE_EASTER_EGG_DISPLAY_DURATION_MS = 2_000L
const val DONATE_EASTER_EGG_COOLDOWN_MS = 30L * 60L * 1_000L // 0.5 hours / 30 minutes (1,800,000 ms)
const val DONATE_404_TITLE = "404 Not Found"
const val DONATE_404_SHRUG_EMOTE = "¯\\_(ツ)_/¯"
const val DONATE_404_TEMP_DURATION_MS = 2_500L

val DONATE_EASTER_EGG_MESSAGES: List<String> = listOf(
  "pretty please?",
  "help me help you",
  "runnin outta cash",
  "spare a coin?",
  "feed the dev",
  "fuel the code",
  "coffee fund empty",
  "accepting shiny coins",
  "send snacks pls",
  "100% free forever",
  "feed the machine",
  "fuel the machine",
  "am hungry",
  "help",
  "for my cats",
  "think of the cats",
  "please",
  "do good today",
  "please be kind",
  "with love",
  "you're doing great",
  "glad you're here",
  "drink some water",
  "be gentle",
  "you matter",
  "sending good vibes",
  "thanks for being you",
  "take a break",
  "rest easy",
  "one step at a time",
  "keep going",
  "proud of you",
  "stay hydrated",
  "you got this",
  "made for you",
  "i'm doing my best",
  "be you today",
  "be good",
  "help out",
)

val DevilFeedbackIcon: ImageVector by lazy {
  ImageVector.Builder(
    name = "SettingsDevilFeedback",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  ).apply {
    // Left horn
    path(fill = SolidColor(Color.Black)) {
      moveTo(7.4f, 8.2f)
      curveTo(5.6f, 6.2f, 4.4f, 3.8f, 4.8f, 2.2f)
      curveTo(6.6f, 3.0f, 8.4f, 4.8f, 9.6f, 6.8f)
      close()
    }
    // Right horn
    path(fill = SolidColor(Color.Black)) {
      moveTo(16.6f, 8.2f)
      curveTo(18.4f, 6.2f, 19.6f, 3.8f, 19.2f, 2.2f)
      curveTo(17.4f, 3.0f, 15.6f, 4.8f, 14.4f, 6.8f)
      close()
    }
    // Devil head with slanted eyes and mischievous grin cutouts
    path(
      fill = SolidColor(Color.Black),
      pathFillType = PathFillType.EvenOdd,
    ) {
      moveTo(12f, 6f)
      curveTo(16.42f, 6f, 20f, 9.58f, 20f, 14f)
      curveTo(20f, 18.42f, 16.42f, 22f, 12f, 22f)
      curveTo(7.58f, 22f, 4f, 18.42f, 4f, 14f)
      curveTo(4f, 9.58f, 7.58f, 6f, 12f, 6f)
      close()
      // Left slanted eye
      moveTo(7.6f, 11.4f)
      lineTo(10.8f, 12.8f)
      lineTo(10.0f, 14.2f)
      lineTo(7.2f, 13.0f)
      close()
      // Right slanted eye
      moveTo(16.4f, 11.4f)
      lineTo(16.8f, 13.0f)
      lineTo(14.0f, 14.2f)
      lineTo(13.2f, 12.8f)
      close()
      // Mischievous grin
      moveTo(8.2f, 16.4f)
      curveTo(9.4f, 18.2f, 14.6f, 18.2f, 15.8f, 16.4f)
      lineTo(16.8f, 17.4f)
      curveTo(15.0f, 19.8f, 9.0f, 19.8f, 7.2f, 17.4f)
      close()
    }
  }.build()
}

val AngelFeedbackIcon: ImageVector by lazy {
  ImageVector.Builder(
    name = "SettingsAngelFeedback",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  ).apply {
    // Halo ring above head
    path(
      fill = SolidColor(Color.Black),
      pathFillType = PathFillType.EvenOdd,
    ) {
      moveTo(12f, 1.5f)
      curveTo(16.4f, 1.5f, 19.5f, 2.5f, 19.5f, 3.8f)
      curveTo(19.5f, 5.1f, 16.4f, 6.1f, 12f, 6.1f)
      curveTo(7.6f, 6.1f, 4.5f, 5.1f, 4.5f, 3.8f)
      curveTo(4.5f, 2.5f, 7.6f, 1.5f, 12f, 1.5f)
      close()
      moveTo(12f, 2.9f)
      curveTo(9.0f, 2.9f, 6.8f, 3.3f, 6.8f, 3.8f)
      curveTo(6.8f, 4.3f, 9.0f, 4.7f, 12f, 4.7f)
      curveTo(15.0f, 4.7f, 17.2f, 4.3f, 17.2f, 3.8f)
      curveTo(17.2f, 3.3f, 15.0f, 2.9f, 12f, 2.9f)
      close()
    }
    // Angel head with gentle eyes and smile cutouts
    path(
      fill = SolidColor(Color.Black),
      pathFillType = PathFillType.EvenOdd,
    ) {
      moveTo(12f, 7f)
      curveTo(16.14f, 7f, 19.5f, 10.36f, 19.5f, 14.5f)
      curveTo(19.5f, 18.64f, 16.14f, 22f, 12f, 22f)
      curveTo(7.86f, 22f, 4.5f, 18.64f, 4.5f, 14.5f)
      curveTo(4.5f, 10.36f, 7.86f, 7f, 12f, 7f)
      close()
      // Left eye
      moveTo(8.0f, 13.2f)
      arcToRelative(1.2f, 1.2f, 0f, true, true, 2.4f, 0f)
      arcToRelative(1.2f, 1.2f, 0f, true, true, -2.4f, 0f)
      close()
      // Right eye
      moveTo(13.6f, 13.2f)
      arcToRelative(1.2f, 1.2f, 0f, true, true, 2.4f, 0f)
      arcToRelative(1.2f, 1.2f, 0f, true, true, -2.4f, 0f)
      close()
      // Gentle smile
      moveTo(8.6f, 16.6f)
      curveTo(9.8f, 18.2f, 14.2f, 18.2f, 15.4f, 16.6f)
      lineTo(16.5f, 17.5f)
      curveTo(14.8f, 19.6f, 9.2f, 19.6f, 7.5f, 17.5f)
      close()
    }
  }.build()
}

fun isFeedbackDevilAngelEasterEggOnCooldown(
  lastTriggeredTimestampMs: Long,
  nowTimestampMs: Long = System.currentTimeMillis(),
  cooldownMs: Long = FEEDBACK_DEVIL_ANGEL_EASTER_EGG_COOLDOWN_MS,
): Boolean {
  if (lastTriggeredTimestampMs <= 0L) return false
  val elapsed = nowTimestampMs - lastTriggeredTimestampMs
  return elapsed in 0 until cooldownMs
}

fun shouldUseDevilAndAngelFeedbackIcons(
  random: Random = Random.Default,
  lastTriggeredTimestampMs: Long = 0L,
  nowTimestampMs: Long = System.currentTimeMillis(),
  cooldownMs: Long = FEEDBACK_DEVIL_ANGEL_EASTER_EGG_COOLDOWN_MS,
): Boolean {
  if (isFeedbackDevilAngelEasterEggOnCooldown(lastTriggeredTimestampMs, nowTimestampMs, cooldownMs)) {
    return false
  }
  return random.nextFloat() < FEEDBACK_DEVIL_ANGEL_EASTER_EGG_CHANCE
}

/**
 * Attempts to trigger the Devil & Angel feedback button icons easter egg.
 *
 * When triggered (15% chance), records [nowTimestampMs] in [preferencesRepository] to prevent it
 * from triggering again for [cooldownMs] (3 hours) and returns `true`.
 * Returns `false` if on cooldown or if the 15% roll does not hit.
 */
fun tryTriggerDevilAndAngelFeedbackIcons(
  preferencesRepository: NavigationPreferencesRepository,
  nowTimestampMs: Long = System.currentTimeMillis(),
  random: Random = Random.Default,
  cooldownMs: Long = FEEDBACK_DEVIL_ANGEL_EASTER_EGG_COOLDOWN_MS,
): Boolean {
  val lastTriggeredMs = preferencesRepository.getFeedbackDevilAngelLastTriggeredMs()
  if (
    !shouldUseDevilAndAngelFeedbackIcons(
      random = random,
      lastTriggeredTimestampMs = lastTriggeredMs,
      nowTimestampMs = nowTimestampMs,
      cooldownMs = cooldownMs,
    )
  ) {
    return false
  }
  preferencesRepository.setFeedbackDevilAngelLastTriggeredMs(nowTimestampMs)
  return true
}

fun resolveReportBugButtonIcon(useDevilAndAngelIcons: Boolean): ImageVector =
  if (useDevilAndAngelIcons) DevilFeedbackIcon else Icons.Default.BugReport

fun resolveRequestFeatureButtonIcon(useDevilAndAngelIcons: Boolean): ImageVector =
  if (useDevilAndAngelIcons) AngelFeedbackIcon else Icons.Default.Lightbulb

fun shouldMoveDonateButtonToTop(
  random: Random = Random.Default,
): Boolean = random.nextFloat() < DONATE_TOP_POSITION_EASTER_EGG_CHANCE

fun isDonateEasterEggOnCooldown(
  lastTriggeredTimestampMs: Long,
  nowTimestampMs: Long = System.currentTimeMillis(),
  cooldownMs: Long = DONATE_EASTER_EGG_COOLDOWN_MS,
): Boolean {
  if (lastTriggeredTimestampMs <= 0L) return false
  val elapsed = nowTimestampMs - lastTriggeredTimestampMs
  return elapsed in 0 until cooldownMs
}

fun shouldTriggerDonateEasterEggMessage(
  lastTriggeredTimestampMs: Long,
  nowTimestampMs: Long = System.currentTimeMillis(),
  random: Random = Random.Default,
  cooldownMs: Long = DONATE_EASTER_EGG_COOLDOWN_MS,
): Boolean {
  if (isDonateEasterEggOnCooldown(lastTriggeredTimestampMs, nowTimestampMs, cooldownMs)) {
    return false
  }
  return random.nextFloat() < DONATE_EASTER_EGG_CHANCE
}

/**
 * Picks a Donate easter egg message with a 60% chance ([DONATE_EASTER_EGG_MESSAGE_POOL_CHANCE])
 * from the donate message list ([messages]) and a 40% chance from the Good tool's positive
 * message list ([positiveMessages]).
 */
fun pickDonateEasterEggMessage(
  random: Random = Random.Default,
  messages: List<String> = DONATE_EASTER_EGG_MESSAGES,
  positiveMessages: List<String> = GOOD_POSITIVE_MESSAGES,
): String {
  val useDonatePool = when {
    messages.isEmpty() -> false
    positiveMessages.isEmpty() -> true
    else -> random.nextFloat() < DONATE_EASTER_EGG_MESSAGE_POOL_CHANCE
  }
  val selectedPool = if (useDonatePool) messages else positiveMessages
  if (selectedPool.isEmpty()) return DONATE_DEFAULT_BUTTON_TEXT
  return selectedPool[random.nextInt(selectedPool.size)]
}

/**
 * Attempts to trigger the Donate button text flip easter egg after the button has been in view for
 * [DONATE_EASTER_EGG_VIEW_DURATION_MS] (2 seconds).
 *
 * When triggered (20% chance), records [nowTimestampMs] in [preferencesRepository] to prevent it
 * from triggering again for [cooldownMs] (0.5 hours / 30 minutes) and returns the selected message
 * (60% chance from [DONATE_EASTER_EGG_MESSAGES], 40% chance from [GOOD_POSITIVE_MESSAGES]).
 * Returns `null` if on cooldown or if the 20% roll does not hit.
 */
fun tryTriggerDonateEasterEgg(
  preferencesRepository: NavigationPreferencesRepository,
  nowTimestampMs: Long = System.currentTimeMillis(),
  random: Random = Random.Default,
  cooldownMs: Long = DONATE_EASTER_EGG_COOLDOWN_MS,
  messages: List<String> = DONATE_EASTER_EGG_MESSAGES,
  positiveMessages: List<String> = GOOD_POSITIVE_MESSAGES,
): String? {
  val lastTriggeredMs = preferencesRepository.getDonateEasterEggLastTriggeredMs()
  if (
    !shouldTriggerDonateEasterEggMessage(
      lastTriggeredTimestampMs = lastTriggeredMs,
      nowTimestampMs = nowTimestampMs,
      random = random,
      cooldownMs = cooldownMs,
    )
  ) {
    return null
  }
  preferencesRepository.setDonateEasterEggLastTriggeredMs(nowTimestampMs)
  return pickDonateEasterEggMessage(
    random = random,
    messages = messages,
    positiveMessages = positiveMessages,
  )
}



@Composable
fun Donate404FullScreenView(
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
  autoReturnDelayMs: Long = DONATE_404_TEMP_DURATION_MS,
) {
  BackHandler {
    onNavigateBack()
  }

  LaunchedEffect(autoReturnDelayMs) {
    if (autoReturnDelayMs > 0L) {
      delay(autoReturnDelayMs)
      onNavigateBack()
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .testTag("donate_404_screen"),
  ) {
    ToolboxTopBar(
      title = DONATE_DEFAULT_BUTTON_TEXT,
      subtext = DONATE_404_TITLE,
      icon = Icons.Default.FavoriteBorder,
      onNavigateBack = onNavigateBack,
      backContentDescription = "Back",
      backButtonTestTag = "action_navigate_back",
      additionalBackButtonTestTag = "donate_404_back_button",
      titleTestTag = "donate_404_toolbar_title",
      subtextTestTag = "donate_404_toolbar_subtext",
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 24.dp, vertical = 20.dp),
      contentAlignment = Alignment.Center,
    ) {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("donate_404_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        ),
        border = BorderStroke(
          1.dp,
          MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        ),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = DONATE_404_SHRUG_EMOTE,
            style = MaterialTheme.typography.headlineLarge,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("donate_404_shrug_emote"),
          )
          Text(
            text = DONATE_404_TITLE,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("donate_404_title"),
          )
          Text(
            text = "Donate page not found.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("donate_404_message"),
          )
        }
      }
    }
  }
}

@Composable
fun SettingsDonateButton(
  preferencesRepository: NavigationPreferencesRepository,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  donateEasterEggRandom: Random = Random.Default,
  nowTimestampProvider: () -> Long = { System.currentTimeMillis() },
) {
  val view = LocalView.current
  var isInView by remember { mutableStateOf(false) }
  var currentButtonText by rememberSaveable { mutableStateOf(DONATE_DEFAULT_BUTTON_TEXT) }

  LaunchedEffect(isInView) {
    if (!isInView) {
      currentButtonText = DONATE_DEFAULT_BUTTON_TEXT
      return@LaunchedEffect
    }
    delay(DONATE_EASTER_EGG_VIEW_DURATION_MS)
    val easterEggMessage = tryTriggerDonateEasterEgg(
      preferencesRepository = preferencesRepository,
      nowTimestampMs = nowTimestampProvider(),
      random = donateEasterEggRandom,
    )
    if (easterEggMessage != null) {
      currentButtonText = easterEggMessage
      delay(DONATE_EASTER_EGG_DISPLAY_DURATION_MS)
      currentButtonText = DONATE_DEFAULT_BUTTON_TEXT
    }
  }

  OutlinedButton(
    onClick = onClick,
    shape = CircleShape,
    modifier = modifier
      .fillMaxWidth()
      .onGloballyPositioned { coordinates ->
        if (!coordinates.isAttached) {
          isInView = false
          return@onGloballyPositioned
        }
        val bounds = coordinates.boundsInWindow()
        val windowWidth = view.width.toFloat()
        val windowHeight = view.height.toFloat()
        val hasPositiveSize = bounds.width > 0f && bounds.height > 0f
        isInView = if (windowWidth > 0f && windowHeight > 0f) {
          hasPositiveSize &&
            bounds.bottom > 0f &&
            bounds.top < windowHeight &&
            bounds.right > 0f &&
            bounds.left < windowWidth
        } else {
          hasPositiveSize
        }
      }
      .testTag("donate_button"),
  ) {
    Icon(
      imageVector = Icons.Default.FavoriteBorder,
      contentDescription = null,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(8.dp))
    AnimatedContent(
      targetState = currentButtonText,
      transitionSpec = {
        (fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(180)))
          .togetherWith(fadeOut(tween(140)) + scaleOut(targetScale = 0.92f, animationSpec = tween(140)))
      },
      label = "donate_button_text_flip",
    ) { targetText ->
      Text(
        text = targetText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.testTag("donate_button_text"),
      )
    }
  }
}

