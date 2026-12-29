/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.knoir.toolbox.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_AUTO_ANALOGOUS
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_AUTO_ANALOGOUS_MINUS_30
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_AUTO_COMPLEMENTARY
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_AUTO_MONOCHROMATIC
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_AUTO_SHADES
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_AUTO_SHADE_DEEP
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_AUTO_SHADE_MID
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_AUTO_SPLIT_COMPLEMENTARY
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_AUTO_SPLIT_COMPLEMENTARY_210
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_AUTO_TINT_LIGHT
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_AUTO_TRIADIC
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_AUTO_TRIADIC_240
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_MUSIC_ACCENT
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_MUSIC_DOMINANT
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_MUSIC_PLAYER
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_MUSIC_SECONDARY
import dev.knoir.toolbox.ui.main.BackgroundTexture
import dev.knoir.toolbox.ui.main.DEFAULT_ACCENT_COLOR_AUTO
import dev.knoir.toolbox.ui.main.DEFAULT_MUSIC_PLAYER_COLOR_OPTION
import dev.knoir.toolbox.ui.main.DEFAULT_MUSIC_PLAYER_THEME_ENABLED
import dev.knoir.toolbox.ui.main.DEFAULT_THEME_COLOR_SYSTEM
import dev.knoir.toolbox.ui.main.FALLBACK_THEME_COLOR_HEX
import dev.knoir.toolbox.ui.main.NavigationPreferencesBridge
import dev.knoir.toolbox.ui.main.THEME_COLOR_MUSIC_ACCENT
import dev.knoir.toolbox.ui.main.THEME_COLOR_MUSIC_DOMINANT
import dev.knoir.toolbox.ui.main.THEME_COLOR_MUSIC_PLAYER
import dev.knoir.toolbox.ui.main.THEME_COLOR_MUSIC_SECONDARY
import dev.knoir.toolbox.ui.main.THEME_COLOR_STARS_SIGN
import dev.knoir.toolbox.ui.main.ThemeMode
import dev.knoir.toolbox.ui.main.ToolboxThemeSettings
import dev.knoir.toolbox.ui.tools.AlbumArtPalette
import dev.knoir.toolbox.ui.tools.MusicPlayerEngine
import dev.knoir.toolbox.ui.tools.StarsEngine
import dev.knoir.toolbox.ui.tools.ZodiacSign
import kotlin.math.abs
import kotlin.math.roundToInt

enum class HarmonyMode(val label: String) {
    ANALOGOUS("Analogous"),
    SHADES("Tints & Shades"),
    COMPLEMENTARY("Complementary"),
    TRIADIC("Triadic"),
    SPLIT_COMPLEMENTARY("Split-Comp"),
}

private val DarkColorScheme = darkColorScheme(
    primary = primaryDark,
    onPrimary = onPrimaryDark,
    primaryContainer = primaryContainerDark,
    onPrimaryContainer = onPrimaryContainerDark,
    secondary = secondaryDark,
    onSecondary = onSecondaryDark,
    secondaryContainer = secondaryContainerDark,
    onSecondaryContainer = onSecondaryContainerDark,
    tertiary = tertiaryDark,
    onTertiary = onTertiaryDark,
    tertiaryContainer = tertiaryContainerDark,
    onTertiaryContainer = onTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = backgroundDark,
    onBackground = onBackgroundDark,
    surface = surfaceDark,
    onSurface = onSurfaceDark,
    surfaceVariant = surfaceVariantDark,
    onSurfaceVariant = onSurfaceVariantDark,
    outline = outlineDark,
    outlineVariant = outlineVariantDark,
    scrim = scrimDark,
    inverseSurface = inverseSurfaceDark,
    inverseOnSurface = inverseOnSurfaceDark,
    inversePrimary = inversePrimaryDark,
    surfaceDim = surfaceDimDark,
    surfaceBright = surfaceBrightDark,
    surfaceContainerLowest = surfaceContainerLowestDark,
    surfaceContainerLow = surfaceContainerLowDark,
    surfaceContainer = surfaceContainerDark,
    surfaceContainerHigh = surfaceContainerHighDark,
    surfaceContainerHighest = surfaceContainerHighestDark,
)

private val LightColorScheme = lightColorScheme(
    primary = primaryLight,
    onPrimary = onPrimaryLight,
    primaryContainer = primaryContainerLight,
    onPrimaryContainer = onPrimaryContainerLight,
    secondary = secondaryLight,
    onSecondary = onSecondaryLight,
    secondaryContainer = secondaryContainerLight,
    onSecondaryContainer = onSecondaryContainerLight,
    tertiary = tertiaryLight,
    onTertiary = onTertiaryLight,
    tertiaryContainer = tertiaryContainerLight,
    onTertiaryContainer = onTertiaryContainerLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    background = backgroundLight,
    onBackground = onBackgroundLight,
    surface = surfaceLight,
    onSurface = onSurfaceLight,
    surfaceVariant = surfaceVariantLight,
    onSurfaceVariant = onSurfaceVariantLight,
    outline = outlineLight,
    outlineVariant = outlineVariantLight,
    scrim = scrimLight,
    inverseSurface = inverseSurfaceLight,
    inverseOnSurface = inverseOnSurfaceLight,
    inversePrimary = inversePrimaryLight,
    surfaceDim = surfaceDimLight,
    surfaceBright = surfaceBrightLight,
    surfaceContainerLowest = surfaceContainerLowestLight,
    surfaceContainerLow = surfaceContainerLowLight,
    surfaceContainer = surfaceContainerLight,
    surfaceContainerHigh = surfaceContainerHighLight,
    surfaceContainerHighest = surfaceContainerHighestLight,
)

