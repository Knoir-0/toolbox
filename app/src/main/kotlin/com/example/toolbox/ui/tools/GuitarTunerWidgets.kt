package com.example.toolbox.ui.tools

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.Immutable
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.toolbox.R
import com.example.toolbox.ui.main.AppPermission
import com.example.toolbox.ui.main.NavigationPreferencesBridge
import com.example.toolbox.ui.main.Tool
import com.example.toolbox.ui.main.createGuitarTunerWidgetIntent
import com.example.toolbox.ui.theme.drawWidgetBackgroundTextureOverlay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Responsive layout mode for the Guitar Tuner Home Screen AppWidget ([GuitarTunerWidgetProvider]):
 * - [COMPACT_BAR]: Single-row `4×1` / `3×1` bar (`heightDp < 115f`) with tool badge, `< Tuning >`
 *   cycler, 6 tappable reference-tone string pills (`E A D G B E`), and Mic Listen toggle.
 * - [HERO_GAUGE]: Multi-row `3×2` / `4×2+` card (`heightDp >= 115f`) with `< Tuning >` + `★`
 *   favorite header, semicircular cents gauge + Target/Note/Current Hz readout, and 6 tappable
 *   string reference tiles (`6th`–`1st`).
 */
enum class GuitarTunerWidgetViewStyle {
  COMPACT_BAR,
  HERO_GAUGE,
}

/**
 * Immutable snapshot of the active tuning, favorite presets, live microphone pitch state, and
 * Material 3 palette rendered by [GuitarTunerWidgetProvider].
 */
@Immutable
data class GuitarTunerWidgetState(
  val selectedPreset: GuitarTuningPreset,
  val favoritePresets: Set<GuitarTuningPreset>,
  val isFavorite: Boolean,
  val selectedStringIndex: Int,
  val activeString: GuitarStringSpec,
  val isListening: Boolean,
  val isSignalActive: Boolean,
  val centsOffset: Float,
  val detectedFrequencyHz: Double,
  val isInTune: Boolean,
  val statusBadgeText: String,
  val compactSubtitleText: String,
  val palette: TodoWidgetPalette,
  val errorArgb: Int,
  val onErrorArgb: Int,
  val errorContainerArgb: Int,
  val onErrorContainerArgb: Int,
  val hexagonIconButtons: Boolean = palette.hexagonIconButtons,
  val iconButtonBackgroundRes: Int = palette.iconButtonBackgroundRes,
)

/**
 * Central state resolver, favorite-first tuning cycler, reference-tone dispatcher, Canvas
 * semicircular gauge renderer, and [RemoteViews] builder for the responsive Guitar Tuner Home
 * Screen AppWidget ([GuitarTunerWidgetProvider]).
 *
 * Strictly follows `DESIGN_LANGUAGE.md` Section 5.8 (`16.dp` outer corner radius,
 * `@android:id/background` + `clipToOutline="true"` launcher opt-out, inset `1.dp` border stroke,
 * procedural background texture overlay, and automatic Hexagonify support).
 */
object GuitarTunerWidgets {

  const val ACTION_WIDGET_REFRESH = "com.example.toolbox.tuner.ACTION_WIDGET_REFRESH"
  const val ACTION_WIDGET_PREV_TUNING = "com.example.toolbox.tuner.ACTION_WIDGET_PREV_TUNING"
  const val ACTION_WIDGET_NEXT_TUNING = "com.example.toolbox.tuner.ACTION_WIDGET_NEXT_TUNING"
  const val ACTION_WIDGET_TOGGLE_FAVORITE = "com.example.toolbox.tuner.ACTION_WIDGET_TOGGLE_FAVORITE"
  const val ACTION_WIDGET_PLAY_STRING = "com.example.toolbox.tuner.ACTION_WIDGET_PLAY_STRING"
  const val ACTION_WIDGET_TOGGLE_MIC = "com.example.toolbox.tuner.ACTION_WIDGET_TOGGLE_MIC"
  const val ACTION_WIDGET_STOP_MIC = "com.example.toolbox.tuner.ACTION_WIDGET_STOP_MIC"

  const val EXTRA_STRING_INDEX = "extra_guitar_tuner_widget_string_index"

  const val WIDGET_CORNER_RADIUS_DP = 16f
  const val STRING_TILE_CORNER_RADIUS_DP = 11f
  const val COMPACT_STRING_CORNER_RADIUS_DP = 9f

  /**
   * Height threshold in `dp` below which the widget renders the single-row
   * [GuitarTunerWidgetViewStyle.COMPACT_BAR] layout (`heightDp < 115f`).
   */
  const val COMPACT_TO_HERO_HEIGHT_THRESHOLD_DP = 115f

  /** Silence auto-timeout (`45s`) for the widget microphone foreground service. */
  const val SILENCE_AUTO_STOP_MS = 45_000L

  /** Maximum continuous session duration (`3 min`) for a single widget mic activation. */
  const val MAX_SESSION_DURATION_MS = 180_000L

  /** Minimum interval (`125ms` ≈ 8 fps) between live pitch partial widget updates. */
  const val MIN_WIDGET_UPDATE_INTERVAL_MS = 125L

  /** Brief echo-suppression window (`950ms`) when playing a reference string tone while listening. */
  private const val REFERENCE_TONE_MUTE_WINDOW_MS = 950L

  private const val REQUEST_CODE_OPEN_TUNER = 9300
  private const val REQUEST_CODE_OPEN_SEARCH = 9301
  private const val REQUEST_CODE_PREV_TUNING = 9302
  private const val REQUEST_CODE_NEXT_TUNING = 9303
  private const val REQUEST_CODE_TOGGLE_FAVORITE = 9304
  private const val REQUEST_CODE_TOGGLE_MIC = 9305
  private const val REQUEST_CODE_PLAY_STRING_BASE = 9310 // 9310..9315

  private val STRING_CONTAINER_IDS = intArrayOf(
    R.id.widget_tuner_string_0,
    R.id.widget_tuner_string_1,
    R.id.widget_tuner_string_2,
    R.id.widget_tuner_string_3,
    R.id.widget_tuner_string_4,
    R.id.widget_tuner_string_5,
  )
  private val STRING_BG_IDS = intArrayOf(
    R.id.widget_tuner_string_0_bg,
    R.id.widget_tuner_string_1_bg,
    R.id.widget_tuner_string_2_bg,
    R.id.widget_tuner_string_3_bg,
    R.id.widget_tuner_string_4_bg,
    R.id.widget_tuner_string_5_bg,
  )
  private val STRING_NUM_IDS = intArrayOf(
    R.id.widget_tuner_string_0_num,
    R.id.widget_tuner_string_1_num,
    R.id.widget_tuner_string_2_num,
    R.id.widget_tuner_string_3_num,
    R.id.widget_tuner_string_4_num,
    R.id.widget_tuner_string_5_num,
  )
  private val STRING_NOTE_IDS = intArrayOf(
    R.id.widget_tuner_string_0_note,
    R.id.widget_tuner_string_1_note,
    R.id.widget_tuner_string_2_note,
    R.id.widget_tuner_string_3_note,
    R.id.widget_tuner_string_4_note,
    R.id.widget_tuner_string_5_note,
  )
  private val STRING_HZ_IDS = intArrayOf(
    R.id.widget_tuner_string_0_hz,
    R.id.widget_tuner_string_1_hz,
    R.id.widget_tuner_string_2_hz,
    R.id.widget_tuner_string_3_hz,
    R.id.widget_tuner_string_4_hz,
    R.id.widget_tuner_string_5_hz,
  )

  private val COMPACT_STRING_CONTAINER_IDS = intArrayOf(
    R.id.widget_tuner_compact_string_0,
    R.id.widget_tuner_compact_string_1,
    R.id.widget_tuner_compact_string_2,
    R.id.widget_tuner_compact_string_3,
    R.id.widget_tuner_compact_string_4,
    R.id.widget_tuner_compact_string_5,
  )
  private val COMPACT_STRING_BG_IDS = intArrayOf(
    R.id.widget_tuner_compact_string_0_bg,
    R.id.widget_tuner_compact_string_1_bg,
    R.id.widget_tuner_compact_string_2_bg,
    R.id.widget_tuner_compact_string_3_bg,
    R.id.widget_tuner_compact_string_4_bg,
    R.id.widget_tuner_compact_string_5_bg,
  )
  private val COMPACT_STRING_NOTE_IDS = intArrayOf(
    R.id.widget_tuner_compact_string_0_note,
    R.id.widget_tuner_compact_string_1_note,
    R.id.widget_tuner_compact_string_2_note,
    R.id.widget_tuner_compact_string_3_note,
    R.id.widget_tuner_compact_string_4_note,
    R.id.widget_tuner_compact_string_5_note,
  )

  private val widgetAudioScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  @Volatile
  private var inMemoryPreset: GuitarTuningPreset = GuitarTuningPreset.STANDARD

  @Volatile
  private var inMemoryFavorites: Set<GuitarTuningPreset> = GuitarTunerEngine.DEFAULT_FAVORITE_PRESETS

  @Volatile
  private var inMemorySelectedStringIndex: Int = 0

  @Volatile
  private var inMemoryHasInteractedWithString: Boolean = false

  @Volatile
  private var inMemoryIsListening: Boolean = false

  @Volatile
  private var inMemoryIsSignalActive: Boolean = false

  @Volatile
  private var inMemoryCentsOffset: Float = 0f

  @Volatile
  private var inMemoryDetectedFrequencyHz: Double = GuitarTuningPreset.STANDARD.strings.first().frequencyHz

