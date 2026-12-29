package dev.knoir.toolbox.ui.tools

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.SportsBar
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.ui.main.NavigationPreferencesRepository
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.OutlinedButton
import kotlin.random.Random
import kotlinx.coroutines.delay


const val FEEDBACK_DEVIL_ANGEL_EASTER_EGG_CHANCE = 0.2f
const val FEEDBACK_DEVIL_ANGEL_EASTER_EGG_COOLDOWN_MS = 3L * 60L * 60L * 1_000L // 3 hours (10,800,000 ms)
const val DONATE_DEFAULT_BUTTON_TEXT = "Donate"
const val DONATE_EASTER_EGG_CHANCE = 0.2f
const val DONATE_EASTER_EGG_MESSAGE_POOL_CHANCE = 0.60f
const val DONATE_TOP_POSITION_EASTER_EGG_CHANCE = 0.05f
const val DONATE_ICON_EASTER_EGG_CHANCE = 0.10f
const val DONATE_EASTER_EGG_VIEW_DURATION_MS = 2_000L
const val DONATE_EASTER_EGG_DISPLAY_DURATION_MS = 2_000L
const val DONATE_EASTER_EGG_COOLDOWN_MS = 30L * 60L * 1_000L // 0.5 hours / 30 minutes (1,800,000 ms)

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

enum class DonateButtonIconVariant {
  DEFAULT,
  COFFEE_MUG,
  BEER_MUG,
}

/**
 * Rolls the Donate button icon easter egg with a 10% chance ([DONATE_ICON_EASTER_EGG_CHANCE])
 * to replace the default heart icon with either a coffee mug or a beer mug (50/50 split).
 */
fun pickDonateButtonIconVariant(
  random: Random = Random.Default,
): DonateButtonIconVariant {
  if (random.nextFloat() >= DONATE_ICON_EASTER_EGG_CHANCE) {
    return DonateButtonIconVariant.DEFAULT
  }
  return if (random.nextBoolean()) {
    DonateButtonIconVariant.COFFEE_MUG
  } else {
    DonateButtonIconVariant.BEER_MUG
  }
}

fun resolveDonateButtonIcon(variant: DonateButtonIconVariant): ImageVector =
  when (variant) {
    DonateButtonIconVariant.DEFAULT -> Icons.Default.FavoriteBorder
    DonateButtonIconVariant.COFFEE_MUG -> Icons.Default.Coffee
    DonateButtonIconVariant.BEER_MUG -> Icons.Default.SportsBar
  }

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
fun SettingsDonateButton(
  preferencesRepository: NavigationPreferencesRepository,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  donateIconRandom: Random = Random.Default,
  donateEasterEggRandom: Random = Random.Default,
  nowTimestampProvider: () -> Long = { System.currentTimeMillis() },
  positiveMessages: List<String> = GOOD_POSITIVE_MESSAGES,
) {
  val view = LocalView.current
  var isInView by remember { mutableStateOf(false) }
  var currentButtonText by rememberSaveable { mutableStateOf(DONATE_DEFAULT_BUTTON_TEXT) }
  val iconVariant = rememberSaveable { pickDonateButtonIconVariant(donateIconRandom) }
  val buttonIcon = remember(iconVariant) { resolveDonateButtonIcon(iconVariant) }
  val iconTestTag = when (iconVariant) {
    DonateButtonIconVariant.DEFAULT -> "donate_button_default_icon"
    DonateButtonIconVariant.COFFEE_MUG -> "donate_button_coffee_icon"
    DonateButtonIconVariant.BEER_MUG -> "donate_button_beer_icon"
  }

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
      positiveMessages = positiveMessages,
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
      imageVector = buttonIcon,
      contentDescription = null,
      modifier = Modifier
        .size(18.dp)
        .testTag(iconTestTag),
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