// Material 3 scheme for fallback color #8E66A6 (Toolbox Purple)
val Purple8E66A6LightColorScheme = lightColorScheme(
    primary = Color(0xFF734C8B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF3DAFF),
    onPrimaryContainer = Color(0xFF2C0044),
    secondary = Color(0xFF675A6E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEFDEF5),
    onSecondaryContainer = Color(0xFF221729),
    tertiary = Color(0xFF81525A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD9DF),
    onTertiaryContainer = Color(0xFF331018),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFDF7FF),
    onBackground = Color(0xFF1D1B1E),
    surface = Color(0xFFFDF7FF),
    onSurface = Color(0xFF1D1B1E),
    surfaceVariant = Color(0xFFE9DFEA),
    onSurfaceVariant = Color(0xFF4A454E),
    outline = Color(0xFF7C757F),
    outlineVariant = Color(0xFFCDC4CF),
)

val Purple8E66A6DarkColorScheme = darkColorScheme(
    primary = Color(0xFFDDB9F6),
    onPrimary = Color(0xFF421D5A),
    primaryContainer = Color(0xFF5A3472),
    onPrimaryContainer = Color(0xFFF3DAFF),
    secondary = Color(0xFFD3C2D8),
    onSecondary = Color(0xFF372C3E),
    secondaryContainer = Color(0xFF4E4356),
    onSecondaryContainer = Color(0xFFEFDEF5),
    tertiary = Color(0xFFF4B7BF),
    onTertiary = Color(0xFF4C252D),
    tertiaryContainer = Color(0xFF663B43),
    onTertiaryContainer = Color(0xFFFFD9DF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF151217),
    onBackground = Color(0xFFE7E1E6),
    surface = Color(0xFF151217),
    onSurface = Color(0xFFE7E1E6),
    surfaceVariant = Color(0xFF4A454E),
    onSurfaceVariant = Color(0xFFCDC4CF),
    outline = Color(0xFF968E99),
    outlineVariant = Color(0xFF4A454E),
)

fun parseHexColor(hex: String): Color? {
    val clean = hex.removePrefix("#").trim()
    if (clean.length != 6 && clean.length != 8) return null
    return try {
        val fullHex = if (clean.length == 6) "FF$clean" else clean
        Color(fullHex.toLong(16))
    } catch (_: Exception) {
        null
    }
}