  @Volatile
  internal var suppressMicUntilElapsedMs: Long = 0L

  fun clearInMemoryStateForTesting() {
    inMemoryPreset = GuitarTuningPreset.STANDARD
    inMemoryFavorites = GuitarTunerEngine.DEFAULT_FAVORITE_PRESETS
    inMemorySelectedStringIndex = 0
    inMemoryHasInteractedWithString = false
    inMemoryIsListening = false
    inMemoryIsSignalActive = false
    inMemoryCentsOffset = 0f
    inMemoryDetectedFrequencyHz = GuitarTuningPreset.STANDARD.strings.first().frequencyHz
    suppressMicUntilElapsedMs = 0L
  }

  /**
   * Resolves whether a widget of dimensions `(widthDp, heightDp)` renders as
   * [GuitarTunerWidgetViewStyle.COMPACT_BAR] or [GuitarTunerWidgetViewStyle.HERO_GAUGE].
   */
  fun resolveWidgetViewStyleForSize(
    widthDp: Float,
    heightDp: Float,
  ): GuitarTunerWidgetViewStyle {
    return if (heightDp < COMPACT_TO_HERO_HEIGHT_THRESHOLD_DP) {
      GuitarTunerWidgetViewStyle.COMPACT_BAR
    } else {
      GuitarTunerWidgetViewStyle.HERO_GAUGE
    }
  }

  /**
   * Formats a guitar string number (`6..1`) as `"6th"`, `"5th"`, `"4th"`, `"3rd"`, `"2nd"`, `"1st"`.
   */
  fun formatOrdinalStringNumber(stringNumber: Int): String = when (stringNumber) {
    1 -> "1st"
    2 -> "2nd"
    3 -> "3rd"
    else -> "${stringNumber}th"
  }

  /**
   * Formats a cents offset (`-50f..+50f`) as `"+4 ¢"`, `"-12 ¢"`, or `"0 ¢"`.
   */
  fun formatSignedCents(centsOffset: Float): String {
    val rounded = centsOffset.roundToInt()
    return when {
      rounded > 0 -> "+$rounded ¢"
      else -> "$rounded ¢"
    }
  }

  fun loadSelectedPreset(context: Context? = null): GuitarTuningPreset {
    if (context != null) {
      try {
        val repo = SharedPreferencesGuitarTunerRepository(context)
        val loaded = repo.loadSelectedPreset()
        inMemoryPreset = loaded
        return loaded
      } catch (_: Throwable) {}
    }
    return inMemoryPreset
  }

  fun saveSelectedPreset(context: Context?, preset: GuitarTuningPreset) {
    inMemoryPreset = preset
    if (context != null) {
      try {
        SharedPreferencesGuitarTunerRepository(context).saveSelectedPreset(preset)
      } catch (_: Throwable) {}
    }
  }

  fun loadFavoritePresets(context: Context? = null): Set<GuitarTuningPreset> {
    if (context != null) {
      try {
        val loaded = SharedPreferencesGuitarTunerRepository(context).loadFavoritePresets()
        inMemoryFavorites = loaded
        return loaded
      } catch (_: Throwable) {}
    }
    return inMemoryFavorites
  }

  fun saveFavoritePresets(context: Context?, favorites: Set<GuitarTuningPreset>) {
    inMemoryFavorites = favorites
    if (context != null) {
      try {
        SharedPreferencesGuitarTunerRepository(context).saveFavoritePresets(favorites)
      } catch (_: Throwable) {}
    }
  }

  /**
   * Returns the ordered list of presets cycled by the widget's `<` and `>` buttons:
   * cycles ★ Favorite tunings in catalog order when at least 2 favorites exist, or falls back to
   * all 22 [GuitarTuningPreset] entries when 0 or 1 tunings are starred so `<` / `>` always advances.
   */
  fun resolveCyclePool(
    favorites: Set<GuitarTuningPreset>,
    catalog: List<GuitarTuningPreset> = GuitarTuningPreset.entries,
  ): List<GuitarTuningPreset> {
    val orderedFavorites = catalog.filter { it in favorites }
    return if (orderedFavorites.size >= 2) orderedFavorites else catalog
  }

  /**
   * Advances or reverses the active [GuitarTuningPreset] by `direction` (`-1` or `+1`), persists it,
   * resets transient pitch offset, and refreshes pinned widgets.
   */
  fun cyclePresetFromWidget(
    context: Context? = null,
    direction: Int,
  ): GuitarTuningPreset {
    val current = loadSelectedPreset(context)
    val favorites = loadFavoritePresets(context)
    val pool = resolveCyclePool(favorites)
    if (pool.isEmpty()) return current

    val step = if (direction < 0) -1 else 1
    val currentIndex = pool.indexOf(current)
    val nextPreset = if (currentIndex >= 0) {
      val nextIdx = ((currentIndex + step) % pool.size + pool.size) % pool.size
      pool[nextIdx]
    } else {
      if (step > 0) pool.first() else pool.last()
    }

    saveSelectedPreset(context, nextPreset)
    inMemorySelectedStringIndex = 0
    inMemoryHasInteractedWithString = false
    inMemoryCentsOffset = 0f
    inMemoryIsSignalActive = false
    inMemoryDetectedFrequencyHz = nextPreset.strings.first().frequencyHz
    if (context != null) {
      updateAllWidgets(context)
    }
    return nextPreset
  }

  /**
   * Toggles whether the currently active [GuitarTuningPreset] is in ★ Favorites (shared with
   * Guitar Tuner & Chord Book) and refreshes pinned widgets.
   */
  fun toggleFavoriteFromWidget(context: Context? = null): Boolean {
    val current = loadSelectedPreset(context)
    val favorites = loadFavoritePresets(context)
    val updated = GuitarTunerEngine.toggleFavorite(favorites, current)
    saveFavoritePresets(context, updated)
    if (context != null) {
      updateAllWidgets(context)
    }
    return current in updated
  }

  /**
   * Selects string [stringIndex] (`0..5`, 6th string down to 1st string), plays its plucked
   * reference guitar tone when [playAudio] is `true`, briefly mutes mic pitch updates to avoid
   * speaker self-feedback, and refreshes pinned widgets.
   */
  fun selectAndPlayStringFromWidget(
    context: Context? = null,
    stringIndex: Int,
    playAudio: Boolean = true,
  ): GuitarStringSpec {
    val preset = loadSelectedPreset(context)
    val safeIdx = stringIndex.coerceIn(0, preset.strings.lastIndex)
    val spec = preset.strings[safeIdx]
    inMemorySelectedStringIndex = safeIdx
    inMemoryHasInteractedWithString = true
    if (!inMemoryIsSignalActive) {
      inMemoryDetectedFrequencyHz = spec.frequencyHz
      inMemoryCentsOffset = 0f
    }
    if (playAudio) {
      try {
        suppressMicUntilElapsedMs = SystemClock.elapsedRealtime() + REFERENCE_TONE_MUTE_WINDOW_MS
      } catch (_: Throwable) {}
      widgetAudioScope.launch {
        SoundSynthesizer.playPluckedTone(spec.frequencyHz)
      }
    }
    if (context != null) {
      updateAllWidgets(context)
    }
    return spec
  }

  /**
   * Applies a live microphone state update from [GuitarTunerWidgetService] (or unit tests).
   */
  fun applyLivePitchReading(
    isListening: Boolean,
    isSignalActive: Boolean,
    stringIndex: Int = inMemorySelectedStringIndex,
    centsOffset: Float = 0f,
    detectedFrequencyHz: Double = 0.0,
    presetOverride: GuitarTuningPreset? = null,
  ) {
    val preset = presetOverride ?: inMemoryPreset
    val safeIdx = stringIndex.coerceIn(0, preset.strings.lastIndex)
    inMemoryIsListening = isListening
    inMemoryIsSignalActive = isListening && isSignalActive
    inMemorySelectedStringIndex = safeIdx
    if (isListening && isSignalActive) {
      inMemoryHasInteractedWithString = true
      inMemoryCentsOffset = centsOffset.coerceIn(-50f, 50f)
      inMemoryDetectedFrequencyHz = if (detectedFrequencyHz > 0.0) {
        detectedFrequencyHz
      } else {
        preset.strings[safeIdx].frequencyHz
      }
    } else {
      inMemoryCentsOffset = 0f
      inMemoryDetectedFrequencyHz = preset.strings[safeIdx].frequencyHz
    }
  }

  /**
   * Stops any active widget microphone listening session and resets live pitch state to idle.
   */
  fun stopListeningSession(
    context: Context? = null,
    refreshWidgets: Boolean = true,
  ) {
    val wasListening = inMemoryIsListening || inMemoryIsSignalActive
    inMemoryIsListening = false
    inMemoryIsSignalActive = false
    inMemoryCentsOffset = 0f
    if (context != null) {
      GuitarTunerWidgetService.stopService(context)
      if (refreshWidgets && wasListening) {
        updateAllWidgets(context)
      }
    }
  }

