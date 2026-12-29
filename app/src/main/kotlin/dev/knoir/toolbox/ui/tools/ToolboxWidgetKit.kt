package dev.knoir.toolbox.ui.tools

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import dev.knoir.toolbox.R
import dev.knoir.toolbox.ui.main.BackgroundTexture
import dev.knoir.toolbox.ui.main.DEFAULT_ACCENT_COLOR_AUTO
import dev.knoir.toolbox.ui.main.DEFAULT_HEXAGON_ICON_BUTTONS
import dev.knoir.toolbox.ui.main.DEFAULT_MUSIC_PLAYER_COLOR_OPTION
import dev.knoir.toolbox.ui.main.DEFAULT_MUSIC_PLAYER_THEME_ENABLED
import dev.knoir.toolbox.ui.main.DEFAULT_THEME_COLOR_SYSTEM
import dev.knoir.toolbox.ui.main.InMemoryNavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.NAVIGATION_PREFERENCES_NAME
import dev.knoir.toolbox.ui.main.NavigationPreferencesBridge
import dev.knoir.toolbox.ui.main.PREF_KEY_ACCENT_COLOR
import dev.knoir.toolbox.ui.main.PREF_KEY_BACKGROUND_TEXTURE
import dev.knoir.toolbox.ui.main.PREF_KEY_HEXAGON_ICON_BUTTONS
import dev.knoir.toolbox.ui.main.PREF_KEY_MUSIC_PLAYER_COLOR_OPTION
import dev.knoir.toolbox.ui.main.PREF_KEY_MUSIC_PLAYER_THEME_ENABLED
import dev.knoir.toolbox.ui.main.PREF_KEY_THEME_COLOR
import dev.knoir.toolbox.ui.main.PREF_KEY_THEME_MODE
import dev.knoir.toolbox.ui.main.ThemeMode
import dev.knoir.toolbox.ui.theme.drawWidgetBackgroundTextureOverlay
import dev.knoir.toolbox.ui.theme.isMusicPlayerAccentColorSetting
import dev.knoir.toolbox.ui.theme.isMusicPlayerThemeColorSetting
import dev.knoir.toolbox.ui.theme.isStarsSignThemeColorSetting
import dev.knoir.toolbox.ui.theme.resolveToolboxColorScheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Resolved ARGB color tokens and style flags used to style all Toolbox Home Screen AppWidgets
 * according to the user's active Material 3 theme, dark/light mode, procedural background texture,
 * and Hexagonify preference in Settings.
 */
@Immutable
data class ToolboxWidgetPalette(
  val surfaceArgb: Int,
  val itemCardArgb: Int,
  val borderArgb: Int,
  val primaryArgb: Int,
  val onPrimaryArgb: Int,
  val primaryContainerArgb: Int,
  val onPrimaryContainerArgb: Int,
  val secondaryContainerArgb: Int,
  val onSecondaryContainerArgb: Int,
  val tertiaryContainerArgb: Int,
  val onTertiaryContainerArgb: Int,
  val onSurfaceArgb: Int,
  val onSurfaceVariantArgb: Int,
  val outlineArgb: Int,
  val disabledIconArgb: Int = ToolboxWidgetKit.colorToArgb(
    lerp(Color(surfaceArgb), Color(onSurfaceArgb), 0.38f),
  ),
  val hexagonIconButtons: Boolean = false,
  val iconButtonBackgroundRes: Int = R.drawable.bg_music_widget_circle,
  val taskCheckUncheckedIconRes: Int = R.drawable.ic_todo_widget_circle_unchecked,
  val taskCheckCheckedIconRes: Int = R.drawable.ic_todo_widget_circle_checked,
  val backgroundTexture: BackgroundTexture = BackgroundTexture.NONE,
  val secondaryArgb: Int = primaryArgb,
  val tertiaryArgb: Int = primaryArgb,
  val isDarkTheme: Boolean = true,
)

/**
 * Shared rendering, theming, sizing, and geometry kit for all Toolbox Home Screen AppWidgets
 * (`DESIGN_LANGUAGE.md` Section 5.8).
 */
object ToolboxWidgetKit {