enum class AccentHarmonyOption(
    val prefValue: String,
    val label: String,
    val shortLabel: String,
    val swatchLabel: String,
    val description: String,
    val harmonyMode: HarmonyMode,
    val hueShiftDegrees: Float = 0f,
) {
    ANALOGOUS(
        prefValue = ACCENT_COLOR_AUTO_ANALOGOUS,
        label = "Auto (Analogous +30°)",
        shortLabel = "Analogous (+30°)",
        swatchLabel = "+30°",
        description = "Adjacent on the color wheel (+30° hue shift) for smooth, cohesive highlights",
        harmonyMode = HarmonyMode.ANALOGOUS,
        hueShiftDegrees = 30f,
    ),
    ANALOGOUS_COOL(
        prefValue = ACCENT_COLOR_AUTO_ANALOGOUS_MINUS_30,
        label = "Auto (Analogous -30°)",
        shortLabel = "Analogous (-30°)",
        swatchLabel = "-30°",
        description = "Adjacent on the color wheel (-30° hue shift) for smooth, cohesive highlights",
        harmonyMode = HarmonyMode.ANALOGOUS,
        hueShiftDegrees = -30f,
    ),
    SHADES(
        prefValue = ACCENT_COLOR_AUTO_SHADES,
        label = "Auto (Soft Tint)",
        shortLabel = "Soft Tint",
        swatchLabel = "Soft",
        description = "Soft tonal tint of your main theme color for a unified monochromatic palette",
        harmonyMode = HarmonyMode.SHADES,
        hueShiftDegrees = 0f,
    ),
    TINT_LIGHT(
        prefValue = ACCENT_COLOR_AUTO_TINT_LIGHT,
        label = "Auto (Light Tint)",
        shortLabel = "Light Tint",
        swatchLabel = "Light",
        description = "Bright pastel tint of your main theme color",
        harmonyMode = HarmonyMode.SHADES,
        hueShiftDegrees = 0f,
    ),
    MONOCHROMATIC(
        prefValue = ACCENT_COLOR_AUTO_MONOCHROMATIC,
        label = "Auto (Monochromatic)",
        shortLabel = "Monochromatic",
        swatchLabel = "Base",
        description = "Matches your main theme color's hue directly",
        harmonyMode = HarmonyMode.SHADES,
        hueShiftDegrees = 0f,
    ),
    SHADE_MID(
        prefValue = ACCENT_COLOR_AUTO_SHADE_MID,
        label = "Auto (Mid Shade)",
        shortLabel = "Mid Shade",
        swatchLabel = "Mid",
        description = "Deeper tonal shade of your main theme color",
        harmonyMode = HarmonyMode.SHADES,
        hueShiftDegrees = 0f,
    ),
    SHADE_DEEP(
        prefValue = ACCENT_COLOR_AUTO_SHADE_DEEP,
        label = "Auto (Deep Shade)",
        shortLabel = "Deep Shade",
        swatchLabel = "Deep",
        description = "Rich dark shade of your main theme color",
        harmonyMode = HarmonyMode.SHADES,
        hueShiftDegrees = 0f,
    ),
    COMPLEMENTARY(
        prefValue = ACCENT_COLOR_AUTO_COMPLEMENTARY,
        label = "Auto (Complement)",
        shortLabel = "Complement (+180°)",
        swatchLabel = "+180°",
        description = "Automatically complements your main theme color (+180° hue shift)",
        harmonyMode = HarmonyMode.COMPLEMENTARY,
        hueShiftDegrees = 180f,
    ),
    TRIADIC(
        prefValue = ACCENT_COLOR_AUTO_TRIADIC,
        label = "Auto (Triadic +120°)",
        shortLabel = "Triadic (+120°)",
        swatchLabel = "+120°",
        description = "Evenly spaced triangle (+120° hue shift) for vibrant, balanced contrast",
        harmonyMode = HarmonyMode.TRIADIC,
        hueShiftDegrees = 120f,
    ),
    TRIADIC_SECONDARY(
        prefValue = ACCENT_COLOR_AUTO_TRIADIC_240,
        label = "Auto (Triadic +240°)",
        shortLabel = "Triadic (+240°)",
        swatchLabel = "+240°",
        description = "Evenly spaced triangle (+240° hue shift) for vibrant, balanced contrast",
        harmonyMode = HarmonyMode.TRIADIC,
        hueShiftDegrees = 240f,
    ),
    SPLIT_COMPLEMENTARY(
        prefValue = ACCENT_COLOR_AUTO_SPLIT_COMPLEMENTARY,
        label = "Auto (Split-Comp +150°)",
        shortLabel = "Split-Comp (+150°)",
        swatchLabel = "+150°",
        description = "Flanks the complement (+150° hue shift) for strong contrast with less tension",
        harmonyMode = HarmonyMode.SPLIT_COMPLEMENTARY,
        hueShiftDegrees = 150f,
    ),
    SPLIT_COMPLEMENTARY_SECONDARY(
        prefValue = ACCENT_COLOR_AUTO_SPLIT_COMPLEMENTARY_210,
        label = "Auto (Split-Comp +210°)",
        shortLabel = "Split-Comp (+210°)",
        swatchLabel = "+210°",
        description = "Flanks the complement (+210° hue shift) for strong contrast with less tension",
        harmonyMode = HarmonyMode.SPLIT_COMPLEMENTARY,
        hueShiftDegrees = 210f,
    );

    companion object {
        fun defaultForTheme(darkTheme: Boolean = false): AccentHarmonyOption =
            ANALOGOUS

        fun fromPrefValue(value: String?, darkTheme: Boolean = false): AccentHarmonyOption? {
            if (value.isNullOrBlank()) return null
            val trimmed = value.trim()
            if (trimmed.equals(DEFAULT_ACCENT_COLOR_AUTO, ignoreCase = true)) {
                return defaultForTheme(darkTheme)
            }
            if (trimmed.equals(ACCENT_COLOR_AUTO_COMPLEMENTARY, ignoreCase = true)) {
                return COMPLEMENTARY
            }
            return entries.find { it.prefValue.equals(trimmed, ignoreCase = true) }
        }

        fun defaultForMode(mode: HarmonyMode, darkTheme: Boolean = false): AccentHarmonyOption = when (mode) {
            HarmonyMode.ANALOGOUS -> ANALOGOUS
            HarmonyMode.SHADES -> if (darkTheme) SHADES else SHADE_MID
            HarmonyMode.COMPLEMENTARY -> COMPLEMENTARY
            HarmonyMode.TRIADIC -> TRIADIC
            HarmonyMode.SPLIT_COMPLEMENTARY -> SPLIT_COMPLEMENTARY
        }

        fun swatchesForMode(mode: HarmonyMode): List<AccentHarmonyOption> = when (mode) {
            HarmonyMode.ANALOGOUS -> listOf(
                ANALOGOUS_COOL,
                MONOCHROMATIC,
                ANALOGOUS,
            )
            HarmonyMode.SHADES -> listOf(
                TINT_LIGHT,
                SHADES,
                MONOCHROMATIC,
                SHADE_MID,
                SHADE_DEEP,
            )
            HarmonyMode.COMPLEMENTARY -> listOf(
                MONOCHROMATIC,
                COMPLEMENTARY,
            )
            HarmonyMode.TRIADIC -> listOf(
                MONOCHROMATIC,
                TRIADIC,
                TRIADIC_SECONDARY,
            )
            HarmonyMode.SPLIT_COMPLEMENTARY -> listOf(
                MONOCHROMATIC,
                SPLIT_COMPLEMENTARY,
                SPLIT_COMPLEMENTARY_SECONDARY,
            )
        }
    }
}