  /**
   * Resolves the current [GuitarTunerWidgetState] from persisted preferences, live microphone state,
   * and the user's Material 3 theme palette.
   */
  fun resolveWidgetState(
    context: Context? = null,
    presetOverride: GuitarTuningPreset? = null,
    favoritesOverride: Set<GuitarTuningPreset>? = null,
  ): GuitarTunerWidgetState {
    val preset = presetOverride ?: loadSelectedPreset(context)
    val favorites = favoritesOverride ?: loadFavoritePresets(context)
    val palette = TodoListWidgets.resolveWidgetPalette(context)

    val safeIndex = inMemorySelectedStringIndex.coerceIn(0, preset.strings.lastIndex)
    val activeString = preset.strings[safeIndex]
    val isListening = inMemoryIsListening
    val isSignalActive = isListening && inMemoryIsSignalActive
    val cents = if (isSignalActive) inMemoryCentsOffset.coerceIn(-50f, 50f) else 0f
    val detectedHz = if (isSignalActive && inMemoryDetectedFrequencyHz > 0.0) {
      inMemoryDetectedFrequencyHz
    } else {
      activeString.frequencyHz
    }
    val isInTune = isSignalActive && abs(cents) <= GUITAR_TUNER_IN_TUNE_CENTS

    val statusBadgeText = when {
      !isListening -> "TAP MIC"
      !isSignalActive -> "LISTENING"
      isInTune -> "IN TUNE"
      cents < 0f -> "FLAT (♭)"
      else -> "SHARP (♯)"
    }

    val compactSubtitleText = when {
      isInTune -> "${formatOrdinalStringNumber(activeString.stringNumber)} ${activeString.noteName} · IN TUNE"
      isSignalActive -> "${formatOrdinalStringNumber(activeString.stringNumber)} ${activeString.noteName} · ${formatSignedCents(cents)}"
      isListening -> "Listening for strings…"
      inMemoryHasInteractedWithString ->
        "${formatOrdinalStringNumber(activeString.stringNumber)} ${activeString.noteName} · ${activeString.frequencyHz.roundToInt()} Hz"
      else -> "Tap string or mic"
    }

    // Pure bitwise RGB luminance check so unit tests work on plain JVM without mocked Android Color
    val surfR = (palette.surfaceArgb ushr 16) and 0xFF
    val surfG = (palette.surfaceArgb ushr 8) and 0xFF
    val surfB = palette.surfaceArgb and 0xFF
    val isDarkSurface = (surfR * 0.299f + surfG * 0.587f + surfB * 0.114f) < 128f
    val errorArgb = if (isDarkSurface) 0xFFFFB4AB.toInt() else 0xFFBA1A1A.toInt()
    val onErrorArgb = if (isDarkSurface) 0xFF690005.toInt() else 0xFFFFFFFF.toInt()
    val errorContainerArgb = if (isDarkSurface) 0xFF93000A.toInt() else 0xFFFFDAD6.toInt()
    val onErrorContainerArgb = if (isDarkSurface) 0xFFFFDAD6.toInt() else 0xFF410002.toInt()

    return GuitarTunerWidgetState(
      selectedPreset = preset,
      favoritePresets = favorites,
      isFavorite = preset in favorites,
      selectedStringIndex = safeIndex,
      activeString = activeString,
      isListening = isListening,
      isSignalActive = isSignalActive,
      centsOffset = cents,
      detectedFrequencyHz = detectedHz,
      isInTune = isInTune,
      statusBadgeText = statusBadgeText,
      compactSubtitleText = compactSubtitleText,
      palette = palette,
      errorArgb = errorArgb,
      onErrorArgb = onErrorArgb,
      errorContainerArgb = errorContainerArgb,
      onErrorContainerArgb = onErrorContainerArgb,
    )
  }

  private fun blendArgb(baseArgb: Int, overlayArgb: Int, fraction: Float): Int {
    val t = fraction.coerceIn(0f, 1f)
    val inv = 1f - t
    val baseR = (baseArgb ushr 16) and 0xFF
    val baseG = (baseArgb ushr 8) and 0xFF
    val baseB = baseArgb and 0xFF
    val overR = (overlayArgb ushr 16) and 0xFF
    val overG = (overlayArgb ushr 8) and 0xFF
    val overB = overlayArgb and 0xFF
    val r = (baseR * inv + overR * t).roundToInt().coerceIn(0, 255)
    val g = (baseG * inv + overG * t).roundToInt().coerceIn(0, 255)
    val b = (baseB * inv + overB * t).roundToInt().coerceIn(0, 255)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
  }

  private fun withAlpha(argb: Int, alphaFraction: Float): Int {
    val a = (alphaFraction.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
    return (argb and 0x00FFFFFF) or (a shl 24)
  }

  /**
   * Renders the `16.dp` rounded outer widget card background [Bitmap] with subtle pitch glow,
   * procedural `BackgroundTexture` overlay, and non-clipped inset `1.dp` border (`DESIGN_LANGUAGE.md`
   * Section 5.8).
   */
  fun renderWidgetCardBackgroundBitmap(
    state: GuitarTunerWidgetState,
    widthPx: Int = 440,
    heightPx: Int = 260,
    cornerRadiusPx: Float = 32f,
    borderWidthPx: Float = 2f,
  ): Bitmap? {
    val safeW = widthPx.coerceIn(140, 1200)
    val safeH = heightPx.coerceIn(80, 1200)
    return try {
      val palette = state.palette
      val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      val w = safeW.toFloat()
      val h = safeH.toFloat()
      val fillRect = RectF(0f, 0f, w, h)
      val fillRadius = min(cornerRadiusPx, min(w, h) * 0.5f)

      val baseContainerArgb = if (state.isInTune) {
        blendArgb(palette.surfaceArgb, palette.primaryContainerArgb, 0.28f)
      } else {
        palette.surfaceArgb
      }
      val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = baseContainerArgb
      }
      canvas.drawRoundRect(fillRect, fillRadius, fillRadius, fillPaint)

      val glowAccent = when {
        state.isInTune -> palette.primaryArgb
        state.isSignalActive && abs(state.centsOffset) <= 15f -> palette.tertiaryArgb
        state.isSignalActive -> state.errorArgb
        else -> palette.primaryArgb
      }
      val glowAlpha = when {
        state.isInTune -> 0.20f
        state.isListening -> 0.12f
        else -> 0.08f
      }
      val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = RadialGradient(
          w * 0.5f,
          h * 0.44f,
          max(w, h) * 0.56f,
          intArrayOf(
            withAlpha(glowAccent, glowAlpha),
            withAlpha(glowAccent, 0f),
          ),
          floatArrayOf(0f, 1f),
          Shader.TileMode.CLAMP,
        )
      }
      canvas.drawRoundRect(fillRect, fillRadius, fillRadius, glowPaint)

      drawWidgetBackgroundTextureOverlay(
        bitmap = bitmap,
        cornerRadiusPx = fillRadius,
        texture = palette.backgroundTexture,
        primaryColor = androidx.compose.ui.graphics.Color(palette.primaryArgb),
        tertiaryColor = androidx.compose.ui.graphics.Color(palette.tertiaryArgb),
        secondaryColor = androidx.compose.ui.graphics.Color(palette.secondaryArgb),
        onSurfaceColor = androidx.compose.ui.graphics.Color(palette.onSurfaceArgb),
        isDarkTheme = palette.isDarkTheme,
      )

      val effectiveBorderWidth = if (state.isInTune) {
        max(borderWidthPx * 1.6f, 2.5f)
      } else {
        borderWidthPx
      }
      if (effectiveBorderWidth > 0f) {
        val strokeInset = max(effectiveBorderWidth * 1.25f, 1.5f)
        val borderRect = RectF(strokeInset, strokeInset, w - strokeInset, h - strokeInset)
        val borderRadius = max(
          0f,
          min(cornerRadiusPx + effectiveBorderWidth, min(borderRect.width(), borderRect.height()) * 0.5f),
        )
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          style = Paint.Style.STROKE
          strokeWidth = effectiveBorderWidth
          color = if (state.isInTune) palette.primaryArgb else palette.borderArgb
        }
        canvas.drawRoundRect(borderRect, borderRadius, borderRadius, borderPaint)
      }