  /**
   * Converts a Compose [Color] into a 32-bit `0xAARRGGBB` integer.
   */
  fun colorToArgb(color: Color, alphaOverride: Float? = null): Int {
    val a = ((alphaOverride ?: color.alpha) * 255f).roundToInt().coerceIn(0, 255)
    val r = (color.red * 255f).roundToInt().coerceIn(0, 255)
    val g = (color.green * 255f).roundToInt().coerceIn(0, 255)
    val b = (color.blue * 255f).roundToInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
  }

  /**
   * Linearly blends [overlayArgb] over [baseArgb] by [fraction] (`0f..1f`), returning an opaque ARGB int.
   */
  fun blendArgb(baseArgb: Int, overlayArgb: Int, fraction: Float): Int {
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

  /**
   * Replaces the alpha channel of [argb] with [alphaFraction] (`0f..1f`).
   */
  fun withAlpha(argb: Int, alphaFraction: Float): Int {
    val a = (alphaFraction.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
    return (argb and 0x00FFFFFF) or (a shl 24)
  }

  /**
   * Refreshes all pinned Home Screen AppWidgets across every Toolbox tool whenever theme colors,
   * accent colors, dynamic media colors, Star Sign colors, background textures, or Hexagonify change.
   */
  fun refreshAllToolboxWidgets(context: Context?) {
    NavigationPreferencesBridge.refreshAllWidgets(context)
  }

  /**
   * Resolves whether "Hexagonify" is enabled for Home Screen AppWidgets from persisted navigation
   * preferences or [NavigationPreferencesBridge.hexagonIconButtons].
   */
  fun resolveHexagonIconButtonsEnabled(context: Context? = null): Boolean {
    val activeRepo = NavigationPreferencesBridge.activeRepository
    val useInMemoryRepo = activeRepo is InMemoryNavigationPreferencesRepository
    if (!useInMemoryRepo && context != null) {
      try {
        val prefs = context.getSharedPreferences(NAVIGATION_PREFERENCES_NAME, Context.MODE_PRIVATE)
        if (prefs != null && prefs.contains(PREF_KEY_HEXAGON_ICON_BUTTONS)) {
          return prefs.getBoolean(PREF_KEY_HEXAGON_ICON_BUTTONS, DEFAULT_HEXAGON_ICON_BUTTONS)
        }
      } catch (e: Throwable) { ToolboxLogger.w("ToolboxWidgetKit", "Suppressed Throwable", e) }
    }
    return NavigationPreferencesBridge.hexagonIconButtons
  }

  /**
   * Resolves the active [BackgroundTexture] for Home Screen AppWidgets from persisted navigation
   * preferences or [NavigationPreferencesBridge.backgroundTexture].
   */
  fun resolveBackgroundTexture(context: Context? = null): BackgroundTexture {
    val activeRepo = NavigationPreferencesBridge.activeRepository
    val useInMemoryRepo = activeRepo is InMemoryNavigationPreferencesRepository
    if (!useInMemoryRepo && context != null) {
      try {
        val prefs = context.getSharedPreferences(NAVIGATION_PREFERENCES_NAME, Context.MODE_PRIVATE)
        if (prefs != null && prefs.contains(PREF_KEY_BACKGROUND_TEXTURE)) {
          return BackgroundTexture.fromPrefValue(prefs.getString(PREF_KEY_BACKGROUND_TEXTURE, null))
        }
      } catch (e: Throwable) { ToolboxLogger.w("ToolboxWidgetKit", "Suppressed Throwable", e) }
    }
    return NavigationPreferencesBridge.backgroundTexture
  }

  /**
   * Returns the background drawable resource (`R.drawable.bg_music_widget_hexagon` when
   * [hexagonIconButtons] is `true`, or `R.drawable.bg_music_widget_circle` when `false`).
   */
  fun resolveIconButtonBackgroundRes(
    hexagonIconButtons: Boolean = NavigationPreferencesBridge.hexagonIconButtons,
  ): Int = if (hexagonIconButtons) {
    R.drawable.bg_music_widget_hexagon
  } else {
    R.drawable.bg_music_widget_circle
  }

  /**
   * Resolves the current widget `(widthDp, heightDp)` from [options] across portrait and landscape
   * orientations so rendered background bitmaps match the view's aspect ratio.
   */
  fun resolveWidgetSizeDp(
    context: Context,
    options: Bundle?,
    defaultWidthDp: Float,
    defaultHeightDp: Float,
  ): Pair<Float, Float> {
    if (options == null) return defaultWidthDp to defaultHeightDp
    val isLandscape = try {
      context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    } catch (_: Throwable) {
      false
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val sizes = try {
        @Suppress("DEPRECATION")
        options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
      } catch (_: Throwable) {
        null
      }
      if (!sizes.isNullOrEmpty()) {
        val chosen = if (isLandscape) {
          sizes.maxByOrNull { it.width }
        } else {
          sizes.minByOrNull { it.width }
        }
        if (chosen != null && chosen.width > 0f && chosen.height > 0f) {
          return chosen.width to chosen.height
        }
      }
    }
    val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
    val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
    val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
    val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
    val widthDp = if (isLandscape) {
      (if (maxW > 0) maxW else minW).takeIf { it > 0 }?.toFloat() ?: defaultWidthDp
    } else {
      (if (minW > 0) minW else maxW).takeIf { it > 0 }?.toFloat() ?: defaultWidthDp
    }
    val heightDp = if (isLandscape) {
      (if (minH > 0) minH else maxH).takeIf { it > 0 }?.toFloat() ?: defaultHeightDp
    } else {
      (if (maxH > 0) maxH else minH).takeIf { it > 0 }?.toFloat() ?: defaultHeightDp
    }
    return widthDp to heightDp
  }

  /**
   * Resolves the current Material 3 [ToolboxWidgetPalette] matching the user's active theme settings
   * (using [resolveToolboxColorScheme] so widget colors and in-app theme colors stay synchronized).
   */
  fun resolveWidgetPalette(context: Context? = null): ToolboxWidgetPalette {
    val isSystemDark = try {
      val uiMode = context?.resources?.configuration?.uiMode ?: Configuration.UI_MODE_NIGHT_YES
      (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    } catch (_: Throwable) {
      true
    }

    val prefs = try {
      context?.getSharedPreferences(NAVIGATION_PREFERENCES_NAME, Context.MODE_PRIVATE)
    } catch (_: Throwable) {
      null
    }
    val activeRepo = NavigationPreferencesBridge.activeRepository
    val useInMemoryRepo = activeRepo is InMemoryNavigationPreferencesRepository

    val themeMode = if (!useInMemoryRepo && prefs != null && prefs.contains(PREF_KEY_THEME_MODE)) {
      val themeModeName = prefs.getString(PREF_KEY_THEME_MODE, ThemeMode.SYSTEM.name)
      ThemeMode.entries.find { it.name.equals(themeModeName, ignoreCase = true) } ?: ThemeMode.SYSTEM
    } else {
      NavigationPreferencesBridge.themeMode
    }
    val darkTheme = when (themeMode) {
      ThemeMode.SYSTEM -> isSystemDark
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }

    val themeColor = if (!useInMemoryRepo && prefs != null && prefs.contains(PREF_KEY_THEME_COLOR)) {
      prefs.getString(PREF_KEY_THEME_COLOR, DEFAULT_THEME_COLOR_SYSTEM) ?: DEFAULT_THEME_COLOR_SYSTEM
    } else {
      NavigationPreferencesBridge.themeColor
    }
    val accentColor = if (!useInMemoryRepo && prefs != null && prefs.contains(PREF_KEY_ACCENT_COLOR)) {
      prefs.getString(PREF_KEY_ACCENT_COLOR, DEFAULT_ACCENT_COLOR_AUTO) ?: DEFAULT_ACCENT_COLOR_AUTO
    } else {
      NavigationPreferencesBridge.accentColor
    }
    val musicThemeEnabled = if (
      !useInMemoryRepo &&
      prefs != null &&
      prefs.contains(PREF_KEY_MUSIC_PLAYER_THEME_ENABLED)
    ) {
      prefs.getBoolean(PREF_KEY_MUSIC_PLAYER_THEME_ENABLED, DEFAULT_MUSIC_PLAYER_THEME_ENABLED)
    } else {
      NavigationPreferencesBridge.musicPlayerThemeEnabled
    }
    val musicColorOption = if (
      !useInMemoryRepo &&
      prefs != null &&
      prefs.contains(PREF_KEY_MUSIC_PLAYER_COLOR_OPTION)
    ) {
      prefs.getString(PREF_KEY_MUSIC_PLAYER_COLOR_OPTION, DEFAULT_MUSIC_PLAYER_COLOR_OPTION)
        ?: DEFAULT_MUSIC_PLAYER_COLOR_OPTION
    } else {
      NavigationPreferencesBridge.musicPlayerColorOption
    }

    val usesMusicColors = musicThemeEnabled ||
      isMusicPlayerThemeColorSetting(themeColor) ||
      isMusicPlayerAccentColorSetting(accentColor)
    val session = MusicPlayerEngine.getActivePlaybackSession()?.takeIf { !it.isReleased }
    val internalActive = session?.let { it.isPlaying && it.currentTrack != null } == true
    val internalOwnsMedia = session?.isActiveSystemMediaPlayer == true
    if (context != null && usesMusicColors) {
      try {
        MusicPlayerEngine.ensureSystemMediaMonitoring(context)
      } catch (e: Throwable) { ToolboxLogger.w("ToolboxWidgetKit", "Suppressed Throwable", e) }
      if (
        !internalOwnsMedia &&
        MusicPlayerEngine.externalSystemMediaInfo == null &&
        MusicPlayerEngine.isMusicPlayingOverride != true
      ) {
        try {
          MusicPlayerEngine.syncExternalSystemMediaSessions(context)
        } catch (e: Throwable) { ToolboxLogger.w("ToolboxWidgetKit", "Suppressed Throwable", e) }
      }
    }
    val externalMedia = MusicPlayerEngine.externalSystemMediaInfo
      ?.takeUnless { MusicPlayerEngine.isIgnoredExternalSystemMediaInfo(it, context) }
    val isMusicPlaying = MusicPlayerEngine.isMusicPlayingOverride
      ?: (internalActive || (externalMedia?.isPlaying == true))
    val musicPalette = when {
      !internalActive && externalMedia?.isPlaying == true && MusicPlayerEngine.isMusicPlayingOverride != true ->
        externalMedia.palette
      internalOwnsMedia ->
        session.activePalette
      externalMedia != null && MusicPlayerEngine.isMusicPlayingOverride != true ->
        externalMedia.palette
      session != null && session.currentTrack != null ->
        session.activePalette
      else ->
        MusicPlayerEngine.activeTrackPalette
    }
    val activeStarsSign = if (isStarsSignThemeColorSetting(themeColor)) {
      StarsEngine.resolveCurrentSign(context = context)
    } else {
      StarsEngine.activeSignState
    }

    val colorScheme: ColorScheme = resolveToolboxColorScheme(
      context = context,
      darkTheme = darkTheme,
      themeColor = themeColor,
      accentColor = accentColor,
      musicPlayerThemeEnabled = musicThemeEnabled,
      musicPlayerColorOption = musicColorOption,
      isMusicPlaying = isMusicPlaying,
      musicPalette = musicPalette,
      activeStarsSign = activeStarsSign,
    )

    val surfaceColor = if (darkTheme) {
      lerp(colorScheme.surface, colorScheme.primary, 0.08f)
    } else {
      colorScheme.surface
    }
    val itemCardColor = if (darkTheme) {
      lerp(surfaceColor, Color.White, 0.07f)
    } else {
      lerp(colorScheme.surfaceVariant, Color.White, 0.45f)
    }
    val disabledIconColor = lerp(surfaceColor, colorScheme.onSurface, 0.38f)
    val hexagonIconButtons = resolveHexagonIconButtonsEnabled(context)
    val backgroundTexture = resolveBackgroundTexture(context)

    return ToolboxWidgetPalette(
      surfaceArgb = colorToArgb(surfaceColor),
      itemCardArgb = colorToArgb(itemCardColor),
      borderArgb = colorToArgb(colorScheme.outlineVariant, alphaOverride = 0.5f),
      primaryArgb = colorToArgb(colorScheme.primary),
      onPrimaryArgb = colorToArgb(colorScheme.onPrimary),
      primaryContainerArgb = colorToArgb(colorScheme.primaryContainer),
      onPrimaryContainerArgb = colorToArgb(colorScheme.onPrimaryContainer),
      secondaryContainerArgb = colorToArgb(colorScheme.secondaryContainer),
      onSecondaryContainerArgb = colorToArgb(colorScheme.onSecondaryContainer),
      tertiaryContainerArgb = colorToArgb(colorScheme.tertiaryContainer),
      onTertiaryContainerArgb = colorToArgb(colorScheme.onTertiaryContainer),
      onSurfaceArgb = colorToArgb(colorScheme.onSurface),
      onSurfaceVariantArgb = colorToArgb(colorScheme.onSurfaceVariant),
      outlineArgb = colorToArgb(colorScheme.outline),
      disabledIconArgb = colorToArgb(disabledIconColor),
      hexagonIconButtons = hexagonIconButtons,
      iconButtonBackgroundRes = resolveIconButtonBackgroundRes(hexagonIconButtons),
      taskCheckUncheckedIconRes = if (hexagonIconButtons) {
        R.drawable.ic_todo_widget_hexagon_unchecked
      } else {
        R.drawable.ic_todo_widget_circle_unchecked
      },
      taskCheckCheckedIconRes = if (hexagonIconButtons) {
        R.drawable.ic_todo_widget_hexagon_checked
      } else {
        R.drawable.ic_todo_widget_circle_checked
      },
      backgroundTexture = backgroundTexture,
      secondaryArgb = colorToArgb(colorScheme.secondary),
      tertiaryArgb = colorToArgb(colorScheme.tertiary),
      isDarkTheme = darkTheme,
    )
  }

  /**
   * Renders a tinted copy of an action icon [Bitmap] for Home Screen AppWidget [android.widget.RemoteViews].
   */
  fun renderTintedActionIconBitmap(
    sourceBitmap: Bitmap?,
    tintArgb: Int,
    targetSizePx: Int = 64,
  ): Bitmap? {
    val valid = sourceBitmap?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 } ?: return null
    val safeSize = targetSizePx.coerceIn(24, 192)
    return try {
      val out = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(out)
      val scale = min(safeSize / valid.width.toFloat(), safeSize / valid.height.toFloat())
      val dw = valid.width * scale
      val dh = valid.height * scale
      val left = (safeSize - dw) * 0.5f
      val top = (safeSize - dh) * 0.5f
      val dst = RectF(left, top, left + dw, top + dh)
      val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = PorterDuffColorFilter(tintArgb, PorterDuff.Mode.SRC_IN)
      }
      canvas.drawBitmap(valid, null, dst, paint)
      out
    } catch (_: Throwable) {
      valid
    }
  }

  /**
   * Builds a vertical-sided hexagon [Path] (strictly vertical left/right edges with top/bottom points).
   */
  fun buildVerticalHexagonPath(
    width: Float,
    height: Float,
    inset: Float = 0f,
    verticalEdgeFraction: Float = 0.52f,
  ): Path {
    val cx = width * 0.5f
    val cy = height * 0.5f
    val halfH = (height - inset * 2f) * 0.5f
    val halfVerticalEdge = halfH * verticalEdgeFraction
    return Path().apply {
      moveTo(cx, inset)
      lineTo(width - inset, cy - halfVerticalEdge)
      lineTo(width - inset, cy + halfVerticalEdge)
      lineTo(cx, height - inset)
      lineTo(inset, cy + halfVerticalEdge)
      lineTo(inset, cy - halfVerticalEdge)
      close()
    }
  }

  /**
   * Builds a horizontal-aligned hexagon [Path] (flat top/bottom edges with pointed left/right ends).
   */
  fun buildHorizontalHexagonPath(
    width: Float,
    height: Float,
    inset: Float = 0f,
    taperWidthFraction: Float = 0.20f,
    taperHeightFraction: Float = 0.36f,
  ): Path {
    val taper = min(width * taperWidthFraction, height * taperHeightFraction)
    return Path().apply {
      moveTo(inset + taper, inset)
      lineTo(width - inset - taper, inset)
      lineTo(width - inset, height * 0.5f)
      lineTo(width - inset - taper, height - inset)
      lineTo(inset + taper, height - inset)
      lineTo(inset, height * 0.5f)
      close()
    }
  }

  /**
   * Maximum chamfer fraction of `min(width, height)` matching [dev.knoir.toolbox.ui.theme.OctagonCardShape]
   * (`(2 - sqrt(2)) / 2 ≈ 0.29289322`, the exact regular-octagon ratio on squares).
   */
  const val OCTAGON_MAX_CHAMFER_RATIO = 0.29289322f

  /**
   * Computes the 45° corner chamfer length in pixels for an octagonified rectangular card or widget,
   * capped at [OCTAGON_MAX_CHAMFER_RATIO] of `min(width, height)`.
   */
  fun computeOctagonChamferPx(
    width: Float,
    height: Float,
    cornerRadiusPx: Float,
  ): Float = min(cornerRadiusPx.coerceAtLeast(0f), min(width, height) * OCTAGON_MAX_CHAMFER_RATIO)

  /**
   * Builds an 8-sided chamfered octagon [Path] inside `[left, top, right, bottom]` with 45° corner
   * chamfers of length [chamferPx].
   */
  fun buildOctagonRectPath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    chamferPx: Float,
  ): Path {
    val w = (right - left).coerceAtLeast(0f)
    val h = (bottom - top).coerceAtLeast(0f)
    val c = chamferPx.coerceIn(0f, min(w, h) * 0.5f)
    return Path().apply {
      moveTo(left + c, top)
      lineTo(right - c, top)
      lineTo(right, top + c)
      lineTo(right, bottom - c)
      lineTo(right - c, bottom)
      lineTo(left + c, bottom)
      lineTo(left, bottom - c)
      lineTo(left, top + c)
      close()
    }
  }

