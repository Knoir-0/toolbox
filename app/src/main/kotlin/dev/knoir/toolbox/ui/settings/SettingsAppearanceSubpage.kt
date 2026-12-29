package dev.knoir.toolbox.ui.settings

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.knoir.toolbox.ui.main.BackgroundTexture
import dev.knoir.toolbox.ui.main.DEFAULT_ACCENT_COLOR_AUTO
import dev.knoir.toolbox.ui.main.DEFAULT_THEME_COLOR_SYSTEM
import dev.knoir.toolbox.ui.main.NavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.THEME_COLOR_STARS_SIGN
import dev.knoir.toolbox.ui.main.ThemeMode
import dev.knoir.toolbox.ui.theme.AccentHarmonyOption
import dev.knoir.toolbox.ui.theme.BackgroundTexturePreviewBox
import dev.knoir.toolbox.ui.theme.Button
import dev.knoir.toolbox.ui.theme.Card
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.FilterChip
import dev.knoir.toolbox.ui.theme.HarmonyMode
import dev.knoir.toolbox.ui.theme.HexagonShape
import dev.knoir.toolbox.ui.theme.MusicPlayerColorOption
import dev.knoir.toolbox.ui.theme.OutlinedButton
import dev.knoir.toolbox.ui.theme.OutlinedCard
import dev.knoir.toolbox.ui.theme.ToolboxFallbackPurple
import dev.knoir.toolbox.ui.theme.calculateAccentHarmonyColor
import dev.knoir.toolbox.ui.theme.colorToHexString
import dev.knoir.toolbox.ui.theme.isMusicPlayerThemeColorSetting
import dev.knoir.toolbox.ui.theme.isStarsSignThemeColorSetting
import dev.knoir.toolbox.ui.theme.parseHexColor
import dev.knoir.toolbox.ui.theme.resolveCardShape
import dev.knoir.toolbox.ui.theme.toolboxScreenBackground
import dev.knoir.toolbox.ui.tools.ACCENT_PRESET_COLORS
import dev.knoir.toolbox.ui.tools.PRESET_COLORS
import dev.knoir.toolbox.ui.tools.ToolboxTopBar
import dev.knoir.toolbox.ui.tools.resolveInitialCustomHexInput
import dev.knoir.toolbox.ui.tools.sanitizeCustomHexFieldInput