      bitmap
    } catch (_: Throwable) {
      null
    }
  }

  /**
   * Renders a pill or rounded string-tile [Bitmap] (automatically using horizontal-aligned hexagon
   * geometry when [hexagonShape] is `true`).
   */
  fun renderPillOrTileBitmap(
    fillArgb: Int,
    borderArgb: Int,
    widthPx: Int,
    heightPx: Int,
    cornerRadiusPx: Float,
    borderWidthPx: Float = 2f,
    hexagonShape: Boolean = false,
  ): Bitmap? {
    val safeW = widthPx.coerceIn(20, 900)
    val safeH = heightPx.coerceIn(16, 400)
    return try {
      val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      val w = safeW.toFloat()
      val h = safeH.toFloat()

      val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = fillArgb
      }

      if (hexagonShape) {
        val inset = if (borderWidthPx > 0f) max(borderWidthPx * 0.75f, 1f) else 0f
        val left = inset
        val top = inset
        val right = w - inset
        val bottom = h - inset
        val cy = (top + bottom) * 0.5f
        val pointDepth = min((right - left) * 0.25f, (bottom - top) * 0.46f)
        val hexPath = Path().apply {
          moveTo(left + pointDepth, top)
          lineTo(right - pointDepth, top)
          lineTo(right, cy)
          lineTo(right - pointDepth, bottom)
          lineTo(left + pointDepth, bottom)
          lineTo(left, cy)
          close()
        }
        canvas.drawPath(hexPath, fillPaint)
        if (borderWidthPx > 0f && (borderArgb ushr 24) != 0) {
          val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderWidthPx
            strokeJoin = Paint.Join.MITER
            color = borderArgb
          }
          canvas.drawPath(hexPath, strokePaint)
        }
      } else {
        val r = min(cornerRadiusPx, min(w, h) * 0.5f)
        canvas.drawRoundRect(RectF(0f, 0f, w, h), r, r, fillPaint)
        if (borderWidthPx > 0f && (borderArgb ushr 24) != 0) {
          val inset = max(borderWidthPx * 0.75f, 1f)
          val borderRect = RectF(inset, inset, w - inset, h - inset)
          val br = min(r, min(borderRect.width(), borderRect.height()) * 0.5f)
          val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderWidthPx
            color = borderArgb
          }
          canvas.drawRoundRect(borderRect, br, br, strokePaint)
        }
      }
      bitmap
    } catch (_: Throwable) {
      null
    }
  }

  /**
   * Renders the centerpiece semicircular cents gauge [Bitmap] (matching `TunerGaugeCanvas` and the
   * Target / Note / Current readout in [GuitarTunerScreen]).
   */
  fun renderSemicircularGaugeBitmap(
    state: GuitarTunerWidgetState,
    widthPx: Int = 400,
    heightPx: Int = 180,
  ): Bitmap? {
    val safeW = widthPx.coerceIn(140, 1000)
    val safeH = heightPx.coerceIn(72, 650)
    return try {
      val palette = state.palette
      val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      val w = safeW.toFloat()
      val h = safeH.toFloat()
      val minDim = min(w, h)

      // Reserve bottom strip for Target Hz | Note + Cents | Current Hz readout
      val readoutBandH = (h * 0.30f).coerceIn(22f, 72f)
      val gaugeAreaH = (h - readoutBandH * 0.65f).coerceAtLeast(44f)
      val cx = w * 0.5f
      val cy = gaugeAreaH * 0.90f
      val radius = min(w * 0.39f, gaugeAreaH * 0.79f).coerceAtLeast(28f)
      val arcStroke = (radius * 0.145f).coerceIn(6f, 22f)

      val startAngle = 195f
      val sweepAngle = 150f
      val arcRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)

      // 1. Background semicircular track
      val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = arcStroke
        strokeCap = Paint.Cap.ROUND
        color = withAlpha(palette.onSurfaceVariantArgb, 0.18f)
      }
      canvas.drawArc(arcRect, startAngle, sweepAngle, false, trackPaint)

      // 2. Center "In Tune" sweet spot arc (±GUITAR_TUNER_IN_TUNE_CENTS)
      val sweetSpotSweep = sweepAngle * ((GUITAR_TUNER_IN_TUNE_CENTS * 2f) / 100f)
      val sweetSpotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = arcStroke
        strokeCap = Paint.Cap.BUTT
        color = withAlpha(palette.primaryArgb, if (state.isInTune) 0.92f else 0.50f)
      }
      canvas.drawArc(arcRect, 270f - sweetSpotSweep * 0.5f, sweetSpotSweep, false, sweetSpotPaint)

      // 3. Tick marks from -50 to +50 cents every 5 cents
      val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
      }
      for (c in -50..50 step 5) {
        val fraction = c / 50f
        val angleRad = (270.0 + fraction * (sweepAngle / 2.0)) * (PI / 180.0)
        val isMajor = c % 25 == 0
        val innerR = radius * if (isMajor) 0.76f else 0.82f
        val outerR = radius * 0.91f
        tickPaint.strokeWidth = if (isMajor) max(2f, minDim * 0.018f) else max(1f, minDim * 0.010f)
        tickPaint.color = when {
          c == 0 -> palette.primaryArgb
          isMajor -> withAlpha(palette.onSurfaceVariantArgb, 0.85f)
          else -> withAlpha(palette.onSurfaceVariantArgb, 0.40f)
        }
        canvas.drawLine(
          cx + (innerR * cos(angleRad)).toFloat(),
          cy + (innerR * sin(angleRad)).toFloat(),
          cx + (outerR * cos(angleRad)).toFloat(),
          cy + (outerR * sin(angleRad)).toFloat(),
          tickPaint,
        )
      }

      // 4. Needle angle & color
      val clampedCents = if (state.isSignalActive) state.centsOffset.coerceIn(-50f, 50f) else 0f
      val needleAngleRad = (270.0 + (clampedCents / 50.0) * (sweepAngle / 2.0)) * (PI / 180.0)
      val needleArgb = when {
        !state.isSignalActive -> palette.primaryArgb
        state.isInTune -> palette.primaryArgb
        abs(clampedCents) <= 15f -> palette.tertiaryArgb
        else -> state.errorArgb
      }

      val tipX = cx + (radius * 0.88f * cos(needleAngleRad)).toFloat()
      val tipY = cy + (radius * 0.88f * sin(needleAngleRad)).toFloat()
      val glowR = (radius * 0.26f).coerceIn(10f, 42f)
      val tipGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = RadialGradient(
          tipX,
          tipY,
          glowR,
          intArrayOf(
            withAlpha(needleArgb, if (state.isSignalActive) 0.40f else 0.22f),
            withAlpha(needleArgb, 0f),
          ),
          floatArrayOf(0f, 1f),
          Shader.TileMode.CLAMP,
        )
      }
      canvas.drawCircle(tipX, tipY, glowR, tipGlowPaint)

      val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = (radius * 0.052f).coerceIn(2.5f, 8f)
        strokeCap = Paint.Cap.ROUND
        color = if (state.isSignalActive) needleArgb else withAlpha(needleArgb, 0.72f)
      }
      canvas.drawLine(cx, cy, tipX, tipY, needlePaint)

      val pivotOuterR = (radius * 0.105f).coerceIn(4.5f, 16f)
      val pivotOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = needleArgb
      }
      canvas.drawCircle(cx, cy, pivotOuterR, pivotOuterPaint)

      val pivotInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = palette.onPrimaryArgb
      }
      canvas.drawCircle(cx, cy, pivotOuterR * 0.42f, pivotInnerPaint)

      // 5. Bottom flanking readouts: TARGET Hz | Active/Detected Note + Cents | CURRENT Hz
      val labelSize = (h * 0.082f).coerceIn(9f, 20f)
      val valueSize = (h * 0.118f).coerceIn(12f, 28f)
      val centerNoteSize = (h * 0.195f).coerceIn(18f, 48f)
      val centerSubSize = (h * 0.102f).coerceIn(10f, 24f)

      val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = labelSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = palette.onSurfaceVariantArgb
      }
      val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = valueSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = palette.onSurfaceArgb
      }
      val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = centerNoteSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = if (state.isInTune) palette.primaryArgb else palette.onSurfaceArgb
      }
      val centsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = centerSubSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = if (state.isSignalActive) needleArgb else palette.onSurfaceVariantArgb
      }

      val bottomBaseline = h - max(3f, h * 0.025f)
      val sideLabelBaseline = bottomBaseline - valueSize * 1.12f

      if (w >= 210f) {
        val leftX = w * 0.19f
        val rightX = w * 0.81f
        canvas.drawText("TARGET", leftX, sideLabelBaseline, labelPaint)
        canvas.drawText(
          String.format(Locale.US, "%.1f Hz", state.activeString.frequencyHz),
          leftX,
          bottomBaseline,
          valuePaint,
        )

        canvas.drawText("CURRENT", rightX, sideLabelBaseline, labelPaint)
        val currentHzText = if (state.isSignalActive) {
          String.format(Locale.US, "%.1f Hz", state.detectedFrequencyHz)
        } else {
          "--"
        }
        canvas.drawText(currentHzText, rightX, bottomBaseline, valuePaint)
      }

      val centerNoteText = "${state.activeString.noteName}${state.activeString.octave}"
      val centerSubText = when {
        state.isInTune -> "IN TUNE · ${formatSignedCents(state.centsOffset)}"
        state.isSignalActive -> formatSignedCents(state.centsOffset)
        state.isListening -> "Pluck any string"
        else -> "${formatOrdinalStringNumber(state.activeString.stringNumber)} string"
      }
      val centerNoteBaseline = bottomBaseline - centerSubSize * 1.14f
      canvas.drawText(centerNoteText, cx, centerNoteBaseline, notePaint)
      canvas.drawText(centerSubText, cx, bottomBaseline, centsPaint)

      bitmap
    } catch (_: Throwable) {
      null
    }
  }

  fun buildOpenTunerPendingIntent(
    context: Context,
    preset: GuitarTuningPreset,
    openSearch: Boolean = false,
  ): PendingIntent {
    val intent = createGuitarTunerWidgetIntent(
      context = context,
      presetName = preset.name,
      openSearch = openSearch,
    )
    val requestCode = if (openSearch) REQUEST_CODE_OPEN_SEARCH else REQUEST_CODE_OPEN_TUNER
    return PendingIntent.getActivity(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun buildBroadcastPendingIntent(
    context: Context,
    action: String,
    requestCode: Int,
    stringIndex: Int? = null,
  ): PendingIntent {
    val intent = Intent(context, GuitarTunerWidgetProvider::class.java).apply {
      this.action = action
      if (stringIndex != null) {
        putExtra(EXTRA_STRING_INDEX, stringIndex)
      }
    }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  /**
   * Builds the full [RemoteViews] for a [GuitarTunerWidgetProvider] instance, automatically
   * choosing [GuitarTunerWidgetViewStyle.COMPACT_BAR] or [GuitarTunerWidgetViewStyle.HERO_GAUGE]
   * based on widget dimensions.
   */
  fun buildWidgetRemoteViews(
    context: Context,
    appWidgetId: Int,
    state: GuitarTunerWidgetState = resolveWidgetState(context),
    options: Bundle? = null,
  ): RemoteViews {
    val (widthDp, heightDp) = MusicPlayerWidgets.resolveWidgetSizeDp(
      context = context,
      options = options,
      defaultWidthDp = 260f,
      defaultHeightDp = 155f,
    )
    return when (resolveWidgetViewStyleForSize(widthDp, heightDp)) {
      GuitarTunerWidgetViewStyle.COMPACT_BAR -> buildCompactRemoteViews(
        context = context,
        state = state,
        widthDp = widthDp,
        heightDp = heightDp,
      )
      GuitarTunerWidgetViewStyle.HERO_GAUGE -> buildHeroRemoteViews(
        context = context,
        state = state,
        widthDp = widthDp,
        heightDp = heightDp,
      )
    }
  }

  private fun buildCompactRemoteViews(
    context: Context,
    state: GuitarTunerWidgetState,
    widthDp: Float,
    heightDp: Float,
  ): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_guitar_tuner_compact)
    val palette = state.palette
    val density = try {
      context.resources.displayMetrics.density.coerceIn(1f, 4f)
    } catch (_: Throwable) {
      2f
    }

    val rawWidthPx = (widthDp * density).coerceAtLeast(180f)
    val rawHeightPx = (heightDp * density).coerceAtLeast(80f)
    val maxDimPx = 900f
    val scaleFactor = if (max(rawWidthPx, rawHeightPx) > maxDimPx) {
      maxDimPx / max(rawWidthPx, rawHeightPx)
    } else {
      1f
    }
    val bgWidthPx = (rawWidthPx * scaleFactor).roundToInt().coerceAtLeast(180)
    val bgHeightPx = (rawHeightPx * scaleFactor).roundToInt().coerceAtLeast(80)

    renderWidgetCardBackgroundBitmap(
      state = state,
      widthPx = bgWidthPx,
      heightPx = bgHeightPx,
      cornerRadiusPx = WIDGET_CORNER_RADIUS_DP * density * scaleFactor,
      borderWidthPx = max(1f, 1f * density * scaleFactor),
    )?.let { bgBmp ->
      views.setImageViewBitmap(R.id.widget_tuner_compact_background, bgBmp)
    }

    // Leading tool icon badge
    views.setImageViewResource(R.id.widget_tuner_compact_badge_bg, state.iconButtonBackgroundRes)
    views.setInt(R.id.widget_tuner_compact_badge_bg, "setColorFilter", palette.primaryContainerArgb)
    views.setInt(R.id.widget_tuner_compact_badge_icon, "setColorFilter", palette.primaryArgb)

    // Preset cycler & live pitch subtitle
    views.setInt(R.id.widget_tuner_compact_prev, "setColorFilter", palette.onSurfaceVariantArgb)
    views.setInt(R.id.widget_tuner_compact_next, "setColorFilter", palette.onSurfaceVariantArgb)
    views.setTextViewText(R.id.widget_tuner_compact_preset_text, state.selectedPreset.label)
    views.setTextColor(R.id.widget_tuner_compact_preset_text, palette.onSurfaceArgb)
    views.setTextViewText(R.id.widget_tuner_compact_subtitle, state.compactSubtitleText)
    val subtitleColor = when {
      state.isInTune -> palette.primaryArgb
      state.isSignalActive && abs(state.centsOffset) <= 15f -> palette.tertiaryArgb
      state.isSignalActive -> state.errorArgb
      else -> palette.onSurfaceVariantArgb
    }
    views.setTextColor(R.id.widget_tuner_compact_subtitle, subtitleColor)

    // 6 String Pills
    bindCompactStringPills(views, state, density)

    // Right Mic Listen Toggle
    val micBgColor = when {
      state.isInTune -> palette.primaryArgb
      state.isListening -> state.errorContainerArgb
      else -> palette.primaryArgb
    }
    val micIconColor = when {
      state.isInTune -> palette.onPrimaryArgb
      state.isListening -> state.onErrorContainerArgb
      else -> palette.onPrimaryArgb
    }
    views.setImageViewResource(R.id.widget_tuner_compact_mic_bg, state.iconButtonBackgroundRes)
    views.setInt(R.id.widget_tuner_compact_mic_bg, "setColorFilter", micBgColor)
    views.setImageViewResource(
      R.id.widget_tuner_compact_mic_icon,
      if (state.isListening) R.drawable.ic_widget_stop else R.drawable.ic_widget_mic,
    )
    views.setInt(R.id.widget_tuner_compact_mic_icon, "setColorFilter", micIconColor)

    // Click PendingIntents
    val openTunerIntent = buildOpenTunerPendingIntent(context, state.selectedPreset, openSearch = false)
    val openSearchIntent = buildOpenTunerPendingIntent(context, state.selectedPreset, openSearch = true)
    val prevIntent = buildBroadcastPendingIntent(context, ACTION_WIDGET_PREV_TUNING, REQUEST_CODE_PREV_TUNING)
    val nextIntent = buildBroadcastPendingIntent(context, ACTION_WIDGET_NEXT_TUNING, REQUEST_CODE_NEXT_TUNING)
    val micIntent = buildBroadcastPendingIntent(context, ACTION_WIDGET_TOGGLE_MIC, REQUEST_CODE_TOGGLE_MIC)

    views.setOnClickPendingIntent(R.id.widget_tuner_compact_badge, openTunerIntent)
    views.setOnClickPendingIntent(R.id.widget_tuner_compact_preset_text, openSearchIntent)
    views.setOnClickPendingIntent(R.id.widget_tuner_compact_subtitle, openTunerIntent)
    views.setOnClickPendingIntent(R.id.widget_tuner_compact_prev, prevIntent)
    views.setOnClickPendingIntent(R.id.widget_tuner_compact_next, nextIntent)
    views.setOnClickPendingIntent(R.id.widget_tuner_compact_mic_button, micIntent)

    for (idx in 0 until 6) {
      val playStringIntent = buildBroadcastPendingIntent(
        context = context,
        action = ACTION_WIDGET_PLAY_STRING,
        requestCode = REQUEST_CODE_PLAY_STRING_BASE + idx,
        stringIndex = idx,
      )
      views.setOnClickPendingIntent(COMPACT_STRING_CONTAINER_IDS[idx], playStringIntent)
    }

    return views
  }

  private fun bindCompactStringPills(
    views: RemoteViews,
    state: GuitarTunerWidgetState,
    density: Float,
  ) {
    val palette = state.palette
    val tileW = (30f * density).roundToInt().coerceAtLeast(24)
    val tileH = (32f * density).roundToInt().coerceAtLeast(28)
    val cornerPx = COMPACT_STRING_CORNER_RADIUS_DP * density
    val borderPx = max(1f, 1f * density)

    val unselectedBmp = renderPillOrTileBitmap(
      fillArgb = palette.itemCardArgb,
      borderArgb = palette.borderArgb,
      widthPx = tileW,
      heightPx = tileH,
      cornerRadiusPx = cornerPx,
      borderWidthPx = borderPx,
      hexagonShape = false,
    )
    val highlightSelected = state.isSignalActive || inMemoryHasInteractedWithString
    val selectedBmp = if (highlightSelected) {
      renderPillOrTileBitmap(
        fillArgb = if (state.isInTune) palette.primaryArgb else palette.primaryContainerArgb,
        borderArgb = palette.primaryArgb,
        widthPx = tileW,
        heightPx = tileH,
        cornerRadiusPx = cornerPx,
        borderWidthPx = max(2f, 1.8f * density),
        hexagonShape = false,
      )
    } else {
      null
    }

    state.selectedPreset.strings.forEachIndexed { idx, spec ->
      val isSelected = highlightSelected && idx == state.selectedStringIndex
      val bmp = if (isSelected) selectedBmp else unselectedBmp
      if (bmp != null) {
        views.setImageViewBitmap(COMPACT_STRING_BG_IDS[idx], bmp)
      }
      views.setTextViewText(COMPACT_STRING_NOTE_IDS[idx], spec.noteName)
      val textColor = when {
        isSelected && state.isInTune -> palette.onPrimaryArgb
        isSelected -> palette.onPrimaryContainerArgb
        else -> palette.onSurfaceArgb
      }
      views.setTextColor(COMPACT_STRING_NOTE_IDS[idx], textColor)
    }
  }

  private fun buildHeroRemoteViews(
    context: Context,
    state: GuitarTunerWidgetState,
    widthDp: Float,
    heightDp: Float,
  ): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_guitar_tuner)
    val palette = state.palette
    val density = try {
      context.resources.displayMetrics.density.coerceIn(1f, 4f)
    } catch (_: Throwable) {
      2f
    }

    val rawWidthPx = (widthDp * density).coerceAtLeast(180f)
    val rawHeightPx = (heightDp * density).coerceAtLeast(130f)
    val maxDimPx = 1000f
    val scaleFactor = if (max(rawWidthPx, rawHeightPx) > maxDimPx) {
      maxDimPx / max(rawWidthPx, rawHeightPx)
    } else {
      1f
    }
    val bgWidthPx = (rawWidthPx * scaleFactor).roundToInt().coerceAtLeast(180)
    val bgHeightPx = (rawHeightPx * scaleFactor).roundToInt().coerceAtLeast(130)

    // 1. Hero Card Background
    renderWidgetCardBackgroundBitmap(
      state = state,
      widthPx = bgWidthPx,
      heightPx = bgHeightPx,
      cornerRadiusPx = WIDGET_CORNER_RADIUS_DP * density * scaleFactor,
      borderWidthPx = max(1f, 1f * density * scaleFactor),
    )?.let { bgBmp ->
      views.setImageViewBitmap(R.id.widget_tuner_background, bgBmp)
    }

    // 2. Top Header Controls: [<] [Tuning Pill] [>] [★] ... [Status Pill] [Mic Toggle]
    views.setImageViewResource(R.id.widget_tuner_prev_bg, state.iconButtonBackgroundRes)
    views.setInt(R.id.widget_tuner_prev_bg, "setColorFilter", palette.itemCardArgb)
    views.setInt(R.id.widget_tuner_prev_icon, "setColorFilter", palette.onSurfaceArgb)

    views.setImageViewResource(R.id.widget_tuner_next_bg, state.iconButtonBackgroundRes)
    views.setInt(R.id.widget_tuner_next_bg, "setColorFilter", palette.itemCardArgb)
    views.setInt(R.id.widget_tuner_next_icon, "setColorFilter", palette.onSurfaceArgb)

    renderPillOrTileBitmap(
      fillArgb = palette.itemCardArgb,
      borderArgb = palette.borderArgb,
      widthPx = (116f * density).roundToInt(),
      heightPx = (26f * density).roundToInt(),
      cornerRadiusPx = 13f * density,
      borderWidthPx = max(1f, 1f * density),
      hexagonShape = state.hexagonIconButtons,
    )?.let { pillBmp ->
      views.setImageViewBitmap(R.id.widget_tuner_preset_pill_bg, pillBmp)
    }
    views.setInt(R.id.widget_tuner_preset_icon, "setColorFilter", palette.primaryArgb)
    views.setTextViewText(R.id.widget_tuner_preset_text, state.selectedPreset.label)
    views.setTextColor(R.id.widget_tuner_preset_text, palette.onSurfaceArgb)

    // Favorite Star button (hidden on very narrow widths < 215dp to keep header spacious)
    views.setViewVisibility(
      R.id.widget_tuner_fav_button,
      if (widthDp >= 215f) View.VISIBLE else View.GONE,
    )
    views.setImageViewResource(R.id.widget_tuner_fav_bg, state.iconButtonBackgroundRes)
    views.setInt(
      R.id.widget_tuner_fav_bg,
      "setColorFilter",
      if (state.isFavorite) palette.primaryContainerArgb else palette.itemCardArgb,
    )
    views.setImageViewResource(
      R.id.widget_tuner_fav_icon,
      if (state.isFavorite) R.drawable.ic_widget_star_filled else R.drawable.ic_widget_star_border,
    )
    views.setInt(
      R.id.widget_tuner_fav_icon,
      "setColorFilter",
      if (state.isFavorite) palette.primaryArgb else palette.onSurfaceVariantArgb,
    )

    // Status Pill & Mic Toggle + Semicircular Gauge + 6 String Tiles
    bindHeroDynamicPitchViews(
      views = views,
      state = state,
      widthDp = widthDp,
      heightDp = heightDp,
      density = density,
    )

    // Click PendingIntents
    val openTunerIntent = buildOpenTunerPendingIntent(context, state.selectedPreset, openSearch = false)
    val openSearchIntent = buildOpenTunerPendingIntent(context, state.selectedPreset, openSearch = true)
    val prevIntent = buildBroadcastPendingIntent(context, ACTION_WIDGET_PREV_TUNING, REQUEST_CODE_PREV_TUNING)
    val nextIntent = buildBroadcastPendingIntent(context, ACTION_WIDGET_NEXT_TUNING, REQUEST_CODE_NEXT_TUNING)
    val favIntent = buildBroadcastPendingIntent(context, ACTION_WIDGET_TOGGLE_FAVORITE, REQUEST_CODE_TOGGLE_FAVORITE)
    val micIntent = buildBroadcastPendingIntent(context, ACTION_WIDGET_TOGGLE_MIC, REQUEST_CODE_TOGGLE_MIC)

    views.setOnClickPendingIntent(R.id.widget_tuner_prev_button, prevIntent)
    views.setOnClickPendingIntent(R.id.widget_tuner_preset_pill, openSearchIntent)
    views.setOnClickPendingIntent(R.id.widget_tuner_next_button, nextIntent)
    views.setOnClickPendingIntent(R.id.widget_tuner_fav_button, favIntent)
    views.setOnClickPendingIntent(R.id.widget_tuner_status_badge, micIntent)
    views.setOnClickPendingIntent(R.id.widget_tuner_mic_button, micIntent)
    views.setOnClickPendingIntent(R.id.widget_tuner_gauge_tap_area, openTunerIntent)

    for (idx in 0 until 6) {
      val playStringIntent = buildBroadcastPendingIntent(
        context = context,
        action = ACTION_WIDGET_PLAY_STRING,
        requestCode = REQUEST_CODE_PLAY_STRING_BASE + idx,
        stringIndex = idx,
      )
      views.setOnClickPendingIntent(STRING_CONTAINER_IDS[idx], playStringIntent)
    }

    return views
  }

  /**
   * Populates the dynamic pitch-dependent views in `widget_guitar_tuner.xml` (status badge, mic
   * button, semicircular gauge bitmap, and 6 string tiles). Shared between full updates and
   * ~8 fps `partiallyUpdateAppWidget` deltas during live microphone tuning.
   */
  private fun bindHeroDynamicPitchViews(
    views: RemoteViews,
    state: GuitarTunerWidgetState,
    widthDp: Float,
    heightDp: Float,
    density: Float,
  ) {
    val palette = state.palette

    // Status Badge Pill (hidden on very cramped widths < 195dp so Mic button always fits)
    views.setViewVisibility(
      R.id.widget_tuner_status_badge,
      if (widthDp >= 195f) View.VISIBLE else View.GONE,
    )
    val (statusFillArgb, statusTextArgb, statusHasBorder) = when {
      state.isInTune -> Triple(palette.primaryArgb, palette.onPrimaryArgb, false)
      state.isSignalActive && abs(state.centsOffset) <= 15f ->
        Triple(palette.tertiaryContainerArgb, palette.onTertiaryContainerArgb, false)
      state.isSignalActive ->
        Triple(state.errorContainerArgb, state.onErrorContainerArgb, false)
      state.isListening ->
        Triple(palette.secondaryContainerArgb, palette.onSecondaryContainerArgb, false)
      else -> Triple(palette.itemCardArgb, palette.onSurfaceVariantArgb, true)
    }
    renderPillOrTileBitmap(
      fillArgb = statusFillArgb,
      borderArgb = if (statusHasBorder) palette.borderArgb else 0x00000000,
      widthPx = (88f * density).roundToInt(),
      heightPx = (24f * density).roundToInt(),
      cornerRadiusPx = 12f * density,
      borderWidthPx = if (statusHasBorder) max(1f, 1f * density) else 0f,
      hexagonShape = state.hexagonIconButtons,
    )?.let { statusBmp ->
      views.setImageViewBitmap(R.id.widget_tuner_status_badge_bg, statusBmp)
    }
    views.setTextViewText(R.id.widget_tuner_status_badge_text, state.statusBadgeText)
    views.setTextColor(R.id.widget_tuner_status_badge_text, statusTextArgb)

    // Mic Listen Toggle Button
    val micBgColor = when {
      state.isInTune -> palette.primaryArgb
      state.isListening -> state.errorContainerArgb
      else -> palette.primaryArgb
    }
    val micIconColor = when {
      state.isInTune -> palette.onPrimaryArgb
      state.isListening -> state.onErrorContainerArgb
      else -> palette.onPrimaryArgb
    }
    views.setImageViewResource(R.id.widget_tuner_mic_bg, state.iconButtonBackgroundRes)
    views.setInt(R.id.widget_tuner_mic_bg, "setColorFilter", micBgColor)
    views.setImageViewResource(
      R.id.widget_tuner_mic_icon,
      if (state.isListening) R.drawable.ic_widget_stop else R.drawable.ic_widget_mic,
    )
    views.setInt(R.id.widget_tuner_mic_icon, "setColorFilter", micIconColor)

    // Centerpiece Semicircular Cents Gauge Bitmap
    val gaugeWidthPx = ((widthDp - 20f).coerceIn(150f, 460f) * density)
      .roundToInt()
      .coerceIn(160, 760)
    val gaugeHeightPx = ((heightDp - 86f).coerceIn(58f, 260f) * density)
      .roundToInt()
      .coerceIn(76, 460)
    renderSemicircularGaugeBitmap(
      state = state,
      widthPx = gaugeWidthPx,
      heightPx = gaugeHeightPx,
    )?.let { gaugeBmp ->
      views.setImageViewBitmap(R.id.widget_tuner_gauge_image, gaugeBmp)
    }

    // Bottom 6 String Reference Tiles
    val showHzLabel = widthDp >= 230f && heightDp >= 155f
    val tileW = ((widthDp - 36f) / 6f * density).roundToInt().coerceIn(28, 160)
    val tileH = (44f * density).roundToInt().coerceIn(32, 140)
    val cornerPx = STRING_TILE_CORNER_RADIUS_DP * density

    val unselectedBmp = renderPillOrTileBitmap(
      fillArgb = palette.itemCardArgb,
      borderArgb = palette.borderArgb,
      widthPx = tileW,
      heightPx = tileH,
      cornerRadiusPx = cornerPx,
      borderWidthPx = max(1f, 1f * density),
      hexagonShape = false,
    )
    val highlightSelected = state.isSignalActive || inMemoryHasInteractedWithString
    val selectedBmp = if (highlightSelected) {
      renderPillOrTileBitmap(
        fillArgb = if (state.isInTune) palette.primaryArgb else palette.primaryContainerArgb,
        borderArgb = palette.primaryArgb,
        widthPx = tileW,
        heightPx = tileH,
        cornerRadiusPx = cornerPx,
        borderWidthPx = max(2f, 1.8f * density),
        hexagonShape = false,
      )
    } else {
      null
    }

    state.selectedPreset.strings.forEachIndexed { idx, spec ->
      val isSelected = highlightSelected && idx == state.selectedStringIndex
      val bmp = if (isSelected) selectedBmp else unselectedBmp
      if (bmp != null) {
        views.setImageViewBitmap(STRING_BG_IDS[idx], bmp)
      }
      val secondaryColor = when {
        isSelected && state.isInTune -> withAlpha(palette.onPrimaryArgb, 0.85f)
        isSelected -> withAlpha(palette.onPrimaryContainerArgb, 0.82f)
        else -> palette.onSurfaceVariantArgb
      }
      val noteColor = when {
        isSelected && state.isInTune -> palette.onPrimaryArgb
        isSelected -> palette.onPrimaryContainerArgb
        else -> palette.onSurfaceArgb
      }
      views.setTextViewText(STRING_NUM_IDS[idx], formatOrdinalStringNumber(spec.stringNumber))
      views.setTextColor(STRING_NUM_IDS[idx], secondaryColor)
      views.setTextViewText(STRING_NOTE_IDS[idx], spec.noteName)
      views.setTextColor(STRING_NOTE_IDS[idx], noteColor)
      views.setViewVisibility(STRING_HZ_IDS[idx], if (showHzLabel) View.VISIBLE else View.GONE)
      if (showHzLabel) {
        views.setTextViewText(STRING_HZ_IDS[idx], "${spec.frequencyHz.roundToInt()}Hz")
        views.setTextColor(STRING_HZ_IDS[idx], secondaryColor)
      }
    }
  }

  /**
   * Pushes lightweight partial `RemoteViews` updates (`partiallyUpdateAppWidget`) to all pinned
   * Guitar Tuner widgets during live ~8 fps microphone pitch tracking, avoiding full-card
   * background texture bitmap regeneration on every audio frame.
   */
  fun pushLivePitchPartialUpdates(
    context: Context,
    state: GuitarTunerWidgetState = resolveWidgetState(context),
  ) {
    val appCtx = context.applicationContext ?: context
    try {
      val manager = AppWidgetManager.getInstance(appCtx) ?: return
      val component = ComponentName(appCtx, GuitarTunerWidgetProvider::class.java)
      val widgetIds = manager.getAppWidgetIds(component) ?: return
      if (widgetIds.isEmpty()) return

      val density = try {
        appCtx.resources.displayMetrics.density.coerceIn(1f, 4f)
      } catch (_: Throwable) {
        2f
      }

      for (appWidgetId in widgetIds) {
        val options = try {
          manager.getAppWidgetOptions(appWidgetId)
        } catch (_: Throwable) {
          null
        }
        val (widthDp, heightDp) = MusicPlayerWidgets.resolveWidgetSizeDp(
          context = appCtx,
          options = options,
          defaultWidthDp = 260f,
          defaultHeightDp = 155f,
        )
        when (resolveWidgetViewStyleForSize(widthDp, heightDp)) {
          GuitarTunerWidgetViewStyle.COMPACT_BAR -> {
            val delta = RemoteViews(appCtx.packageName, R.layout.widget_guitar_tuner_compact)
            delta.setTextViewText(R.id.widget_tuner_compact_subtitle, state.compactSubtitleText)
            val subtitleColor = when {
              state.isInTune -> state.palette.primaryArgb
              state.isSignalActive && abs(state.centsOffset) <= 15f -> state.palette.tertiaryArgb
              state.isSignalActive -> state.errorArgb
              else -> state.palette.onSurfaceVariantArgb
            }
            delta.setTextColor(R.id.widget_tuner_compact_subtitle, subtitleColor)
            bindCompactStringPills(delta, state, density)
            manager.partiallyUpdateAppWidget(appWidgetId, delta)
          }
          GuitarTunerWidgetViewStyle.HERO_GAUGE -> {
            val delta = RemoteViews(appCtx.packageName, R.layout.widget_guitar_tuner)
            bindHeroDynamicPitchViews(
              views = delta,
              state = state,
              widthDp = widthDp,
              heightDp = heightDp,
              density = density,
            )
            manager.partiallyUpdateAppWidget(appWidgetId, delta)
          }
        }
      }
    } catch (_: Throwable) {}
  }

  private fun hasRecordAudioPermission(context: Context): Boolean {
    return try {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO,
      ) == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
      false
    }
  }

  /**
   * Toggles the widget's live microphone session:
   * - If currently listening -> stops [GuitarTunerWidgetService] and resets widget state.
   * - If `RECORD_AUDIO` is granted -> starts [GuitarTunerWidgetService] (`microphone` foreground
   *   service) right from the widget click.
   * - If `RECORD_AUDIO` is not granted (or OS blocks FGS start) -> opens [GuitarTunerScreen] with
   *   `requestMic = true` so the user can grant microphone permission.
   */
  fun toggleMicFromWidget(context: Context) {
    if (inMemoryIsListening) {
      stopListeningSession(context, refreshWidgets = true)
      return
    }
    val currentPreset = loadSelectedPreset(context)
    if (!hasRecordAudioPermission(context)) {
      try {
        context.startActivity(
          createGuitarTunerWidgetIntent(
            context = context,
            presetName = currentPreset.name,
            requestMic = true,
          )
        )
      } catch (_: Throwable) {}
      return
    }

    val started = GuitarTunerWidgetService.startService(context)
    if (!started) {
      inMemoryIsListening = false
      inMemoryIsSignalActive = false
      try {
        context.startActivity(
          createGuitarTunerWidgetIntent(
            context = context,
            presetName = currentPreset.name,
            requestMic = true,
          )
        )
      } catch (_: Throwable) {}
    } else {
      applyLivePitchReading(isListening = true, isSignalActive = false, presetOverride = currentPreset)
      updateAllWidgets(context)
    }
  }

  /**
   * Handles a widget broadcast action for [GuitarTunerWidgetProvider].
   */
  fun handleWidgetAction(
    context: Context?,
    intent: Intent?,
  ): Boolean {
    val action = intent?.action ?: return false
    return when (action) {
      ACTION_WIDGET_REFRESH -> {
        if (context != null) updateAllWidgets(context)
        true
      }
      ACTION_WIDGET_PREV_TUNING -> {
        cyclePresetFromWidget(context = context, direction = -1)
        true
      }
      ACTION_WIDGET_NEXT_TUNING -> {
        cyclePresetFromWidget(context = context, direction = 1)
        true
      }
      ACTION_WIDGET_TOGGLE_FAVORITE -> {
        toggleFavoriteFromWidget(context = context)
        true
      }
      ACTION_WIDGET_PLAY_STRING -> {
        val idx = intent.getIntExtra(EXTRA_STRING_INDEX, 0)
        selectAndPlayStringFromWidget(
          context = context,
          stringIndex = idx,
          playAudio = context != null,
        )
        true
      }
      ACTION_WIDGET_TOGGLE_MIC -> {
        if (context != null) {
          toggleMicFromWidget(context)
        } else {
          val nextListening = !inMemoryIsListening
          applyLivePitchReading(isListening = nextListening, isSignalActive = false)
        }
        true
      }
      ACTION_WIDGET_STOP_MIC -> {
        stopListeningSession(context = context, refreshWidgets = true)
        true
      }
      else -> false
    }
  }

  /**
   * Refreshes all pinned instances of [GuitarTunerWidgetProvider].
   */
  fun updateAllWidgets(context: Context?) {
    val appCtx = context?.applicationContext ?: context ?: return
    try {
      val manager = AppWidgetManager.getInstance(appCtx) ?: return
      val component = ComponentName(appCtx, GuitarTunerWidgetProvider::class.java)
      val widgetIds = try {
        manager.getAppWidgetIds(component) ?: IntArray(0)
      } catch (_: Throwable) {
        IntArray(0)
      }
      if (widgetIds.isEmpty()) return
      updateGuitarTunerWidgets(appCtx, manager, widgetIds)
    } catch (_: Throwable) {}
  }

  fun updateGuitarTunerWidgets(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    state: GuitarTunerWidgetState = resolveWidgetState(context),
  ) {
    for (appWidgetId in appWidgetIds) {
      try {
        val options = try {
          appWidgetManager.getAppWidgetOptions(appWidgetId)
        } catch (_: Throwable) {
          null
        }
        val views = buildWidgetRemoteViews(
          context = context,
          appWidgetId = appWidgetId,
          state = state,
          options = options,
        )
        appWidgetManager.updateAppWidget(appWidgetId, views)
      } catch (_: Throwable) {}
    }
  }
}