  /**
   * Swaps the root `@android:id/background` view's background drawable between a transparent
   * `16.dp` outline drawable (when [hexagonIconButtons] is `true`, so no rounded corners peek
   * behind the octagonified bitmap while still opting out of Android 12+ `28.dp` launcher corner
   * enforcement) and [roundedFallbackBackgroundRes] (when `false`).
   */
  fun applyWidgetRootBackground(
    views: RemoteViews,
    hexagonIconButtons: Boolean,
    roundedFallbackBackgroundRes: Int = R.drawable.bg_todo_widget_card,
  ) {
    views.setInt(
      android.R.id.background,
      "setBackgroundResource",
      if (hexagonIconButtons) {
        R.drawable.bg_widget_card_outline_transparent
      } else {
        roundedFallbackBackgroundRes
      },
    )
  }

  /**
   * Applies either rounded-rect (`14.dp`) or 9-patch chamfered octagon fill & border drawables
   * tinted with [fillArgb] and [borderArgb] to an inner widget item card's fill/border `ImageView`s.
   */
  fun applyWidgetInnerCardBackground(
    views: RemoteViews,
    fillViewId: Int,
    borderViewId: Int,
    hexagonIconButtons: Boolean,
    fillArgb: Int,
    borderArgb: Int,
  ) {
    views.setImageViewResource(
      fillViewId,
      if (hexagonIconButtons) {
        R.drawable.bg_notes_widget_item_octagon_fill
      } else {
        R.drawable.bg_notes_widget_item_fill
      },
    )
    views.setInt(fillViewId, "setColorFilter", fillArgb)
    views.setImageViewResource(
      borderViewId,
      if (hexagonIconButtons) {
        R.drawable.bg_notes_widget_item_octagon_border
      } else {
        R.drawable.bg_notes_widget_item_border
      },
    )
    views.setInt(borderViewId, "setColorFilter", borderArgb)
  }