enum class MusicPlayerColorOption(
    val prefValue: String,
    val label: String,
    val swatchLabel: String,
    val description: String,
) {
    DOMINANT(
        prefValue = ACCENT_COLOR_MUSIC_PLAYER,
        label = "System Media (Dominant)",
        swatchLabel = "Dominant",
        description = "Matches the active Android system media player's dominant artwork color",
    ),
    SECONDARY(
        prefValue = ACCENT_COLOR_MUSIC_SECONDARY,
        label = "System Media (Secondary)",
        swatchLabel = "Secondary",
        description = "Matches the active Android system media player's secondary artwork color",
    ),
    ACCENT(
        prefValue = ACCENT_COLOR_MUSIC_ACCENT,
        label = "System Media (Accent)",
        swatchLabel = "Accent",
        description = "Matches the active Android system media player's vibrant artwork accent color",
    ),
    ;

    fun resolveColor(palette: AlbumArtPalette): Color = when (this) {
        DOMINANT -> palette.dominantColor
        SECONDARY -> palette.secondaryColor
        ACCENT -> palette.accentColor
    }

    fun resolveHex(palette: AlbumArtPalette): String = when (this) {
        DOMINANT -> palette.dominantHex
        SECONDARY -> palette.secondaryHex
        ACCENT -> palette.accentHex
    }

    companion object {
        fun fromPrefValue(value: String?): MusicPlayerColorOption? {
            if (value.isNullOrBlank()) return null
            val prefix = value.trim().substringBefore(':').trim()
            return when {
                prefix.equals(ACCENT_COLOR_MUSIC_PLAYER, ignoreCase = true) ||
                    prefix.equals(ACCENT_COLOR_MUSIC_DOMINANT, ignoreCase = true) ||
                    prefix.equals("MEDIA_PLAYER", ignoreCase = true) ||
                    prefix.equals("MEDIA_DOMINANT", ignoreCase = true) -> DOMINANT
                prefix.equals(ACCENT_COLOR_MUSIC_SECONDARY, ignoreCase = true) ||
                    prefix.equals("MEDIA_SECONDARY", ignoreCase = true) -> SECONDARY
                prefix.equals(ACCENT_COLOR_MUSIC_ACCENT, ignoreCase = true) ||
                    prefix.equals("MEDIA_ACCENT", ignoreCase = true) -> ACCENT
                else -> entries.find { it.prefValue.equals(prefix, ignoreCase = true) }
            }
        }
    }
}

fun resolveMusicPlayerHarmonyOption(
    accentColorSetting: String?,
    darkTheme: Boolean = false,
): AccentHarmonyOption {
    val defaultOption = AccentHarmonyOption.defaultForTheme(darkTheme)
    if (accentColorSetting.isNullOrBlank()) return defaultOption
    val trimmed = accentColorSetting.trim()
    if (':' in trimmed) {
        val suffix = trimmed.substringAfter(':').trim()
        AccentHarmonyOption.fromPrefValue(suffix, darkTheme = darkTheme)?.let { return it }
    }
    return defaultOption
}

fun buildMusicPlayerAccentPrefValue(
    musicOption: MusicPlayerColorOption = MusicPlayerColorOption.DOMINANT,
    harmonyOption: AccentHarmonyOption = AccentHarmonyOption.COMPLEMENTARY,
): String {
    return if (harmonyOption == AccentHarmonyOption.COMPLEMENTARY) {
        musicOption.prefValue
    } else {
        "${musicOption.prefValue}:${harmonyOption.prefValue}"
    }
}

fun calculateMusicPlayerBackgroundColor(
    baseBackground: Color,
    musicPalette: AlbumArtPalette = MusicPlayerEngine.activeTrackPalette,
    musicOption: MusicPlayerColorOption = MusicPlayerColorOption.DOMINANT,
): Color {
    return lerp(baseBackground, musicOption.resolveColor(musicPalette), 0.22f)
}

fun isAutoAccentColorSetting(accentColorSetting: String?): Boolean {
    return AccentHarmonyOption.fromPrefValue(accentColorSetting) != null
}

fun isMusicPlayerThemeColorSetting(themeColorSetting: String?): Boolean {
    return MusicPlayerColorOption.fromPrefValue(themeColorSetting) != null
}

fun isMusicPlayerAccentColorSetting(accentColorSetting: String?): Boolean {
    return MusicPlayerColorOption.fromPrefValue(accentColorSetting) != null
}

fun isStarsSignThemeColorSetting(themeColorSetting: String?): Boolean {
    return themeColorSetting?.trim().equals(THEME_COLOR_STARS_SIGN, ignoreCase = true)
}

fun resolveStarsSignThemeColor(
    sign: ZodiacSign = StarsEngine.activeSignState,
): Color {
    return parseHexColor(sign.powerColorHex) ?: ToolboxFallbackPurple
}