/**
 * Size-responsive Guitar Tuner Home Screen AppWidget ([GuitarTunerWidgetViewStyle.COMPACT_BAR] &
 * [GuitarTunerWidgetViewStyle.HERO_GAUGE]).
 */
class GuitarTunerWidgetProvider : AppWidgetProvider() {
  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    GuitarTunerWidgets.updateGuitarTunerWidgets(context, appWidgetManager, appWidgetIds)
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    GuitarTunerWidgets.updateGuitarTunerWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
  }

  override fun onDisabled(context: Context) {
    super.onDisabled(context)
    GuitarTunerWidgets.stopListeningSession(context, refreshWidgets = false)
    SoundSynthesizer.releaseAll()
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    val action = intent.action ?: return
    if (action.startsWith("com.example.toolbox.tuner.ACTION_")) {
      GuitarTunerWidgets.handleWidgetAction(context, intent)
    }
  }
}

/**
 * Short-lived `microphone` foreground service that powers real-time guitar string pitch detection
 * directly on the Home Screen AppWidget ([GuitarTunerWidgetProvider]), automatically stopping after
 * [GuitarTunerWidgets.SILENCE_AUTO_STOP_MS] (`45s`) of silence, when the screen turns off, or when
 * the user stops it or opens the full [GuitarTunerScreen].
 */