  /**
   * Draws a crisp inset `1.dp` border stroke around an 8-sided chamfered octagon widget card so
   * the diagonal edges remain parallel to the outer octagon and strictly inside the bitmap bounds.
   */
  fun drawInsetOctagonBorder(
    canvas: Canvas,
    width: Float,
    height: Float,
    cornerRadiusPx: Float,
    borderWidthPx: Float,
    borderArgb: Int,
    borderShader: Shader? = null,
  ) {
    if (borderWidthPx <= 0f) return
    val strokeInset = max(borderWidthPx * 1.25f, 1.5f)
    val innerW = (width - strokeInset * 2f).coerceAtLeast(0f)
    val innerH = (height - strokeInset * 2f).coerceAtLeast(0f)
    if (innerW <= 0f || innerH <= 0f) return
    val outerChamfer = computeOctagonChamferPx(width, height, cornerRadiusPx)
    // Shift diagonal inward by strokeInset: parallel chamfer length = c - strokeInset * (2 - sqrt(2))
    val insetChamfer = (outerChamfer - strokeInset * 0.58578644f).coerceIn(0f, min(innerW, innerH) * 0.5f)
    val borderPath = buildOctagonRectPath(
      left = strokeInset,
      top = strokeInset,
      right = width - strokeInset,
      bottom = height - strokeInset,
      chamferPx = insetChamfer,
    )
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = borderWidthPx
      strokeJoin = Paint.Join.MITER
      if (borderShader != null) {
        shader = borderShader
      } else {
        color = borderArgb
      }
    }
    canvas.drawPath(borderPath, borderPaint)
  }

  /**
   * Draws the standard non-clipped `1.dp` inset border stroke (`DESIGN_LANGUAGE.md` Section 5.8)
   * using `strokeInset = max(borderWidthPx * 1.25f, 1.5f)` and `cornerRadiusPx + borderWidthPx`.
   */
  fun drawInsetRoundedBorder(
    canvas: Canvas,
    width: Float,
    height: Float,
    cornerRadiusPx: Float,
    borderWidthPx: Float,
    borderArgb: Int,
    borderShader: Shader? = null,
  ) {
    if (borderWidthPx <= 0f) return
    val strokeInset = max(borderWidthPx * 1.25f, 1.5f)
    val borderRect = RectF(strokeInset, strokeInset, width - strokeInset, height - strokeInset)
    val borderRadius = max(
      0f,
      min(cornerRadiusPx + borderWidthPx, min(borderRect.width(), borderRect.height()) * 0.5f),
    )
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = borderWidthPx
      if (borderShader != null) {
        shader = borderShader
      } else {
        color = borderArgb
      }
    }
    canvas.drawRoundRect(borderRect, borderRadius, borderRadius, borderPaint)
  }

  /**
   * Renders a `16.dp` rounded (or 8-sided chamfered octagon when [octagonShape] is `true`) widget
   * card background [Bitmap] with optional radial glow, procedural [BackgroundTexture] overlay,
   * and non-clipped inset `1.dp` border (`DESIGN_LANGUAGE.md` Section 5.8).
   */
  fun renderWidgetCardBackgroundBitmap(
    palette: ToolboxWidgetPalette,
    widthPx: Int = 520,
    heightPx: Int = 520,
    minWidthPx: Int = 120,
    maxWidthPx: Int = 1400,
    minHeightPx: Int = 100,
    maxHeightPx: Int = 1600,
    cornerRadiusPx: Float = 32f,
    borderWidthPx: Float = 2f,
    baseFillArgb: Int = palette.surfaceArgb,
    borderArgb: Int = palette.borderArgb,
    radialGlowArgb: Int? = null,
    radialGlowAlpha: Float = 0f,
    radialGlowCenterYFraction: Float = 0.46f,
    radialGlowRadiusFraction: Float = 0.58f,
    octagonShape: Boolean = palette.hexagonIconButtons,
  ): Bitmap? {
    val safeW = widthPx.coerceIn(minWidthPx, maxWidthPx)
    val safeH = heightPx.coerceIn(minHeightPx, maxHeightPx)
    return try {
      val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      val w = safeW.toFloat()
      val h = safeH.toFloat()
      val fillRect = RectF(0f, 0f, w, h)
      val fillRadius = min(cornerRadiusPx, min(fillRect.width(), fillRect.height()) * 0.5f)
      val fillOctagonPath = if (octagonShape) {
        buildOctagonRectPath(0f, 0f, w, h, computeOctagonChamferPx(w, h, fillRadius))
      } else {
        null
      }

      val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = baseFillArgb
      }
      if (fillOctagonPath != null) {
        canvas.drawPath(fillOctagonPath, fillPaint)
      } else {
        canvas.drawRoundRect(fillRect, fillRadius, fillRadius, fillPaint)
      }

      if (radialGlowArgb != null && radialGlowAlpha > 0f) {
        val glowRadius = max(w, h) * radialGlowRadiusFraction
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          style = Paint.Style.FILL
          shader = RadialGradient(
            w * 0.5f,
            h * radialGlowCenterYFraction,
            glowRadius,
            intArrayOf(
              withAlpha(radialGlowArgb, radialGlowAlpha),
              withAlpha(radialGlowArgb, 0f),
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
          )
        }
        if (fillOctagonPath != null) {
          canvas.drawPath(fillOctagonPath, glowPaint)
        } else {
          canvas.drawRoundRect(fillRect, fillRadius, fillRadius, glowPaint)
        }
      }

      drawWidgetBackgroundTextureOverlay(
        bitmap = bitmap,
        cornerRadiusPx = fillRadius,
        texture = palette.backgroundTexture,
        primaryColor = Color(palette.primaryArgb),
        tertiaryColor = Color(palette.tertiaryArgb),
        secondaryColor = Color(palette.secondaryArgb),
        onSurfaceColor = Color(palette.onSurfaceArgb),
        isDarkTheme = palette.isDarkTheme,
        octagonShape = octagonShape,
      )

      if (octagonShape) {
        drawInsetOctagonBorder(
          canvas = canvas,
          width = w,
          height = h,
          cornerRadiusPx = cornerRadiusPx,
          borderWidthPx = borderWidthPx,
          borderArgb = borderArgb,
        )
      } else {
        drawInsetRoundedBorder(
          canvas = canvas,
          width = w,
          height = h,
          cornerRadiusPx = cornerRadiusPx,
          borderWidthPx = borderWidthPx,
          borderArgb = borderArgb,
        )
      }
      bitmap
    } catch (_: Throwable) {
      null
    }
  }

  /**
   * Renders a rounded pill or Hexagonify hexagon button/tile [Bitmap] with optional border stroke.
   */
  fun renderWidgetPillBitmap(
    fillArgb: Int,
    borderArgb: Int,
    widthPx: Int = 140,
    heightPx: Int = 110,
    cornerRadiusPx: Float = 28f,
    borderWidthPx: Float = 2f,
    hexagonShape: Boolean = false,
    verticalHexagon: Boolean = true,
  ): Bitmap? {
    val safeW = widthPx.coerceIn(60, 600)
    val safeH = heightPx.coerceIn(48, 400)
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
        val inset = max(borderWidthPx, 1f)
        val path = if (verticalHexagon) {
          buildVerticalHexagonPath(w, h, inset = inset)
        } else {
          buildHorizontalHexagonPath(w, h, inset = inset)
        }
        canvas.drawPath(path, fillPaint)
        if (borderWidthPx > 0f) {
          val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderWidthPx
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            color = borderArgb
          }
          canvas.drawPath(path, borderPaint)
        }
      } else {
        val fillRect = RectF(0f, 0f, w, h)
        val radius = min(cornerRadiusPx, min(w, h) * 0.5f)
        canvas.drawRoundRect(fillRect, radius, radius, fillPaint)
        if (borderWidthPx > 0f) {
          val strokeInset = max(borderWidthPx * 0.75f, 1f)
          val borderRect = RectF(strokeInset, strokeInset, w - strokeInset, h - strokeInset)
          val borderRadius = max(0f, min(radius, min(borderRect.width(), borderRect.height()) * 0.5f))
          val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderWidthPx
            color = borderArgb
          }
          canvas.drawRoundRect(borderRect, borderRadius, borderRadius, borderPaint)
        }
      }
      bitmap
    } catch (_: Throwable) {
      null
    }
  }
}