fun colorToHexString(color: Color): String {
    val r = (color.red * 255f).roundToInt().coerceIn(0, 255)
    val g = (color.green * 255f).roundToInt().coerceIn(0, 255)
    val b = (color.blue * 255f).roundToInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

private fun extractBaseHsv(baseColor: Color): Triple<Float, Float, Float> {
    val r = (baseColor.red * 255f).roundToInt().coerceIn(0, 255)
    val g = (baseColor.green * 255f).roundToInt().coerceIn(0, 255)
    val b = (baseColor.blue * 255f).roundToInt().coerceIn(0, 255)

    val rf = r / 255f
    val gf = g / 255f
    val bf = b / 255f
    val maxC = maxOf(rf, maxOf(gf, bf))
    val minC = minOf(rf, minOf(gf, bf))
    val delta = maxC - minC

    val hue = when {
        delta == 0f -> 0f
        maxC == rf -> 60f * (((gf - bf) / delta) % 6f)
        maxC == gf -> 60f * (((bf - rf) / delta) + 2f)
        else -> 60f * (((rf - gf) / delta) + 4f)
    }
    val normalizedHue = ((hue % 360f) + 360f) % 360f
    val sat = if (maxC == 0f) 0f else (delta / maxC)
    return Triple(normalizedHue, sat, maxC)
}

private fun hsvToComposeColor(hue: Float, sat: Float, value: Float): Color {
    val effectiveHue = ((hue % 360f) + 360f) % 360f
    val targetSat = sat.coerceIn(0f, 1f)
    val targetVal = value.coerceIn(0f, 1f)

    val c = targetVal * targetSat
    val x = c * (1f - abs(((effectiveHue / 60f) % 2f) - 1f))
    val m = targetVal - c

    val (rPrime, gPrime, bPrime) = when {
        effectiveHue < 60f -> Triple(c, x, 0f)
        effectiveHue < 120f -> Triple(x, c, 0f)
        effectiveHue < 180f -> Triple(0f, c, x)
        effectiveHue < 240f -> Triple(0f, x, c)
        effectiveHue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }

    return Color(
        red = (rPrime + m).coerceIn(0f, 1f),
        green = (gPrime + m).coerceIn(0f, 1f),
        blue = (bPrime + m).coerceIn(0f, 1f),
        alpha = 1f,
    )
}

/**
 * Calculates a hue-shifted accent color in HSV space for a given [baseColor].
 * Ensures the resulting color has sufficient saturation and brightness to function effectively
 * as a Material 3 accent/tertiary color.
 */
fun calculateHueShiftedAccentColor(
    baseColor: Color,
    hueShiftDegrees: Float,
): Color {
    val (normalizedHue, sat, value) = extractBaseHsv(baseColor)
    val delta = sat * value
    val shiftedHue = ((normalizedHue + hueShiftDegrees) % 360f + 360f) % 360f

    // If base color is nearly monochromatic (e.g. grayscale/black/white), fallback to warm amber accent
    val targetSat = if (delta < 0.05f) 0.85f else sat.coerceIn(0.50f, 0.95f)
    val targetVal = if (delta < 0.05f) 0.90f else value.coerceIn(0.60f, 0.95f)
    val effectiveHue = if (delta < 0.05f) {
        ((210f + hueShiftDegrees) % 360f + 360f) % 360f
    } else {
        shiftedHue
    }

    return hsvToComposeColor(effectiveHue, targetSat, targetVal)
}

/**
 * Calculates the complementary color (180-degree hue shift in HSV space) for a given [Color].
 * Ensures the resulting color has sufficient saturation and brightness to function effectively
 * as a Material 3 accent/tertiary color.
 */
fun calculateComplementaryColor(baseColor: Color): Color {
    return calculateHueShiftedAccentColor(baseColor, 180f)
}

/**
 * Calculates the automatic accent color for [baseColor] according to the selected [harmonyOption].
 */
fun calculateAccentHarmonyColor(
    baseColor: Color,
    harmonyOption: AccentHarmonyOption,
): Color {
    val (normalizedHue, sat, value) = extractBaseHsv(baseColor)
    val delta = sat * value
    val baseHue = if (delta < 0.05f) 210f else normalizedHue
    val baseSat = if (delta < 0.05f) 0.85f else sat
    val baseVal = if (delta < 0.05f) 0.90f else value

    return when (harmonyOption) {
        AccentHarmonyOption.COMPLEMENTARY,
        AccentHarmonyOption.ANALOGOUS,
        AccentHarmonyOption.ANALOGOUS_COOL,
        AccentHarmonyOption.TRIADIC,
        AccentHarmonyOption.TRIADIC_SECONDARY,
        AccentHarmonyOption.SPLIT_COMPLEMENTARY,
        AccentHarmonyOption.SPLIT_COMPLEMENTARY_SECONDARY,
        AccentHarmonyOption.MONOCHROMATIC -> {
            calculateHueShiftedAccentColor(baseColor, harmonyOption.hueShiftDegrees)
        }
        AccentHarmonyOption.TINT_LIGHT -> {
            hsvToComposeColor(
                hue = baseHue,
                sat = (baseSat * 0.45f).coerceIn(0.15f, 1f),
                value = 0.96f,
            )
        }
        AccentHarmonyOption.SHADES -> {
            hsvToComposeColor(
                hue = baseHue,
                sat = (baseSat * 0.75f).coerceIn(0.25f, 1f),
                value = 0.88f,
            )
        }
        AccentHarmonyOption.SHADE_MID -> {
            hsvToComposeColor(
                hue = baseHue,
                sat = baseSat.coerceIn(0.50f, 0.95f),
                value = (baseVal * 0.70f).coerceIn(0.12f, 1f),
            )
        }
        AccentHarmonyOption.SHADE_DEEP -> {
            hsvToComposeColor(
                hue = baseHue,
                sat = baseSat.coerceIn(0.50f, 0.95f),
                value = (baseVal * 0.42f).coerceIn(0.08f, 1f),
            )
        }
    }
}

data class TertiaryColorTokens(
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
)

fun createTertiaryTokens(accentSeed: Color, darkTheme: Boolean): TertiaryColorTokens {
    return if (darkTheme) {
        val tertiary = lerp(accentSeed, Color.White, 0.45f)
        TertiaryColorTokens(
            tertiary = tertiary,
            onTertiary = if (tertiary.luminance() > 0.5f) Color(0xFF1F1F1F) else Color.White,
            tertiaryContainer = lerp(accentSeed, Color.Black, 0.4f),
            onTertiaryContainer = lerp(accentSeed, Color.White, 0.88f),
        )
    } else {
        val tertiary = accentSeed
        TertiaryColorTokens(
            tertiary = tertiary,
            onTertiary = if (tertiary.luminance() > 0.5f) Color.Black else Color.White,
            tertiaryContainer = lerp(accentSeed, Color.White, 0.82f),
            onTertiaryContainer = lerp(accentSeed, Color.Black, 0.78f),
        )
    }
}

fun resolveEffectiveAccentColor(
    themeColorHex: String,
    accentColorSetting: String,
    fallbackPrimary: Color = ToolboxFallbackPurple,
    musicPalette: AlbumArtPalette = MusicPlayerEngine.activeTrackPalette,
    musicPlayerThemeEnabled: Boolean = false,
    musicPlayerColorOption: String = DEFAULT_MUSIC_PLAYER_COLOR_OPTION,
    isMusicPlaying: Boolean = false,
    darkTheme: Boolean = false,
): Color {
    val explicitMusicThemeOption = MusicPlayerColorOption.fromPrefValue(themeColorHex)
    val musicThemeOption = when {
        musicPlayerThemeEnabled && isMusicPlaying -> {
            explicitMusicThemeOption
                ?: MusicPlayerColorOption.fromPrefValue(musicPlayerColorOption)
                ?: MusicPlayerColorOption.DOMINANT
        }
        else -> explicitMusicThemeOption
    }
    val primary = musicThemeOption?.resolveColor(musicPalette)
        ?: (if (isStarsSignThemeColorSetting(themeColorHex)) resolveStarsSignThemeColor() else null)
        ?: parseHexColor(themeColorHex)
        ?: fallbackPrimary
    val musicOption = MusicPlayerColorOption.fromPrefValue(accentColorSetting)
    if (musicOption != null) {
        val musicHarmony = resolveMusicPlayerHarmonyOption(accentColorSetting, darkTheme = darkTheme)
        return calculateAccentHarmonyColor(musicOption.resolveColor(musicPalette), musicHarmony)
    }
    val harmonyOption = AccentHarmonyOption.fromPrefValue(accentColorSetting, darkTheme = darkTheme)
    if (harmonyOption != null) {
        return calculateAccentHarmonyColor(primary, harmonyOption)
    }
    val parsed = parseHexColor(accentColorSetting)
    if (parsed != null) return parsed
    return calculateAccentHarmonyColor(primary, AccentHarmonyOption.defaultForTheme(darkTheme))
}

fun createCustomColorScheme(
    seedColor: Color,
    darkTheme: Boolean,
    accentColor: Color? = null,
): ColorScheme {
    val accentSeed = accentColor ?: calculateAccentHarmonyColor(
        seedColor,
        AccentHarmonyOption.defaultForTheme(darkTheme),
    )
    val tertiaryTokens = createTertiaryTokens(accentSeed, darkTheme)
    return if (darkTheme) {
        darkColorScheme(
            primary = lerp(seedColor, Color.White, 0.45f),
            onPrimary = lerp(seedColor, Color.Black, 0.85f),
            primaryContainer = lerp(seedColor, Color.Black, 0.4f),
            onPrimaryContainer = lerp(seedColor, Color.White, 0.88f),
            secondary = lerp(seedColor, Color(0xFFB0B0B0), 0.5f),
            onSecondary = Color(0xFF1F1F1F),
            secondaryContainer = lerp(seedColor, Color(0xFF333333), 0.6f),
            onSecondaryContainer = lerp(seedColor, Color.White, 0.85f),
            tertiary = tertiaryTokens.tertiary,
            onTertiary = tertiaryTokens.onTertiary,
            tertiaryContainer = tertiaryTokens.tertiaryContainer,
            onTertiaryContainer = tertiaryTokens.onTertiaryContainer,
            surface = Color(0xFF151217),
            onSurface = Color(0xFFE7E1E6),
            surfaceVariant = lerp(seedColor, Color(0xFF4A454E), 0.75f),
            onSurfaceVariant = Color(0xFFCDC4CF),
            background = Color(0xFF151217),
            onBackground = Color(0xFFE7E1E6),
        )
    } else {
        lightColorScheme(
            primary = seedColor,
            onPrimary = if (seedColor.luminance() > 0.5f) Color.Black else Color.White,
            primaryContainer = lerp(seedColor, Color.White, 0.8f),
            onPrimaryContainer = lerp(seedColor, Color.Black, 0.78f),
            secondary = lerp(seedColor, Color(0xFF555555), 0.45f),
            onSecondary = Color.White,
            secondaryContainer = lerp(seedColor, Color.White, 0.86f),
            onSecondaryContainer = lerp(seedColor, Color.Black, 0.75f),
            tertiary = tertiaryTokens.tertiary,
            onTertiary = tertiaryTokens.onTertiary,
            tertiaryContainer = tertiaryTokens.tertiaryContainer,
            onTertiaryContainer = tertiaryTokens.onTertiaryContainer,
            surface = Color(0xFFFDF8FD),
            onSurface = Color(0xFF1D1B1E),
            surfaceVariant = lerp(seedColor, Color(0xFFE7E0EC), 0.85f),
            onSurfaceVariant = Color(0xFF4A454E),
            background = Color(0xFFFDF8FD),
            onBackground = Color(0xFF1D1B1E),
        )
    }
}

val LocalIsDarkTheme = compositionLocalOf { false }
internal val LocalHasActiveToolboxThemeMonitor = compositionLocalOf { false }

/**
 * Resolves the complete Material 3 [ColorScheme] for Toolbox according to the user's active
 * [darkTheme], [themeColor], [accentColor], [musicPlayerThemeEnabled], [musicPlayerColorOption],
 * [isMusicPlaying], [musicPalette], and [activeStarsSign].
 *
 * Shared between [ToolboxTheme] (in-app Compose UI) and `TodoListWidgets.resolveWidgetPalette`
 * (all Home Screen AppWidgets) so widget colors and app colors stay 100% synchronized.
 */
fun resolveToolboxColorScheme(
    context: Context? = null,
    darkTheme: Boolean,
    themeColor: String = DEFAULT_THEME_COLOR_SYSTEM,
    accentColor: String = DEFAULT_ACCENT_COLOR_AUTO,
    musicPlayerThemeEnabled: Boolean = DEFAULT_MUSIC_PLAYER_THEME_ENABLED,
    musicPlayerColorOption: String = DEFAULT_MUSIC_PLAYER_COLOR_OPTION,
    isMusicPlaying: Boolean = MusicPlayerEngine.isMusicPlaying,
    musicPalette: AlbumArtPalette = MusicPlayerEngine.activeTrackPalette,
    activeStarsSign: ZodiacSign = StarsEngine.activeSignState,
    dynamicColor: Boolean = (themeColor == DEFAULT_THEME_COLOR_SYSTEM),
): ColorScheme {
    val explicitMusicThemeOption = MusicPlayerColorOption.fromPrefValue(themeColor)
    val musicThemeOption = when {
        musicPlayerThemeEnabled && isMusicPlaying -> {
            explicitMusicThemeOption
                ?: MusicPlayerColorOption.fromPrefValue(musicPlayerColorOption)
                ?: MusicPlayerColorOption.DOMINANT
        }
        explicitMusicThemeOption != null && isMusicPlaying -> explicitMusicThemeOption
        else -> null
    }
    val isStarsSignTheme = isStarsSignThemeColorSetting(themeColor)
    val baseColorScheme = when {
        musicThemeOption != null -> {
            createCustomColorScheme(musicThemeOption.resolveColor(musicPalette), darkTheme)
        }
        isStarsSignTheme -> {
            createCustomColorScheme(resolveStarsSignThemeColor(activeStarsSign), darkTheme)
        }
        dynamicColor && context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            try {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } catch (_: Throwable) {
                if (darkTheme) Purple8E66A6DarkColorScheme else Purple8E66A6LightColorScheme
            }
        }
        themeColor == DEFAULT_THEME_COLOR_SYSTEM ||
            themeColor.equals(FALLBACK_THEME_COLOR_HEX, ignoreCase = true) -> {
            if (darkTheme) Purple8E66A6DarkColorScheme else Purple8E66A6LightColorScheme
        }
        themeColor.equals("#00668B", ignoreCase = true) -> {
            if (darkTheme) DarkColorScheme else LightColorScheme
        }
        else -> {
            val parsed = parseHexColor(themeColor)
            if (parsed != null) {
                createCustomColorScheme(parsed, darkTheme)
            } else {
                if (darkTheme) Purple8E66A6DarkColorScheme else Purple8E66A6LightColorScheme
            }
        }
    }

    val musicAccentOption = MusicPlayerColorOption.fromPrefValue(accentColor)
    val harmonyOption = AccentHarmonyOption.fromPrefValue(accentColor, darkTheme = darkTheme)
    val resolvedAccentColor = when {
        musicAccentOption != null -> {
            val musicHarmony = resolveMusicPlayerHarmonyOption(accentColor, darkTheme = darkTheme)
            calculateAccentHarmonyColor(musicAccentOption.resolveColor(musicPalette), musicHarmony)
        }
        harmonyOption != null -> calculateAccentHarmonyColor(baseColorScheme.primary, harmonyOption)
        else -> parseHexColor(accentColor) ?: calculateAccentHarmonyColor(
            baseColorScheme.primary,
            AccentHarmonyOption.defaultForTheme(darkTheme),
        )
    }

    val tertiaryTokens = createTertiaryTokens(resolvedAccentColor, darkTheme)
    return if (musicThemeOption != null) {
        val musicBaseColor = musicThemeOption.resolveColor(musicPalette)
        val musicBg = calculateMusicPlayerBackgroundColor(baseColorScheme.background, musicPalette, musicThemeOption)
        baseColorScheme.copy(
            background = musicBg,
            surface = musicBg,
            surfaceContainerLowest = lerp(baseColorScheme.surfaceContainerLowest, musicBaseColor, 0.18f),
            surfaceContainerLow = lerp(baseColorScheme.surfaceContainerLow, musicBaseColor, 0.16f),
            surfaceContainer = lerp(baseColorScheme.surfaceContainer, musicBaseColor, 0.20f),
            surfaceContainerHigh = lerp(baseColorScheme.surfaceContainerHigh, musicBaseColor, 0.18f),
            surfaceVariant = lerp(baseColorScheme.surfaceVariant, musicBaseColor, 0.20f),
            tertiary = tertiaryTokens.tertiary,
            onTertiary = tertiaryTokens.onTertiary,
            tertiaryContainer = tertiaryTokens.tertiaryContainer,
            onTertiaryContainer = tertiaryTokens.onTertiaryContainer,
        )
    } else {
        baseColorScheme.copy(
            tertiary = tertiaryTokens.tertiary,
            onTertiary = tertiaryTokens.onTertiary,
            tertiaryContainer = tertiaryTokens.tertiaryContainer,
            onTertiaryContainer = tertiaryTokens.onTertiaryContainer,
        )
    }
}