/**
 * Full-screen **Colors & Style** sub-page covering:
 * - Theme Color (System Preset, capability-gated Star Sign, capability-gated System Media Colors,
 *   Preset Swatches, Custom Hex)
 * - Accent Color (Auto Harmonies, Preset Accent Swatches, Custom Accent Hex)
 * - Style (None, Hexagonify toggle, and 13 procedural background textures)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAppearanceSubpage(
  config: AppSettingsConfig,
  preferencesRepository: NavigationPreferencesRepository,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onNavigateBack() }

  val themeSettings by preferencesRepository.themeSettingsFlow.collectAsState()
  val (
    themeMode,
    themeColor,
    accentColor,
    musicPlayerThemeEnabled,
    musicPlayerColorOption,
    backgroundTexture,
    hexagonIconButtons,
  ) = themeSettings

  val starSignTheme = config.starSignThemeProvider?.invoke()
  val systemMediaTheme = config.systemMediaThemeProvider?.invoke()
  val haptic = LocalHapticFeedback.current
  val context = LocalContext.current

  var customHexInput by rememberSaveable(themeColor) {
    mutableStateOf(resolveInitialCustomHexInput(themeColor))
  }
  var customAccentHexInput by rememberSaveable(accentColor) {
    mutableStateOf(resolveInitialCustomHexInput(accentColor))
  }

  val selectedMusicColorOption = remember(themeColor, musicPlayerColorOption) {
    MusicPlayerColorOption.fromPrefValue(themeColor)
      ?: MusicPlayerColorOption.fromPrefValue(musicPlayerColorOption)
      ?: MusicPlayerColorOption.DOMINANT
  }
  val isStarsSignSelected = starSignTheme != null && isStarsSignThemeColorSetting(themeColor)
  val isMusicThemeCurrentlyActive =
    systemMediaTheme != null && musicPlayerThemeEnabled && systemMediaTheme.isPlaying

  val activeThemeColorPreset = PRESET_COLORS.find { it.hex.equals(themeColor, ignoreCase = true) }
  val fallbackThemeColorSummary = when {
    themeColor == DEFAULT_THEME_COLOR_SYSTEM || isMusicPlayerThemeColorSetting(themeColor) -> "System Preset"
    isStarsSignSelected -> "Current Star Sign (${starSignTheme.displayName})"
    activeThemeColorPreset != null -> "${activeThemeColorPreset.name} (${activeThemeColorPreset.hex})"
    else -> "Custom ($themeColor)"
  }
  val themeColorSummary = if (isMusicThemeCurrentlyActive) {
    "${selectedMusicColorOption.label} • Fallback: $fallbackThemeColorSummary"
  } else {
    fallbackThemeColorSummary
  }

  val currentPrimary = MaterialTheme.colorScheme.primary
  val themeBackgroundIsDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val isDarkTheme = when (themeMode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> themeBackgroundIsDark
  }
  val defaultAutoHarmony = remember(isDarkTheme) {
    AccentHarmonyOption.defaultForTheme(isDarkTheme)
  }
  val defaultAutoAccentColor = remember(currentPrimary, defaultAutoHarmony) {
    calculateAccentHarmonyColor(currentPrimary, defaultAutoHarmony)
  }
  val activeAutoHarmony = remember(accentColor, isDarkTheme) {
    AccentHarmonyOption.fromPrefValue(accentColor, darkTheme = isDarkTheme)
  }
  var selectedHarmonyMode by rememberSaveable {
    mutableStateOf(activeAutoHarmony?.harmonyMode ?: HarmonyMode.ANALOGOUS)
  }
  LaunchedEffect(activeAutoHarmony) {
    if (activeAutoHarmony != null && activeAutoHarmony != AccentHarmonyOption.MONOCHROMATIC) {
      selectedHarmonyMode = activeAutoHarmony.harmonyMode
    }
  }
  val activeAutoHarmonyColor = remember(currentPrimary, activeAutoHarmony, defaultAutoAccentColor) {
    if (activeAutoHarmony != null) {
      calculateAccentHarmonyColor(currentPrimary, activeAutoHarmony)
    } else {
      defaultAutoAccentColor
    }
  }
  val activeMusicAccentOption = remember(accentColor) {
    MusicPlayerColorOption.fromPrefValue(accentColor)
  }
  val activeAccentPreset = ACCENT_PRESET_COLORS.find { it.hex.equals(accentColor, ignoreCase = true) }
  val accentColorSummary = when {
    activeAutoHarmony != null -> activeAutoHarmony.label
    activeMusicAccentOption != null && systemMediaTheme != null -> activeMusicAccentOption.label
    activeAccentPreset != null -> "${activeAccentPreset.name} (${activeAccentPreset.hex})"
    else -> "Custom ($accentColor)"
  }

  val backgroundTextureSummary = remember(backgroundTexture, hexagonIconButtons) {
    val base = if (backgroundTexture == BackgroundTexture.NONE) {
      "None (Default)"
    } else {
      "${backgroundTexture.displayName} • ${backgroundTexture.subtitle}"
    }
    if (hexagonIconButtons) "$base • Hexagonify" else base
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background, texture = backgroundTexture)
      .testTag("settings_appearance_subpage"),
  ) {
    ToolboxTopBar(
      title = "Colors & Style",
      subtext = "Theme color, accent, textures & Hexagonify",
      icon = Icons.Default.Palette,
      onNavigateBack = onNavigateBack,
      backContentDescription = "Back to Settings",
      backButtonTestTag = "action_navigate_back",
      showSettingsAction = false,
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      // 1. Theme Color Card
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("theme_color_card"),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(
              imageVector = Icons.Default.Palette,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Theme Color",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = themeColorSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Text(
            text = "Default uses system preset (Material You on Android 12+, #8E66A6 fallback on older Android versions).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          // System Preset Option Card
          val isSystemSelected =
            themeColor == DEFAULT_THEME_COLOR_SYSTEM || isMusicPlayerThemeColorSetting(themeColor)
          OutlinedCard(
            onClick = {
              preferencesRepository.setThemeColor(DEFAULT_THEME_COLOR_SYSTEM)
              customHexInput = ""
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("color_preset_system"),
            shape = RoundedCornerShape(12.dp),
            border = CardDefaults.outlinedCardBorder().copy(
              brush = SolidColor(
                if (isSystemSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
              ),
            ),
            colors = CardDefaults.outlinedCardColors(
              containerColor = if (isSystemSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
              } else {
                Color.Transparent
              },
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        ToolboxFallbackPurple
                      },
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (isSystemSelected) {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
                Column {
                  Text(
                    text = "System Preset",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                      "Material You dynamic colors"
                    } else {
                      "Default Purple (#8E66A6) fallback"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              if (isSystemSelected) {
                ActivePillBadge("Active")
              }
            }
          }

          // Capability-Gated: Current Star Sign Option Card (only when Stars is included)
          if (starSignTheme != null) {
            OutlinedCard(
              onClick = {
                starSignTheme.onRefresh?.invoke()
                preferencesRepository.setThemeColor(THEME_COLOR_STARS_SIGN)
                customHexInput = ""
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("color_preset_stars_sign"),
              shape = RoundedCornerShape(12.dp),
              border = CardDefaults.outlinedCardBorder().copy(
                brush = SolidColor(
                  if (isStarsSignSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant,
                ),
              ),
              colors = CardDefaults.outlinedCardColors(
                containerColor = if (isStarsSignSelected) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                  Color.Transparent
                },
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    modifier = Modifier
                      .size(24.dp)
                      .clip(CircleShape)
                      .background(starSignTheme.resolvedColor),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isStarsSignSelected) {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                      )
                    } else {
                      Text(
                        text = starSignTheme.glyph,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                  Column {
                    Text(
                      text = "Current Star Sign (${starSignTheme.displayName})",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "${starSignTheme.powerColorName} (${starSignTheme.powerColorHex}) • ${starSignTheme.dateRange}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }

                if (isStarsSignSelected) {
                  ActivePillBadge("Active")
                }
              }
            }
          }

          // Capability-Gated: System Media Colors (only when Music / NotificationListener is enabled)
          if (systemMediaTheme != null) {
            val isMusicThemeSelected = musicPlayerThemeEnabled
            val activeMusicThemeColor = systemMediaTheme.colorFor(selectedMusicColorOption)

            OutlinedCard(
              modifier = Modifier
                .fillMaxWidth()
                .clip(resolveCardShape(RoundedCornerShape(12.dp)))
                .toggleable(
                  value = isMusicThemeSelected,
                  role = Role.Checkbox,
                  onValueChange = { checked ->
                    preferencesRepository.setMusicPlayerThemeEnabled(checked)
                    if (checked) {
                      systemMediaTheme.onSync()
                    }
                  },
                )
                .testTag("color_preset_music_player"),
              shape = RoundedCornerShape(12.dp),
              border = CardDefaults.outlinedCardBorder().copy(
                brush = SolidColor(
                  if (isMusicThemeSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant,
                ),
              ),
              colors = CardDefaults.outlinedCardColors(
                containerColor = if (isMusicThemeSelected) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                  Color.Transparent
                },
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Checkbox(
                    checked = isMusicThemeSelected,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(
                      checkedColor = MaterialTheme.colorScheme.primary,
                      uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                  )
                  Box(
                    modifier = Modifier
                      .size(24.dp)
                      .clip(CircleShape)
                      .background(activeMusicThemeColor),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Default.MusicNote,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(15.dp),
                    )
                  }
                  Column {
                    Text(
                      text = if (isMusicThemeSelected) {
                        selectedMusicColorOption.label
                      } else {
                        "System Media Colors"
                      },
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = when {
                        !isMusicThemeSelected ->
                          "When checked, themes ${config.appName} from active media artwork (falls back to selected theme color)"
                        systemMediaTheme.playingStatusSummary != null ->
                          "${systemMediaTheme.playingStatusSummary} (${selectedMusicColorOption.swatchLabel})"
                        else ->
                          "Follows Android system media player • Fallback: $fallbackThemeColorSummary"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }

                if (isMusicThemeCurrentlyActive) {
                  ActivePillBadge("Playing")
                }
              }
            }

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_music_player_swatches_section"),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "System Media Palette",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = systemMediaTheme.activeTrackSummary ?: "Follows Android system media player",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                systemMediaTheme.swatches.forEach { swatch ->
                  val musicOption = swatch.option
                  val isSwatchSelected = isMusicThemeSelected && selectedMusicColorOption == musicOption

                  Surface(
                    onClick = {
                      preferencesRepository.setMusicPlayerColorOption(musicOption.prefValue)
                      preferencesRepository.setMusicPlayerThemeEnabled(true)
                      systemMediaTheme.onSync()
                    },
                    modifier = Modifier
                      .weight(1f)
                      .testTag("theme_music_swatch_${musicOption.name.lowercase()}"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSwatchSelected) {
                      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                      MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                      width = if (isSwatchSelected) 2.dp else 1.dp,
                      color = if (isSwatchSelected) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                      },
                    ),
                  ) {
                    Column(
                      modifier = Modifier.padding(8.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Box(
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(40.dp)
                          .background(swatch.color, RoundedCornerShape(10.dp))
                          .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp),
                          ),
                        contentAlignment = Alignment.Center,
                      ) {
                        if (isSwatchSelected) {
                          Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected ${musicOption.label}",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                          )
                        }
                      }
                      Text(
                        text = musicOption.swatchLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSwatchSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSwatchSelected) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = swatch.hex,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }

              if (!systemMediaTheme.isListenerEnabled && !systemMediaTheme.isExternalMediaApp) {
                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("system_media_listener_permission_banner"),
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                  border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                  ),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = "Grant Notification Access so ${config.appName} can read artwork & track colors from external media apps.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    )
                    OutlinedButton(
                      onClick = { systemMediaTheme.onOpenListenerSettings(context) },
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                      modifier = Modifier.testTag("grant_system_media_access_button"),
                    ) {
                      Text(
                        text = "Grant Access",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }
              }
            }
          }

          // Preset Color Swatches
          Text(
            text = "Preset Colors",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PRESET_COLORS.forEach { preset ->
              val isSelected = themeColor.equals(preset.hex, ignoreCase = true)
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    preferencesRepository.setThemeColor(preset.hex)
                    customHexInput = preset.hex
                  }
                  .padding(4.dp)
                  .testTag("color_swatch_${preset.hex}"),
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(preset.color)
                    .border(
                      width = if (isSelected) 3.dp else 1.dp,
                      color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                      shape = CircleShape,
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = "Selected ${preset.name}",
                      tint = Color.White,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
                Text(
                  text = if (preset.isFallbackDefault) "#8E66A6" else preset.name.split(" ").first(),
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                )
              }
            }
          }

          // Custom Hex Color Input
          Text(
            text = "Custom Color",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )

          val parsedCustomColor = remember(customHexInput) { parseHexColor(customHexInput) }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = customHexInput,
              onValueChange = { input ->
                val sanitized = sanitizeCustomHexFieldInput(input)
                customHexInput = sanitized
                if (parseHexColor(sanitized) != null) {
                  preferencesRepository.setThemeColor(sanitized.uppercase())
                }
              },
              label = { Text("Hex Color (e.g. #8E66A6)") },
              placeholder = { Text("#8E66A6") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              leadingIcon = {
                Box(
                  modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(parsedCustomColor ?: Color.Gray)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                )
              },
              modifier = Modifier
                .weight(1f)
                .testTag("custom_color_input"),
              colors = OutlinedTextFieldDefaults.colors(),
            )

            if (parsedCustomColor != null) {
              Button(
                onClick = { preferencesRepository.setThemeColor(customHexInput.uppercase()) },
                modifier = Modifier.testTag("apply_custom_color_button"),
              ) {
                Text("Apply")
              }
            }
          }
        }
      }

      // 2. Accent Color Card
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("accent_color_card"),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Brush,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Accent Color",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = accentColorSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Text(
            text = "Accent color used for key highlights and controls across ${config.appName}. Defaults to Analogous (+30°) of the main theme color.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          val isAutoAccentSelected = activeAutoHarmony != null

          OutlinedCard(
            onClick = {
              selectedHarmonyMode = HarmonyMode.ANALOGOUS
              preferencesRepository.setAccentColor(DEFAULT_ACCENT_COLOR_AUTO)
              customAccentHexInput = ""
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("accent_preset_auto"),
            shape = RoundedCornerShape(12.dp),
            border = CardDefaults.outlinedCardBorder().copy(
              brush = SolidColor(
                if (isAutoAccentSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
              ),
            ),
            colors = CardDefaults.outlinedCardColors(
              containerColor = if (isAutoAccentSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
              } else {
                Color.Transparent
              },
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Box(
                  modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(activeAutoHarmonyColor),
                  contentAlignment = Alignment.Center,
                ) {
                  if (isAutoAccentSelected) {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
                Column {
                  Text(
                    text = (activeAutoHarmony ?: defaultAutoHarmony).label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = (activeAutoHarmony ?: defaultAutoHarmony).description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              if (isAutoAccentSelected) {
                ActivePillBadge("Active")
              }
            }
          }

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("accent_color_harmonies_section"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Color Harmonies (Auto)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Auto-tracks theme",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              HarmonyMode.entries.forEach { mode ->
                val defaultOption = AccentHarmonyOption.defaultForMode(mode, isDarkTheme)
                val isModeSelected = selectedHarmonyMode == mode && isAutoAccentSelected
                FilterChip(
                  selected = isModeSelected,
                  onClick = {
                    selectedHarmonyMode = mode
                    preferencesRepository.setAccentColor(defaultOption.prefValue)
                    customAccentHexInput = ""
                  },
                  shape = CircleShape,
                  label = {
                    Text(
                      text = mode.label,
                      fontWeight = if (isModeSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                  },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  ),
                  modifier = Modifier.testTag("accent_harmony_mode_${mode.name.lowercase()}"),
                )
              }
            }

            val harmonySwatches = remember(selectedHarmonyMode) {
              AccentHarmonyOption.swatchesForMode(selectedHarmonyMode)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              harmonySwatches.forEach { swatchOption ->
                val swatchColor = remember(currentPrimary, swatchOption) {
                  calculateAccentHarmonyColor(currentPrimary, swatchOption)
                }
                val swatchHex = remember(swatchColor) {
                  colorToHexString(swatchColor)
                }
                val isSwatchSelected = activeAutoHarmony == swatchOption

                Surface(
                  onClick = {
                    preferencesRepository.setAccentColor(swatchOption.prefValue)
                    customAccentHexInput = ""
                  },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("accent_harmony_swatch_${swatchOption.name.lowercase()}"),
                  shape = RoundedCornerShape(14.dp),
                  color = if (isSwatchSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                  } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                  },
                  border = BorderStroke(
                    width = if (isSwatchSelected) 2.dp else 1.dp,
                    color = if (isSwatchSelected) {
                      MaterialTheme.colorScheme.primary
                    } else {
                      MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    },
                  ),
                ) {
                  Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .background(swatchColor, RoundedCornerShape(10.dp))
                        .border(
                          width = 1.dp,
                          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                          shape = RoundedCornerShape(10.dp),
                        ),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (isSwatchSelected) {
                        Icon(
                          imageVector = Icons.Default.Check,
                          contentDescription = "Selected ${swatchOption.label}",
                          tint = Color.White,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                    Text(
                      text = swatchOption.swatchLabel,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = if (isSwatchSelected) FontWeight.Bold else FontWeight.SemiBold,
                      color = if (isSwatchSelected) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        MaterialTheme.colorScheme.onSurface
                      },
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = swatchHex,
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                      fontFamily = FontFamily.Monospace,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }

          Text(
            text = "Preset Accent Colors",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ACCENT_PRESET_COLORS.forEach { preset ->
              val isSelected = accentColor.equals(preset.hex, ignoreCase = true)
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    preferencesRepository.setAccentColor(preset.hex)
                    customAccentHexInput = preset.hex
                  }
                  .padding(4.dp)
                  .testTag("accent_preset_${preset.hex.removePrefix("#").lowercase()}"),
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(preset.color)
                    .border(
                      width = if (isSelected) 3.dp else 1.dp,
                      color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                      shape = CircleShape,
                    )
                    .testTag("accent_swatch_${preset.hex}"),
                  contentAlignment = Alignment.Center,
                ) {
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = "Selected ${preset.name}",
                      tint = Color.White,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
                Text(
                  text = preset.name.split(" ").first(),
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                )
              }
            }
          }

          Text(
            text = "Custom Accent Color",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )

          val parsedCustomAccent = remember(customAccentHexInput) { parseHexColor(customAccentHexInput) }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = customAccentHexInput,
              onValueChange = { input ->
                val sanitized = sanitizeCustomHexFieldInput(input)
                customAccentHexInput = sanitized
                if (parseHexColor(sanitized) != null) {
                  preferencesRepository.setAccentColor(sanitized.uppercase())
                }
              },
              label = { Text("Accent Hex (e.g. #E65100)") },
              placeholder = { Text("#E65100") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              leadingIcon = {
                Box(
                  modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(parsedCustomAccent ?: Color.Gray)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                )
              },
              modifier = Modifier
                .weight(1f)
                .testTag("custom_accent_color_input"),
              colors = OutlinedTextFieldDefaults.colors(),
            )

            if (parsedCustomAccent != null) {
              Button(
                onClick = { preferencesRepository.setAccentColor(customAccentHexInput.uppercase()) },
                modifier = Modifier.testTag("apply_custom_accent_color_button"),
              ) {
                Text("Apply")
              }
            }
          }
        }
      }

      // 3. Style & Background Textures Card
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("background_texture_card"),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Default.Texture,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Column {
                Text(
                  text = "Style",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = backgroundTextureSummary,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.testTag("background_texture_summary"),
                )
              }
            }

            BackgroundTexturePreviewBox(
              texture = backgroundTexture,
              modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .testTag("background_texture_badge"),
            )
          }

          Text(
            text = "Apply a procedural background texture across screens using your active theme and accent colors.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          // None (Default) Option
          val isNoneTextureSelected = backgroundTexture == BackgroundTexture.NONE
          OutlinedCard(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              preferencesRepository.setBackgroundTexture(BackgroundTexture.NONE)
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("background_texture_option_none"),
            shape = RoundedCornerShape(12.dp),
            border = CardDefaults.outlinedCardBorder().copy(
              brush = SolidColor(
                if (isNoneTextureSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
              ),
            ),
            colors = CardDefaults.outlinedCardColors(
              containerColor = if (isNoneTextureSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
              } else {
                Color.Transparent
              },
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Box(
                  modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  if (isNoneTextureSelected) {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
                Column {
                  Text(
                    text = "None (Default)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = BackgroundTexture.NONE.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              if (isNoneTextureSelected) {
                ActivePillBadge("Active")
              }
            }
          }

          // Hexagonify Toggle Card
          OutlinedCard(
            modifier = Modifier
              .fillMaxWidth()
              .clip(resolveCardShape(RoundedCornerShape(12.dp)))
              .toggleable(
                value = hexagonIconButtons,
                role = Role.Checkbox,
                onValueChange = { checked ->
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  preferencesRepository.setHexagonIconButtons(checked)
                },
              )
              .testTag("hexagon_icon_buttons_toggle"),
            shape = RoundedCornerShape(12.dp),
            border = CardDefaults.outlinedCardBorder().copy(
              brush = SolidColor(
                if (hexagonIconButtons) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
              ),
            ),
            colors = CardDefaults.outlinedCardColors(
              containerColor = if (hexagonIconButtons) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
              } else {
                Color.Transparent
              },
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Checkbox(
                  checked = hexagonIconButtons,
                  onCheckedChange = null,
                  colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                )
                Box(
                  modifier = Modifier
                    .size(28.dp)
                    .clip(HexagonShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .border(1.dp, MaterialTheme.colorScheme.primary, HexagonShape),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = if (hexagonIconButtons) Icons.Default.Check else Icons.Default.Texture,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                }
                Column {
                  Text(
                    text = "Hexagonify",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "Hexagons are the bestagons",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              if (hexagonIconButtons) {
                ActivePillBadge("Active")
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Texture Presets",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "${BackgroundTexture.presets.size} presets",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          val presetRows = remember { BackgroundTexture.presets.chunked(2) }
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            presetRows.forEach { rowPresets ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                rowPresets.forEach { preset ->
                  val isPresetSelected = backgroundTexture == preset
                  Surface(
                    onClick = {
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      preferencesRepository.setBackgroundTexture(preset)
                    },
                    modifier = Modifier
                      .weight(1f)
                      .testTag("background_texture_option_${preset.name.lowercase()}"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isPresetSelected) {
                      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                      MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                      width = if (isPresetSelected) 2.dp else 1.dp,
                      color = if (isPresetSelected) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                      },
                    ),
                  ) {
                    Column(
                      modifier = Modifier.padding(10.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Box(
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(52.dp)
                          .clip(RoundedCornerShape(10.dp))
                          .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp),
                          ),
                      ) {
                        BackgroundTexturePreviewBox(
                          texture = preset,
                          modifier = Modifier.fillMaxSize(),
                        )

                        if (isPresetSelected) {
                          Box(
                            modifier = Modifier
                              .align(Alignment.TopEnd)
                              .padding(6.dp)
                              .size(22.dp)
                              .clip(CircleShape)
                              .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                          ) {
                            Icon(
                              imageVector = Icons.Default.Check,
                              contentDescription = "Selected ${preset.displayName}",
                              tint = MaterialTheme.colorScheme.onPrimary,
                              modifier = Modifier.size(14.dp),
                            )
                          }
                        }
                      }

                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = preset.displayName,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = if (isPresetSelected) FontWeight.Bold else FontWeight.SemiBold,
                          color = if (isPresetSelected) {
                            MaterialTheme.colorScheme.primary
                          } else {
                            MaterialTheme.colorScheme.onSurface
                          },
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        if (isPresetSelected) {
                          Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                          ) {
                            Text(
                              text = "Active",
                              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                              modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                          }
                        }
                      }

                      Text(
                        text = preset.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        minLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
                if (rowPresets.size == 1) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
private fun ActivePillBadge(label: String) {
  Surface(
    shape = CircleShape,
    color = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
    )
  }
}