class GuitarTunerWidgetService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var captureJob: Job? = null
  private var screenOffReceiverRegistered = false

  private val screenOffReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      if (intent?.action == Intent.ACTION_SCREEN_OFF) {
        stopCaptureAndService()
      }
    }
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    try {
      val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        registerReceiver(screenOffReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
      } else {
        registerReceiver(screenOffReceiver, filter)
      }
      screenOffReceiverRegistered = true
    } catch (_: Throwable) {}
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP_SERVICE) {
      stopCaptureAndService()
      return START_NOT_STICKY
    }

    val notification = buildNotification()
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        startForeground(
          NOTIFICATION_ID,
          notification,
          ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
        )
      } else {
        startForeground(NOTIFICATION_ID, notification)
      }
      NavigationPreferencesBridge.activeRepository?.recordPermissionUsage(
        AppPermission.RECORD_AUDIO,
        Tool.GUITAR_TUNER,
      )
      NavigationPreferencesBridge.activeRepository?.recordPermissionUsage(
        AppPermission.POST_NOTIFICATIONS,
        Tool.GUITAR_TUNER,
      )
    } catch (_: Throwable) {
      stopCaptureAndService()
      return START_NOT_STICKY
    }

    startMicrophonePitchLoop()
    return START_NOT_STICKY
  }

  @SuppressLint("MissingPermission")
  private fun startMicrophonePitchLoop() {
    captureJob?.cancel()
    captureJob = serviceScope.launch {
      val sampleRate = 22050
      val windowSize = 2048
      val minBufSize = try {
        AudioRecord.getMinBufferSize(
          sampleRate,
          AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        )
      } catch (_: Throwable) {
        -1
      }
      if (minBufSize <= 0) {
        stopCaptureAndService()
        return@launch
      }

      val bufferSizeInBytes = maxOf(minBufSize, windowSize * 2)
      var audioRecord: AudioRecord? = null
      try {
        audioRecord = AudioRecord(
          MediaRecorder.AudioSource.MIC,
          sampleRate,
          AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
          bufferSizeInBytes,
        )
        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
          stopCaptureAndService()
          return@launch
        }
        audioRecord.startRecording()

        val sessionStartMs = SystemClock.elapsedRealtime()
        var lastPitchDetectedMs = sessionStartMs
        var lastWidgetPushMs = 0L
        var lastPushedStringIndex = -1
        var lastPushedSignalActive = false
        var lastPushedCents = 0f
        var lastPushedInTune = false
        var smoothedFreq = 0.0
        var silentFrames = 0
        val buffer = ShortArray(windowSize)

        while (isActive) {
          val nowMs = SystemClock.elapsedRealtime()
          if (nowMs - lastPitchDetectedMs >= GuitarTunerWidgets.SILENCE_AUTO_STOP_MS ||
            nowMs - sessionStartMs >= GuitarTunerWidgets.MAX_SESSION_DURATION_MS
          ) {
            break
          }

          val read = audioRecord.read(buffer, 0, buffer.size)
          if (read <= 0) {
            delay(25)
            continue
          }

          if (nowMs < GuitarTunerWidgets.suppressMicUntilElapsedMs) {
            continue
          }

          val rawFreq = GuitarPitchDetector.detectFundamentalFrequency(
            samples = buffer,
            sampleCount = read,
            sampleRate = sampleRate,
          )
          val activePreset = GuitarTunerWidgets.loadSelectedPreset(this@GuitarTunerWidgetService)

          if (rawFreq != null) {
            silentFrames = 0
            lastPitchDetectedMs = nowMs
            smoothedFreq = if (smoothedFreq <= 0.0 || abs(rawFreq - smoothedFreq) / smoothedFreq > 0.08) {
              rawFreq
            } else {
              smoothedFreq * 0.65 + rawFreq * 0.35
            }
            val match = GuitarPitchDetector.matchClosestString(
              frequencyHz = smoothedFreq,
              strings = activePreset.strings,
            )
            val nowInTune = abs(match.centsOffset) <= GUITAR_TUNER_IN_TUNE_CENTS

            GuitarTunerWidgets.applyLivePitchReading(
              isListening = true,
              isSignalActive = true,
              stringIndex = match.stringIndex,
              centsOffset = match.centsOffset,
              detectedFrequencyHz = match.detectedFrequencyHz,
              presetOverride = activePreset,
            )

            val meaningfulChange = !lastPushedSignalActive ||
              match.stringIndex != lastPushedStringIndex ||
              nowInTune != lastPushedInTune ||
              abs(match.centsOffset - lastPushedCents) >= 0.8f

            if (meaningfulChange && nowMs - lastWidgetPushMs >= GuitarTunerWidgets.MIN_WIDGET_UPDATE_INTERVAL_MS) {
              val inTuneChanged = nowInTune != lastPushedInTune
              lastWidgetPushMs = nowMs
              lastPushedSignalActive = true
              lastPushedStringIndex = match.stringIndex
              lastPushedCents = match.centsOffset
              lastPushedInTune = nowInTune
              val currentState = GuitarTunerWidgets.resolveWidgetState(
                context = this@GuitarTunerWidgetService,
                presetOverride = activePreset,
              )
              if (inTuneChanged) {
                GuitarTunerWidgets.updateAllWidgets(this@GuitarTunerWidgetService)
              } else {
                GuitarTunerWidgets.pushLivePitchPartialUpdates(
                  context = this@GuitarTunerWidgetService,
                  state = currentState,
                )
              }
            }
          } else {
            silentFrames++
            if (silentFrames > 14 && lastPushedSignalActive) {
              smoothedFreq = 0.0
              lastPushedSignalActive = false
              lastPushedInTune = false
              lastWidgetPushMs = nowMs
              GuitarTunerWidgets.applyLivePitchReading(
                isListening = true,
                isSignalActive = false,
                presetOverride = activePreset,
              )
              GuitarTunerWidgets.updateAllWidgets(this@GuitarTunerWidgetService)
            }
          }
        }
      } catch (_: Throwable) {
        // Ignore audio hardware errors on devices without mic / emulators
      } finally {
        try {
          audioRecord?.stop()
        } catch (_: Throwable) {}
        try {
          audioRecord?.release()
        } catch (_: Throwable) {}
        stopCaptureAndService()
      }
    }
  }

  private fun stopCaptureAndService() {
    captureJob?.cancel()
    captureJob = null
    GuitarTunerWidgets.applyLivePitchReading(isListening = false, isSignalActive = false)
    GuitarTunerWidgets.updateAllWidgets(this)
    try {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } catch (_: Throwable) {}
    stopSelf()
  }

  override fun onDestroy() {
    captureJob?.cancel()
    serviceScope.cancel()
    if (screenOffReceiverRegistered) {
      try {
        unregisterReceiver(screenOffReceiver)
      } catch (_: Throwable) {}
      screenOffReceiverRegistered = false
    }
    GuitarTunerWidgets.applyLivePitchReading(isListening = false, isSignalActive = false)
    GuitarTunerWidgets.updateAllWidgets(this)
    super.onDestroy()
  }

  private fun buildNotification(): Notification {
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm != null) {
      val channel = NotificationChannel(
        CHANNEL_ID,
        "Guitar Tuner Widget",
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        description = "Active microphone pitch detection for the Guitar Tuner Home Screen widget"
      }
      nm.createNotificationChannel(channel)
    }

    val preset = GuitarTunerWidgets.loadSelectedPreset(this)
    val openIntent = createGuitarTunerWidgetIntent(this, presetName = preset.name)
    val openPendingIntent = PendingIntent.getActivity(
      this,
      REQUEST_CODE_NOTIF_OPEN,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val stopIntent = Intent(this, GuitarTunerWidgetService::class.java).apply {
      action = ACTION_STOP_SERVICE
    }
    val stopPendingIntent = PendingIntent.getService(
      this,
      REQUEST_CODE_NOTIF_STOP,
      stopIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_widget_tuning_fork)
      .setContentTitle("Guitar Tuner Listening (${preset.label})")
      .setContentText("Auto-stops after 45s of silence • Tap Stop when finished")
      .setOngoing(true)
      .setSilent(true)
      .setContentIntent(openPendingIntent)
      .addAction(
        R.drawable.ic_widget_stop,
        "Stop",
        stopPendingIntent,
      )
      .build()
  }

  companion object {
    const val CHANNEL_ID = "toolbox_guitar_tuner_widget_channel"
    const val NOTIFICATION_ID = 7490
    const val ACTION_STOP_SERVICE = "com.example.toolbox.tuner.ACTION_STOP_SERVICE"
    private const val REQUEST_CODE_NOTIF_OPEN = 7491
    private const val REQUEST_CODE_NOTIF_STOP = 7492

    fun startService(context: Context): Boolean {
      val appCtx = context.applicationContext ?: context
      return try {
        val intent = Intent(appCtx, GuitarTunerWidgetService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          appCtx.startForegroundService(intent)
        } else {
          appCtx.startService(intent)
        }
        true
      } catch (_: Throwable) {
        false
      }
    }

    fun stopService(context: Context) {
      val appCtx = context.applicationContext ?: context
      try {
        appCtx.stopService(Intent(appCtx, GuitarTunerWidgetService::class.java))
      } catch (_: Throwable) {}
    }
  }
}