@Composable
fun ToolboxTheme(
    themeSettings: ToolboxThemeSettings,
    isMusicPlaying: Boolean? = null,
    content: @Composable () -> Unit,
) {
    ToolboxTheme(
        themeMode = themeSettings.themeMode,
        themeColor = themeSettings.themeColor,
        accentColor = themeSettings.accentColor,
        musicPlayerThemeEnabled = themeSettings.musicPlayerThemeEnabled,
        musicPlayerColorOption = themeSettings.musicPlayerColorOption,
        backgroundTexture = themeSettings.backgroundTexture,
        hexagonIconButtons = themeSettings.hexagonIconButtons,
        isMusicPlaying = isMusicPlaying,
        content = content,
    )
}

@Composable
fun ToolboxTheme(
    themeMode: ThemeMode = NavigationPreferencesBridge.themeMode,
    themeColor: String = DEFAULT_THEME_COLOR_SYSTEM,
    accentColor: String = DEFAULT_ACCENT_COLOR_AUTO,
    musicPlayerThemeEnabled: Boolean = NavigationPreferencesBridge.musicPlayerThemeEnabled,
    musicPlayerColorOption: String = NavigationPreferencesBridge.musicPlayerColorOption,
    backgroundTexture: BackgroundTexture = NavigationPreferencesBridge.backgroundTexture,
    hexagonIconButtons: Boolean = NavigationPreferencesBridge.hexagonIconButtons,
    isMusicPlaying: Boolean? = null,
    darkTheme: Boolean = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    },
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = (themeColor == DEFAULT_THEME_COLOR_SYSTEM),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val hasParentThemeMonitor = LocalHasActiveToolboxThemeMonitor.current
    val usesMusicColors = musicPlayerThemeEnabled ||
        isMusicPlayerThemeColorSetting(themeColor) ||
        isMusicPlayerAccentColorSetting(accentColor)

    LaunchedEffect(context, usesMusicColors, isInspection, hasParentThemeMonitor) {
        if (!hasParentThemeMonitor && !isInspection && usesMusicColors) {
            MusicPlayerEngine.ensureSystemMediaMonitoring(context)
            if (!MusicPlayerEngine.isInAppVideoPlaybackActive) {
                MusicPlayerEngine.syncExternalSystemMediaSessions(context)
            }
        }
    }

    // Only subscribe to MusicPlayerEngine playback/palette state when dynamic media colors are enabled.
    val effectiveIsMusicPlaying = isMusicPlaying ?: if (usesMusicColors) {
        MusicPlayerEngine.isMusicPlaying
    } else {
        false
    }
    val explicitMusicThemeOption = MusicPlayerColorOption.fromPrefValue(themeColor)
    val activeMusicThemeOption = when {
        musicPlayerThemeEnabled && effectiveIsMusicPlaying -> {
            explicitMusicThemeOption
                ?: MusicPlayerColorOption.fromPrefValue(musicPlayerColorOption)
                ?: MusicPlayerColorOption.DOMINANT
        }
        explicitMusicThemeOption != null && effectiveIsMusicPlaying -> explicitMusicThemeOption
        else -> null
    }
    val usesMusicAccent = isMusicPlayerAccentColorSetting(accentColor)
    val musicPalette = if (activeMusicThemeOption != null || usesMusicAccent) {
        MusicPlayerEngine.activeTrackPalette
    } else {
        MusicPlayerEngine.defaultFallbackPalette
    }

    // Only subscribe to StarsEngine sign state when Current Star Sign theme is active.
    val isStarsSignTheme = isStarsSignThemeColorSetting(themeColor)
    LaunchedEffect(context, isStarsSignTheme, isInspection) {
        if (!isInspection && isStarsSignTheme) {
            StarsEngine.resolveCurrentSign(context = context)
        }
    }
    val activeStarsSign = if (isStarsSignTheme) {
        StarsEngine.activeSignState
    } else {
        ZodiacSign.ARIES
    }

    val usesSystemDynamicPalette = activeMusicThemeOption == null &&
        !isStarsSignTheme &&
        dynamicColor &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val systemDynamicConfiguration = if (usesSystemDynamicPalette) {
        LocalConfiguration.current
    } else {
        null
    }

    val effectivePrimaryKey = when {
        activeMusicThemeOption != null -> {
            "MUSIC:${activeMusicThemeOption.name}:${musicPalette.dominantHex}:${musicPalette.secondaryHex}:${musicPalette.accentHex}"
        }
        isStarsSignTheme -> "STARS:${activeStarsSign.name}"
        else -> "STATIC:${themeColor.trim().uppercase()}"
    }
    val effectiveAccentKey = if (usesMusicAccent) {
        "MUSIC_ACCENT:${accentColor.trim().uppercase()}:${musicPalette.dominantHex}:${musicPalette.secondaryHex}:${musicPalette.accentHex}"
    } else {
        accentColor.trim().uppercase()
    }

    // Memoize ColorScheme by its effective color inputs so non-color style toggles
    // (backgroundTexture, hexagonIconButtons) and inactive media/sign updates preserve
    // the exact same ColorScheme instance (and its cached Material 3 component colors)
    // without triggering LocalColorScheme whole-tree invalidations.
    val colorScheme = remember(
        usesSystemDynamicPalette,
        context.takeIf { usesSystemDynamicPalette },
        systemDynamicConfiguration,
        darkTheme,
        dynamicColor,
        effectivePrimaryKey,
        effectiveAccentKey,
    ) {
        resolveToolboxColorScheme(
            context = context,
            darkTheme = darkTheme,
            themeColor = themeColor,
            accentColor = accentColor,
            musicPlayerThemeEnabled = musicPlayerThemeEnabled,
            musicPlayerColorOption = musicPlayerColorOption,
            isMusicPlaying = effectiveIsMusicPlaying,
            musicPalette = musicPalette,
            activeStarsSign = activeStarsSign,
            dynamicColor = dynamicColor,
        )
    }

    // Refresh Home Screen AppWidgets on a conflated background coroutine only when the
    // effective theme palette, background texture, or Hexagonify state has actually changed.
    LaunchedEffect(
        context,
        isInspection,
        hasParentThemeMonitor,
        colorScheme,
        backgroundTexture,
        hexagonIconButtons,
    ) {
        if (!hasParentThemeMonitor && !isInspection) {
            NavigationPreferencesBridge.refreshAllWidgetsIfThemeChanged(context)
        }
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalBackgroundTexture provides backgroundTexture,
        LocalHexagonIconButtons provides hexagonIconButtons,
        LocalHasActiveToolboxThemeMonitor provides true,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}

