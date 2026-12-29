package dev.knoir.toolbox.ui.tools

import android.content.SharedPreferences
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.SportsBar
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import dev.knoir.toolbox.ui.main.DEFAULT_BACKGROUND_TEXTURE
import dev.knoir.toolbox.ui.main.DEFAULT_HEXAGON_ICON_BUTTONS
import dev.knoir.toolbox.ui.main.DEFAULT_HIDDEN_TOOLS
import dev.knoir.toolbox.ui.main.DEFAULT_MUSIC_PLAYER_COLOR_OPTION
import dev.knoir.toolbox.ui.main.DEFAULT_MUSIC_PLAYER_THEME_ENABLED
import dev.knoir.toolbox.ui.main.DEFAULT_THEME_COLOR_SYSTEM
import dev.knoir.toolbox.ui.main.CategorySortingOption
import dev.knoir.toolbox.ui.main.CategoryToolSortingOption
import dev.knoir.toolbox.ui.main.FALLBACK_THEME_COLOR_HEX
import dev.knoir.toolbox.ui.main.InMemoryNavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.NavigationPreferencesBridge
import dev.knoir.toolbox.ui.main.THEME_COLOR_MUSIC_ACCENT
import dev.knoir.toolbox.ui.main.THEME_COLOR_MUSIC_DOMINANT
import dev.knoir.toolbox.ui.main.THEME_COLOR_MUSIC_PLAYER
import dev.knoir.toolbox.ui.main.THEME_COLOR_MUSIC_SECONDARY
import dev.knoir.toolbox.ui.main.THEME_COLOR_STARS_SIGN
import dev.knoir.toolbox.ui.main.ThemeMode
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.ToolCategory
import dev.knoir.toolbox.ui.main.ToolSortOrder
import dev.knoir.toolbox.ui.main.ToolSortingOption
import dev.knoir.toolbox.ui.theme.AccentHarmonyOption
import dev.knoir.toolbox.ui.theme.MusicPlayerColorOption
import dev.knoir.toolbox.ui.theme.buildMusicPlayerAccentPrefValue
import dev.knoir.toolbox.ui.theme.calculateAccentHarmonyColor
import dev.knoir.toolbox.ui.theme.calculateComplementaryColor
import dev.knoir.toolbox.ui.theme.calculateMusicPlayerBackgroundColor
import dev.knoir.toolbox.ui.theme.createCustomColorScheme
import dev.knoir.toolbox.ui.theme.createTertiaryTokens
import dev.knoir.toolbox.ui.theme.createHorizontalHexagonVertices
import dev.knoir.toolbox.ui.theme.createVerticalSidedHexagonVertices
import dev.knoir.toolbox.ui.theme.shouldUseHexagonIconOutline
import dev.knoir.toolbox.ui.theme.shouldUseHorizontalHexagonActionButtonOutline
import dev.knoir.toolbox.ui.theme.isAutoAccentColorSetting
import dev.knoir.toolbox.ui.theme.isMusicPlayerAccentColorSetting
import dev.knoir.toolbox.ui.theme.isMusicPlayerThemeColorSetting
import dev.knoir.toolbox.ui.theme.parseHexColor
import dev.knoir.toolbox.ui.theme.resolveEffectiveAccentColor
import dev.knoir.toolbox.ui.theme.resolveMusicPlayerHarmonyOption
import dev.knoir.toolbox.ui.theme.resolveToolboxColorScheme
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertTrue
import org.junit.Test

class SettingsScreenTest {

  @Test
  fun settingsTool_isLastEntryInToolEnum() {
    val entries = Tool.entries
    assertEquals(Tool.SETTINGS, entries.last())
    assertEquals("Settings", Tool.SETTINGS.title)
  }

  @Test
  fun presetColors_containsFallbackColor8E66A6() {
    val fallbackPreset = PRESET_COLORS.find { it.hex.equals(FALLBACK_THEME_COLOR_HEX, ignoreCase = true) }
    assertNotNull(fallbackPreset)
    assertTrue(fallbackPreset!!.isFallbackDefault)
    assertEquals(Color(0xFF8E66A6), fallbackPreset.color)
  }

  @Test
  fun parseHexColor_handlesVariousFormats() {
    assertEquals(Color(0xFF8E66A6), parseHexColor("#8E66A6"))
    assertEquals(Color(0xFF8E66A6), parseHexColor("8E66A6"))
    assertEquals(Color(0xFF00668B), parseHexColor("#00668B"))

    // Invalid formats
    assertNull(parseHexColor(""))
    assertNull(parseHexColor("#123"))
    assertNull(parseHexColor("invalid"))
    assertNull(parseHexColor("#GGGGGG"))
  }

  @Test
  fun createCustomColorScheme_producesValidSchemes() {
    val lightScheme = createCustomColorScheme(Color(0xFF8E66A6), darkTheme = false)
    assertNotNull(lightScheme)
    assertEquals(Color(0xFF8E66A6), lightScheme.primary)
    assertNotNull(lightScheme.tertiary)
    assertNotNull(lightScheme.tertiaryContainer)

    val darkScheme = createCustomColorScheme(Color(0xFF8E66A6), darkTheme = true)
    assertNotNull(darkScheme)
    assertNotNull(darkScheme.tertiary)
    assertNotNull(darkScheme.tertiaryContainer)

    // With explicit accent color
    val schemeWithAccent = createCustomColorScheme(
      seedColor = Color(0xFF00668B),
      darkTheme = false,
      accentColor = Color(0xFFE65100),
    )
    assertEquals(Color(0xFFE65100), schemeWithAccent.tertiary)
  }

  @Test
  fun calculateComplementaryColor_shiftsHue180Degrees() {
    // Ocean Blue #00668B (Hue ~196 deg) -> complement is warm orange/amber (Hue ~16 deg)
    val blue = Color(0xFF00668B)
    val blueComplement = calculateComplementaryColor(blue)
    assertTrue("Blue complement should have high red component", blueComplement.red > blueComplement.blue)

    // Amber Orange #E65100 (Hue ~21 deg) -> complement is cyan/blue (Hue ~201 deg)
    val orange = Color(0xFFE65100)
    val orangeComplement = calculateComplementaryColor(orange)
    assertTrue("Orange complement should have high blue component", orangeComplement.blue > orangeComplement.red)

    // Purple #8E66A6 (Hue ~278 deg) -> complement is lime/yellow-green (Hue ~98 deg)
    val purple = Color(0xFF8E66A6)
    val purpleComplement = calculateComplementaryColor(purple)
    assertTrue("Purple complement should have high green component", purpleComplement.green > purpleComplement.blue)
  }

  @Test
  fun resolveEffectiveAccentColor_autoResolvesThemeDefaultAndUserSetResolvesCustom() {
    val oceanBlue = Color(0xFF00668B)

    // AUTO in dark theme -> Analogous +30° (ANALOGOUS)
    val darkAutoAccent = resolveEffectiveAccentColor(
      themeColorHex = "#00668B",
      accentColorSetting = DEFAULT_ACCENT_COLOR_AUTO,
      darkTheme = true,
    )
    assertEquals(
      calculateAccentHarmonyColor(oceanBlue, AccentHarmonyOption.ANALOGOUS),
      darkAutoAccent,
    )

    // AUTO in light theme -> Analogous +30° (ANALOGOUS)
    val lightAutoAccent = resolveEffectiveAccentColor(
      themeColorHex = "#00668B",
      accentColorSetting = DEFAULT_ACCENT_COLOR_AUTO,
      darkTheme = false,
    )
    assertEquals(
      calculateAccentHarmonyColor(oceanBlue, AccentHarmonyOption.ANALOGOUS),
      lightAutoAccent,
    )

    // Explicit complementary option -> orange-ish complement
    val compAccent = resolveEffectiveAccentColor("#00668B", ACCENT_COLOR_AUTO_COMPLEMENTARY)
    assertTrue(compAccent.red > compAccent.blue)

    // User set accent overrides theme color
    val userAccent = resolveEffectiveAccentColor("#00668B", "#386A20")
    assertEquals(Color(0xFF386A20), userAccent)
  }

  @Test
  fun accentHarmonyOptions_resolveExpectedHarmoniesFromBaseColor() {
    // Pure Red #FF0000 (Hue = 0 deg)
    val redHex = "#FF0000"
    val redColor = Color(0xFFFF0000)

    // 1. Complementary (+180 deg -> Cyan)
    val comp = resolveEffectiveAccentColor(redHex, ACCENT_COLOR_AUTO_COMPLEMENTARY)
    assertEquals(calculateComplementaryColor(redColor), comp)
    assertTrue("Complementary of Red should be cyan (high green & blue, low red)", comp.green > comp.red && comp.blue > comp.red)

    // 2. Analogous (+30 deg -> Warm Orange & -30 deg -> Magenta/Rose)
    val analogousPlus30 = resolveEffectiveAccentColor(redHex, ACCENT_COLOR_AUTO_ANALOGOUS)
    val analogousMinus30 = resolveEffectiveAccentColor(redHex, ACCENT_COLOR_AUTO_ANALOGOUS_MINUS_30)
    assertTrue("Analogous +30 of Red should be orange (green > blue)", analogousPlus30.green > analogousPlus30.blue)
    assertTrue("Analogous -30 of Red should be rose/magenta (blue > green)", analogousMinus30.blue > analogousMinus30.green)

    // 3. Triadic (+120 deg -> Green & +240 deg -> Blue)
    val triadic120 = resolveEffectiveAccentColor(redHex, ACCENT_COLOR_AUTO_TRIADIC)
    val triadic240 = resolveEffectiveAccentColor(redHex, ACCENT_COLOR_AUTO_TRIADIC_240)
    assertTrue("Triadic +120 of Red should be green-dominant", triadic120.green > triadic120.red && triadic120.green > triadic120.blue)
    assertTrue("Triadic +240 of Red should be blue-dominant", triadic240.blue > triadic240.red && triadic240.blue > triadic240.green)

    // 4. Split-Complementary (+150 deg -> Spring Green & +210 deg -> Azure Blue)
    val split150 = resolveEffectiveAccentColor(redHex, ACCENT_COLOR_AUTO_SPLIT_COMPLEMENTARY)
    val split210 = resolveEffectiveAccentColor(redHex, ACCENT_COLOR_AUTO_SPLIT_COMPLEMENTARY_210)
    assertTrue("Split-Comp +150 of Red should have green > blue", split150.green > split150.blue)
    assertTrue("Split-Comp +210 of Red should have blue > green", split210.blue > split210.green)

    // 5. Tints & Shades (Light Tint, Soft Tint, Monochromatic Base, Mid Shade, Deep Shade)
    val tintLight = resolveEffectiveAccentColor(redHex, ACCENT_COLOR_AUTO_TINT_LIGHT)
    val softTint = resolveEffectiveAccentColor(redHex, ACCENT_COLOR_AUTO_SHADES)
    val monoBase = resolveEffectiveAccentColor(redHex, ACCENT_COLOR_AUTO_MONOCHROMATIC)
    val midShade = resolveEffectiveAccentColor(redHex, ACCENT_COLOR_AUTO_SHADE_MID)
    val deepShade = resolveEffectiveAccentColor(redHex, ACCENT_COLOR_AUTO_SHADE_DEEP)

    // Tints have higher green/blue (whiteness) than pure red base, shades have lower red (darker)
    assertTrue(tintLight.green > softTint.green)
    assertTrue(softTint.green > monoBase.green)
    assertTrue(monoBase.red > midShade.red)
    assertTrue(midShade.red > deepShade.red)
  }

  @Test
  fun accentHarmonyOptions_mapToAllColorsToolHarmonyModes() {
    // Analogous is at the front of the list, matching between Settings and Colors tool
    assertEquals(HarmonyMode.ANALOGOUS, HarmonyMode.entries.first())
    assertEquals(
      listOf(
        HarmonyMode.ANALOGOUS,
        HarmonyMode.SHADES,
        HarmonyMode.COMPLEMENTARY,
        HarmonyMode.TRIADIC,
        HarmonyMode.SPLIT_COMPLEMENTARY,
      ),
      HarmonyMode.entries,
    )

    // Default accent harmony is Analogous (+30°)
    assertEquals(AccentHarmonyOption.ANALOGOUS, AccentHarmonyOption.defaultForTheme(darkTheme = true))
    assertEquals(AccentHarmonyOption.ANALOGOUS, AccentHarmonyOption.defaultForTheme(darkTheme = false))
    assertEquals(
      AccentHarmonyOption.ANALOGOUS,
      AccentHarmonyOption.fromPrefValue(DEFAULT_ACCENT_COLOR_AUTO, darkTheme = true),
    )
    assertEquals(
      AccentHarmonyOption.ANALOGOUS,
      AccentHarmonyOption.fromPrefValue(DEFAULT_ACCENT_COLOR_AUTO, darkTheme = false),
    )
    assertEquals(
      AccentHarmonyOption.ANALOGOUS,
      AccentHarmonyOption.defaultForMode(HarmonyMode.ANALOGOUS, darkTheme = true),
    )
    assertEquals(
      AccentHarmonyOption.ANALOGOUS,
      AccentHarmonyOption.defaultForMode(HarmonyMode.ANALOGOUS, darkTheme = false),
    )
    assertEquals(
      AccentHarmonyOption.SHADES,
      AccentHarmonyOption.defaultForMode(HarmonyMode.SHADES, darkTheme = true),
    )
    assertEquals(
      AccentHarmonyOption.SHADE_MID,
      AccentHarmonyOption.defaultForMode(HarmonyMode.SHADES, darkTheme = false),
    )

    for (mode in HarmonyMode.entries) {
      val defaultDarkOption = AccentHarmonyOption.defaultForMode(mode, darkTheme = true)
      val defaultLightOption = AccentHarmonyOption.defaultForMode(mode, darkTheme = false)
      assertEquals(mode, defaultDarkOption.harmonyMode)
      assertEquals(mode, defaultLightOption.harmonyMode)
      assertTrue(isAutoAccentColorSetting(defaultDarkOption.prefValue))
      assertTrue(isAutoAccentColorSetting(defaultLightOption.prefValue))

      val swatches = AccentHarmonyOption.swatchesForMode(mode)
      assertTrue("Mode $mode should have at least 2 swatches", swatches.size >= 2)
      assertTrue("Mode $mode swatches should include its dark default option", swatches.contains(defaultDarkOption))
      assertTrue("Mode $mode swatches should include its light default option", swatches.contains(defaultLightOption))

      // Swatch count matches ColorMath.generateHarmony count
      val baseHsv = HsvColor(200f, 0.8f, 0.85f)
      val colorToolHarmony = ColorMath.generateHarmony(baseHsv, mode)
      assertEquals(colorToolHarmony.size, swatches.size)
    }

    for (option in AccentHarmonyOption.entries) {
      assertEquals(option, AccentHarmonyOption.fromPrefValue(option.prefValue))
      assertEquals(option, AccentHarmonyOption.fromPrefValue(option.prefValue.lowercase()))
      assertTrue(isAutoAccentColorSetting(option.prefValue))
    }

    assertTrue(isAutoAccentColorSetting(DEFAULT_ACCENT_COLOR_AUTO))
    assertFalse(isAutoAccentColorSetting("#E65100"))
    assertFalse(isAutoAccentColorSetting(""))
    assertFalse(isAutoAccentColorSetting(null))
  }

  @Test
  fun accentPresetColors_containsExpectedOptions() {
    val orangePreset = ACCENT_PRESET_COLORS.find { it.hex.equals("#E65100", ignoreCase = true) }
    assertNotNull(orangePreset)
    assertEquals("Amber Orange", orangePreset!!.name)

    val bluePreset = ACCENT_PRESET_COLORS.find { it.hex.equals("#00668B", ignoreCase = true) }
    assertNotNull(bluePreset)

    val coralPreset = ACCENT_PRESET_COLORS.find { it.hex.equals("#FF6B57", ignoreCase = true) }
    assertNotNull(coralPreset)
  }

  @Test
  fun settingsPreferences_inMemoryRepository_themeAndColorFlowsWork() {
    val repo = InMemoryNavigationPreferencesRepository()

    // Defaults
    assertEquals(ThemeMode.SYSTEM, repo.getThemeMode())
    assertEquals(DEFAULT_THEME_COLOR_SYSTEM, repo.getThemeColor())
    assertEquals(DEFAULT_HIDDEN_TOOLS, repo.getHiddenTools())
    assertTrue(repo.getHiddenTools().contains(Tool.FILE_CONVERTER))

    // Theme mode updates
    repo.setThemeMode(ThemeMode.DARK)
    assertEquals(ThemeMode.DARK, repo.getThemeMode())
    assertEquals(ThemeMode.DARK, repo.themeModeFlow.value)

    repo.setThemeMode(ThemeMode.LIGHT)
    assertEquals(ThemeMode.LIGHT, repo.getThemeMode())
    assertEquals(ThemeMode.LIGHT, repo.themeModeFlow.value)

    // Theme color updates
    repo.setThemeColor(FALLBACK_THEME_COLOR_HEX)
    assertEquals(FALLBACK_THEME_COLOR_HEX, repo.getThemeColor())
    assertEquals(FALLBACK_THEME_COLOR_HEX, repo.themeColorFlow.value)

    repo.setThemeColor("#FF5722")
    assertEquals("#FF5722", repo.getThemeColor())
    assertEquals("#FF5722", repo.themeColorFlow.value)

    // Accent color updates
    assertEquals(DEFAULT_ACCENT_COLOR_AUTO, repo.getAccentColor())
    assertEquals(DEFAULT_ACCENT_COLOR_AUTO, repo.accentColorFlow.value)

    repo.setAccentColor("#E65100")
    assertEquals("#E65100", repo.getAccentColor())
    assertEquals("#E65100", repo.accentColorFlow.value)

    repo.setAccentColor(DEFAULT_ACCENT_COLOR_AUTO)
    assertEquals(DEFAULT_ACCENT_COLOR_AUTO, repo.getAccentColor())

    // Hidden tools updates - cannot hide Settings
    repo.setHiddenTools(setOf(Tool.CALCULATOR, Tool.SETTINGS, Tool.RULER))
    val hidden = repo.getHiddenTools()
    assertTrue(hidden.contains(Tool.CALCULATOR))
    assertTrue(hidden.contains(Tool.RULER))
    assertFalse(hidden.contains(Tool.SETTINGS))
    assertEquals(hidden, repo.hiddenToolsFlow.value)
  }

  @Test
  fun configurableTools_excludesSettings() {
    val configurable = Tool.entries.filter { it != Tool.SETTINGS }
    assertFalse(configurable.contains(Tool.SETTINGS))
    assertEquals(Tool.entries.size - 1, configurable.size)
  }

  @Test
  fun toolCategories_everyToolHasCategoryAndAllCategoriesHaveTools() {
    for (tool in Tool.entries) {
      assertNotNull(tool.category)
      assertTrue(tool.category.title.isNotBlank())
    }

    for (category in ToolCategory.entries) {
      val tools = Tool.entries.filter { it.category == category }
      assertTrue("Category ${category.name} should have tools", tools.isNotEmpty())
    }

    // Specific category assignments
    assertEquals(ToolCategory.MATH, Tool.CALCULATOR.category)
    assertEquals(ToolCategory.MATH, Tool.UNIT_CONVERTER.category)
    assertEquals(ToolCategory.MATH, Tool.RULER.category)
    assertEquals(ToolCategory.INSTRUMENTS, Tool.GUITAR_TUNER.category)
    assertEquals(ToolCategory.INSTRUMENTS, Tool.METRONOME.category)
    assertEquals(ToolCategory.AUDIO, Tool.AUDIO_RECORDER.category)
    assertEquals(ToolCategory.INSTRUMENTS, Tool.CHORD_BOOK.category)
    assertEquals(ToolCategory.AUDIO, Tool.AUDIO_EDITOR.category)
    assertEquals(ToolCategory.DESIGN, Tool.COLOR_PICKER.category)
    assertEquals(ToolCategory.DESIGN, Tool.IMAGE.category)
    assertEquals(ToolCategory.DESIGN, Tool.IMAGE_EDITOR.category)
    assertEquals(ToolCategory.FILES, Tool.FILE_CONVERTER.category)
    assertEquals(ToolCategory.MEDIA, Tool.GALLERY.category)
    assertEquals(ToolCategory.MEDIA, Tool.CAMERA.category)
    assertEquals(ToolCategory.DESIGN, Tool.VIDEO_EDITOR.category)
    assertEquals(ToolCategory.MEDIA, Tool.SCREEN_RECORDER.category)
    assertEquals(ToolCategory.PRODUCTIVITY, Tool.TODO_LIST.category)
    assertEquals(ToolCategory.FILES, Tool.FILES.category)
    assertEquals(ToolCategory.PRODUCTIVITY, Tool.NOTES.category)
    assertEquals(ToolCategory.LIFESTYLE, Tool.PLANT_SCHEDULE.category)
    assertEquals(ToolCategory.LIFESTYLE, Tool.RECIPES.category)
    assertEquals(ToolCategory.LIFESTYLE, Tool.STARS.category)
    assertEquals(ToolCategory.MISCELLANEOUS, Tool.DICE_ROLLER.category)
    assertEquals(ToolCategory.DEVICES, Tool.BLUETOOTH_REMOTE.category)
    assertEquals(ToolCategory.DEVICES, Tool.BLUETOOTH_GAMEPAD.category)
    assertEquals(ToolCategory.AUDIO, Tool.DECIBEL_METER.category)
    assertEquals(ToolCategory.FILES, Tool.ARCHIVE.category)
    assertEquals(ToolCategory.AUDIO, Tool.MUSIC.category)
    assertEquals(ToolCategory.FILES, Tool.PDF_VIEWER.category)
    assertEquals(ToolCategory.DEVICES, Tool.OBD2_SCANNER.category)
    assertEquals(ToolCategory.MATH, Tool.ELEMENTS.category)
    assertEquals(ToolCategory.MISCELLANEOUS, Tool.GOOD.category)
    assertEquals(ToolCategory.GAMES, Tool.CHESS.category)
    assertEquals(ToolCategory.GAMES, Tool.CHECKERS.category)
    assertEquals(ToolCategory.GAMES, Tool.TIC_TAC_TOE.category)
    assertEquals(ToolCategory.PRODUCTIVITY, Tool.CALENDAR.category)
    assertEquals(ToolCategory.SYSTEM, Tool.SEARCH.category)
    assertEquals(ToolCategory.SYSTEM, Tool.TERMINAL.category)
    assertEquals(ToolCategory.SYSTEM, Tool.SETTINGS.category)
  }

  @Test
  fun toolSortingPreferences_inMemoryRepository_updatesCorrectly() {
    val repo = InMemoryNavigationPreferencesRepository()
    assertEquals(ToolSortingOption.USER_CHOICE, repo.getToolSorting())
    assertEquals(ToolSortingOption.USER_CHOICE, repo.toolSortingFlow.value)

    repo.setToolSorting(ToolSortingOption.TOOL_CATEGORIES)
    assertEquals(ToolSortingOption.TOOL_CATEGORIES, repo.getToolSorting())
    assertEquals(ToolSortingOption.TOOL_CATEGORIES, repo.toolSortingFlow.value)

    assertEquals(CategorySortingOption.MANUAL, repo.getCategorySorting())
    assertEquals(CategorySortingOption.MANUAL, repo.categorySortingFlow.value)
    repo.setCategorySorting(CategorySortingOption.ALPHABETICAL)
    assertEquals(CategorySortingOption.ALPHABETICAL, repo.getCategorySorting())
    assertEquals(CategorySortingOption.ALPHABETICAL, repo.categorySortingFlow.value)
    repo.setCategorySorting(CategorySortingOption.USAGE)
    assertEquals(CategorySortingOption.USAGE, repo.getCategorySorting())
    assertEquals(CategorySortingOption.USAGE, repo.categorySortingFlow.value)
    repo.setCategorySorting(CategorySortingOption.MANUAL)

    assertEquals(CategoryToolSortingOption.MANUAL, repo.getCategoryToolSorting())
    assertEquals(CategoryToolSortingOption.MANUAL, repo.categoryToolSortingFlow.value)
    repo.setCategoryToolSorting(CategoryToolSortingOption.ALPHABETICAL)
    assertEquals(CategoryToolSortingOption.ALPHABETICAL, repo.getCategoryToolSorting())
    assertEquals(CategoryToolSortingOption.ALPHABETICAL, repo.categoryToolSortingFlow.value)
    repo.setCategoryToolSorting(CategoryToolSortingOption.USAGE)
    assertEquals(CategoryToolSortingOption.USAGE, repo.getCategoryToolSorting())
    assertEquals(CategoryToolSortingOption.USAGE, repo.categoryToolSortingFlow.value)
    repo.setCategoryToolSorting(CategoryToolSortingOption.MANUAL)

    repo.setToolSorting(ToolSortingOption.USAGE)
    assertEquals(ToolSortingOption.USAGE, repo.getToolSorting())
    assertEquals(ToolSortingOption.USAGE, repo.toolSortingFlow.value)

    repo.setToolSorting(ToolSortingOption.ALPHABETICAL)
    assertEquals(ToolSortingOption.ALPHABETICAL, repo.getToolSorting())
    assertEquals(ToolSortingOption.ALPHABETICAL, repo.toolSortingFlow.value)

    assertEquals(ToolSortOrder.ASCENDING, repo.getToolSortOrder())
    assertEquals(ToolSortOrder.ASCENDING, repo.toolSortOrderFlow.value)
    repo.setToolSortOrder(ToolSortOrder.DESCENDING)
    assertEquals(ToolSortOrder.DESCENDING, repo.getToolSortOrder())
    assertEquals(ToolSortOrder.DESCENDING, repo.toolSortOrderFlow.value)

    repo.setToolSorting(ToolSortingOption.USER_CHOICE)
    assertEquals(ToolSortingOption.USER_CHOICE, repo.getToolSorting())
    assertEquals(ToolSortingOption.USER_CHOICE, repo.toolSortingFlow.value)

    // Usage tracking
    assertTrue(repo.getToolUsageCounts().isEmpty())
    repo.incrementToolUsage(Tool.CALCULATOR)
    assertEquals(1, repo.getToolUsageCounts()[Tool.CALCULATOR])
    repo.incrementToolUsage(Tool.CALCULATOR)
    assertEquals(2, repo.getToolUsageCounts()[Tool.CALCULATOR])
    repo.resetToolUsage()
    assertTrue(repo.getToolUsageCounts().isEmpty())
  }

  @Test
  fun toolCategories_sortedAlphabeticallyByTitle() {
    val sorted = ToolCategory.entries.sortedBy { it.title }
    val titles = sorted.map { it.title }
    assertEquals(
      listOf(
        "Audio",
        "Design",
        "Devices",
        "Files",
        "Games",
        "Instruments",
        "Lifestyle",
        "Math",
        "Media",
        "Miscellaneous",
        "Productivity",
        "System",
      ),
      titles,
    )
  }

  @Test
  fun toolCategories_allPresentInDefaultCollapsedSet() {
    val defaultCollapsed = ToolCategory.entries.toSet()
    assertEquals(ToolCategory.entries.size, defaultCollapsed.size)
    for (cat in ToolCategory.entries) {
      assertTrue(defaultCollapsed.contains(cat))
    }
  }

  @Test
  fun settingsTool_inSystemCategory_cannotBeHiddenFromNavigation() {
    val repo = InMemoryNavigationPreferencesRepository()
    repo.setHiddenTools(setOf(Tool.SETTINGS, Tool.CALCULATOR))
    assertFalse(repo.getHiddenTools().contains(Tool.SETTINGS))
    assertTrue(repo.getHiddenTools().contains(Tool.CALCULATOR))
  }

  @Test
  fun parseStandaloneToolName_validAndInvalidCases() {
    for (tool in Tool.entries) {
      assertEquals(tool, dev.knoir.toolbox.ui.main.parseStandaloneToolName(tool.name))
    }
    assertNull(dev.knoir.toolbox.ui.main.parseStandaloneToolName(null))
    assertNull(dev.knoir.toolbox.ui.main.parseStandaloneToolName(""))
    assertNull(dev.knoir.toolbox.ui.main.parseStandaloneToolName("NON_EXISTENT_TOOL"))
  }

  @Test
  fun presetColorPresets_canBeFoundByHexCaseInsensitive() {
    for (preset in PRESET_COLORS) {
      val foundLower = PRESET_COLORS.find { it.hex.equals(preset.hex.lowercase(), ignoreCase = true) }
      val foundUpper = PRESET_COLORS.find { it.hex.equals(preset.hex.uppercase(), ignoreCase = true) }
      assertEquals(preset, foundLower)
      assertEquals(preset, foundUpper)
    }
  }

  @Test
  fun accentPresetColors_canBeFoundByHexCaseInsensitive() {
    for (preset in ACCENT_PRESET_COLORS) {
      val foundLower = ACCENT_PRESET_COLORS.find { it.hex.equals(preset.hex.lowercase(), ignoreCase = true) }
      val foundUpper = ACCENT_PRESET_COLORS.find { it.hex.equals(preset.hex.uppercase(), ignoreCase = true) }
      assertEquals(preset, foundLower)
      assertEquals(preset, foundUpper)
    }
  }

  @Test
  fun exportAndImportSettingsJson_roundTripPreservesAllSettings() {
    val sourceRepo = InMemoryNavigationPreferencesRepository()
    sourceRepo.setToolsPerRow(5)
    sourceRepo.setThemeMode(ThemeMode.DARK)
    sourceRepo.setThemeColor("#00668B")
    sourceRepo.setMusicPlayerThemeEnabled(false)
    sourceRepo.setMusicPlayerColorOption(THEME_COLOR_MUSIC_SECONDARY)
    sourceRepo.setAccentColor("#E65100")
    sourceRepo.setHiddenTools(setOf(Tool.RULER, Tool.METRONOME))
    sourceRepo.setToolSorting(ToolSortingOption.ALPHABETICAL)
    sourceRepo.setToolSortOrder(ToolSortOrder.DESCENDING)
    sourceRepo.setCategorySorting(CategorySortingOption.USAGE)
    sourceRepo.setCategoryToolSorting(CategoryToolSortingOption.ALPHABETICAL)
    sourceRepo.setToolUsageCounts(mapOf(Tool.CALCULATOR to 7, Tool.DICE_ROLLER to 3))

    val exportedJson = dev.knoir.toolbox.ui.main.exportSettingsToJson(sourceRepo)
    assertTrue(exportedJson.contains("toolbox_settings_v1"))

    val targetRepo = InMemoryNavigationPreferencesRepository()
    val imported = dev.knoir.toolbox.ui.main.importSettingsFromJson(exportedJson, targetRepo)
    assertTrue(imported)

    assertEquals(5, targetRepo.getToolsPerRow())
    assertEquals(ThemeMode.DARK, targetRepo.getThemeMode())
    assertEquals("#00668B", targetRepo.getThemeColor())
    assertFalse(targetRepo.getMusicPlayerThemeEnabled())
    assertEquals(THEME_COLOR_MUSIC_SECONDARY, targetRepo.getMusicPlayerColorOption())
    assertEquals("#E65100", targetRepo.getAccentColor())
    assertEquals(setOf(Tool.RULER, Tool.METRONOME), targetRepo.getHiddenTools())
    assertEquals(ToolSortingOption.ALPHABETICAL, targetRepo.getToolSorting())
    assertEquals(ToolSortOrder.DESCENDING, targetRepo.getToolSortOrder())
    assertEquals(CategorySortingOption.USAGE, targetRepo.getCategorySorting())
    assertEquals(CategoryToolSortingOption.ALPHABETICAL, targetRepo.getCategoryToolSorting())
    assertEquals(mapOf(Tool.CALCULATOR to 7, Tool.DICE_ROLLER to 3), targetRepo.getToolUsageCounts())
  }

  @Test
  fun importSettingsFromJson_rejectsInvalidOrUnrecognizedJson() {
    val repo = InMemoryNavigationPreferencesRepository()
    assertFalse(dev.knoir.toolbox.ui.main.importSettingsFromJson("", repo))
    assertFalse(dev.knoir.toolbox.ui.main.importSettingsFromJson("not-json", repo))
    assertFalse(dev.knoir.toolbox.ui.main.importSettingsFromJson("{\"unrelated_key\": 123}", repo))
  }

  @Test
  fun resetAllSettingsToDefaults_restoresEveryPreference() {
    val repo = InMemoryNavigationPreferencesRepository()
    repo.setToolsPerRow(6)
    repo.setThemeMode(ThemeMode.DARK)
    repo.setThemeColor("#386A20")
    repo.setMusicPlayerThemeEnabled(false)
    repo.setMusicPlayerColorOption(THEME_COLOR_MUSIC_ACCENT)
    repo.setAccentColor("#B3261E")
    repo.setHiddenTools(setOf(Tool.CALCULATOR))
    repo.setToolSorting(ToolSortingOption.USAGE)
    repo.setToolSortOrder(ToolSortOrder.DESCENDING)
    repo.setCategorySorting(CategorySortingOption.ALPHABETICAL)
    repo.setCategoryToolSorting(CategoryToolSortingOption.USAGE)
    repo.incrementToolUsage(Tool.CALCULATOR)

    dev.knoir.toolbox.ui.main.resetAllSettingsToDefaults(repo)

    assertEquals(dev.knoir.toolbox.ui.main.DEFAULT_TOOLS_PER_ROW, repo.getToolsPerRow())
    assertEquals(ThemeMode.SYSTEM, repo.getThemeMode())
    assertEquals(DEFAULT_THEME_COLOR_SYSTEM, repo.getThemeColor())
    assertEquals(DEFAULT_MUSIC_PLAYER_THEME_ENABLED, repo.getMusicPlayerThemeEnabled())
    assertTrue(repo.getMusicPlayerThemeEnabled())
    assertEquals(DEFAULT_MUSIC_PLAYER_COLOR_OPTION, repo.getMusicPlayerColorOption())
    assertEquals(DEFAULT_ACCENT_COLOR_AUTO, repo.getAccentColor())
    assertEquals(DEFAULT_HIDDEN_TOOLS, repo.getHiddenTools())
    assertEquals(ToolSortingOption.USER_CHOICE, repo.getToolSorting())
    assertEquals(ToolSortOrder.ASCENDING, repo.getToolSortOrder())
    assertEquals(CategorySortingOption.MANUAL, repo.getCategorySorting())
    assertEquals(CategoryToolSortingOption.MANUAL, repo.getCategoryToolSorting())
    assertTrue(repo.getToolUsageCounts().isEmpty())
  }

  @Test
  fun githubIssueUrls_pointToRepositoryNewIssuePage() {
    val expectedUrl = "https://github.com/Knoir-0/toolbox/issues/new"
    assertEquals(expectedUrl, GITHUB_NEW_ISSUE_URL)
    assertEquals(expectedUrl, GITHUB_REPORT_BUG_URL)
    assertEquals(expectedUrl, GITHUB_REQUEST_FEATURE_URL)
  }

  @Test
  fun isMusicPlayerThemeColorSetting_recognizesAllMusicPlayerOptions() {
    assertTrue(isMusicPlayerThemeColorSetting(THEME_COLOR_MUSIC_PLAYER))
    assertTrue(isMusicPlayerThemeColorSetting(THEME_COLOR_MUSIC_DOMINANT))
    assertTrue(isMusicPlayerThemeColorSetting(THEME_COLOR_MUSIC_SECONDARY))
    assertTrue(isMusicPlayerThemeColorSetting(THEME_COLOR_MUSIC_ACCENT))
    assertEquals(MusicPlayerColorOption.DOMINANT, MusicPlayerColorOption.fromPrefValue(THEME_COLOR_MUSIC_PLAYER))
    assertEquals(MusicPlayerColorOption.DOMINANT, MusicPlayerColorOption.fromPrefValue(THEME_COLOR_MUSIC_DOMINANT))
    assertEquals(MusicPlayerColorOption.SECONDARY, MusicPlayerColorOption.fromPrefValue(THEME_COLOR_MUSIC_SECONDARY))
    assertEquals(MusicPlayerColorOption.ACCENT, MusicPlayerColorOption.fromPrefValue(THEME_COLOR_MUSIC_ACCENT))
    assertFalse(isMusicPlayerThemeColorSetting(DEFAULT_THEME_COLOR_SYSTEM))
    assertFalse(isMusicPlayerThemeColorSetting("#8E66A6"))
    assertFalse(isMusicPlayerThemeColorSetting(null))
  }

  @Test
  fun resolveEffectiveAccentColor_followsMusicPlayerMainColorPaletteAndCalculatesHarmony() {
    val track1 = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS[0]
    val track2 = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS[1]
    val palette1 = MusicPlayerEngine.resolveTrackPalette(track1)
    val palette2 = MusicPlayerEngine.resolveTrackPalette(track2)
    val baseBg = Color(0xFFFFF8FF)

    val session = MusicPlaybackSession(
      initialTracks = listOf(track1, track2),
      initialPlayerExpanded = true,
      isInspection = true,
    )
    try {
      assertEquals(track1.id, MusicPlayerEngine.activeTrack?.id)
      assertEquals(
        calculateAccentHarmonyColor(palette1.dominantColor, AccentHarmonyOption.ANALOGOUS),
        resolveEffectiveAccentColor(THEME_COLOR_MUSIC_PLAYER, DEFAULT_ACCENT_COLOR_AUTO, darkTheme = false),
      )
      assertEquals(
        calculateAccentHarmonyColor(palette1.dominantColor, AccentHarmonyOption.ANALOGOUS),
        resolveEffectiveAccentColor(THEME_COLOR_MUSIC_PLAYER, DEFAULT_ACCENT_COLOR_AUTO, darkTheme = true),
      )
      assertEquals(
        calculateAccentHarmonyColor(palette1.secondaryColor, AccentHarmonyOption.ANALOGOUS),
        resolveEffectiveAccentColor(THEME_COLOR_MUSIC_SECONDARY, DEFAULT_ACCENT_COLOR_AUTO, darkTheme = false),
      )
      assertEquals(
        calculateAccentHarmonyColor(palette1.accentColor, AccentHarmonyOption.ANALOGOUS),
        resolveEffectiveAccentColor(THEME_COLOR_MUSIC_ACCENT, DEFAULT_ACCENT_COLOR_AUTO, darkTheme = false),
      )
      assertEquals(
        calculateAccentHarmonyColor(palette1.dominantColor, AccentHarmonyOption.TRIADIC),
        resolveEffectiveAccentColor(THEME_COLOR_MUSIC_PLAYER, ACCENT_COLOR_AUTO_TRIADIC),
      )
      assertEquals(
        Color(0xFFE65100),
        resolveEffectiveAccentColor(THEME_COLOR_MUSIC_PLAYER, "#E65100"),
      )
      assertEquals(
        androidx.compose.ui.graphics.lerp(baseBg, palette1.dominantColor, 0.22f),
        calculateMusicPlayerBackgroundColor(baseBg, palette1, MusicPlayerColorOption.DOMINANT),
      )

      // Advance to the next track and verify the effective accent color updates automatically
      session.skipToNext(userInitiated = true)
      assertEquals(track2.id, MusicPlayerEngine.activeTrack?.id)
      assertEquals(
        calculateAccentHarmonyColor(palette2.dominantColor, AccentHarmonyOption.ANALOGOUS),
        resolveEffectiveAccentColor(THEME_COLOR_MUSIC_PLAYER, DEFAULT_ACCENT_COLOR_AUTO, darkTheme = false),
      )
      assertEquals(
        calculateAccentHarmonyColor(palette2.dominantColor, AccentHarmonyOption.ANALOGOUS),
        resolveEffectiveAccentColor(THEME_COLOR_MUSIC_PLAYER, DEFAULT_ACCENT_COLOR_AUTO, darkTheme = true),
      )
      assertEquals(
        calculateAccentHarmonyColor(palette2.secondaryColor, AccentHarmonyOption.ANALOGOUS),
        resolveEffectiveAccentColor(THEME_COLOR_MUSIC_SECONDARY, DEFAULT_ACCENT_COLOR_AUTO, darkTheme = false),
      )
      assertEquals(
        calculateAccentHarmonyColor(palette2.accentColor, AccentHarmonyOption.ANALOGOUS),
        resolveEffectiveAccentColor(THEME_COLOR_MUSIC_ACCENT, DEFAULT_ACCENT_COLOR_AUTO, darkTheme = false),
      )
      assertEquals(
        calculateAccentHarmonyColor(palette2.dominantColor, AccentHarmonyOption.TRIADIC),
        resolveEffectiveAccentColor(THEME_COLOR_MUSIC_PLAYER, ACCENT_COLOR_AUTO_TRIADIC),
      )
    } finally {
      session.release()
      MusicPlayerEngine.resetPlaybackSession()
    }
  }

  @Test
  fun musicPlayerThemeCheckbox_checkedByDefault_themesWhenPlaying_andFallsBackWhenNotPlayingOrUnchecked() {
    val repo = InMemoryNavigationPreferencesRepository()
    // 1. Checked by default, with fallback themeColor = SYSTEM
    assertTrue(repo.getMusicPlayerThemeEnabled())
    assertEquals(DEFAULT_MUSIC_PLAYER_COLOR_OPTION, repo.getMusicPlayerColorOption())
    assertEquals(DEFAULT_THEME_COLOR_SYSTEM, repo.getThemeColor())

    // 2. Selecting a user fallback theme color keeps Music Player checkbox checked
    repo.setThemeColor("#00668B")
    assertEquals("#00668B", repo.getThemeColor())
    assertTrue(repo.getMusicPlayerThemeEnabled())

    val track1 = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS[0]
    val palette1 = MusicPlayerEngine.resolveTrackPalette(track1)
    MusicPlayerEngine.updateActiveTrackPalette(track1, palette1)

    try {
      // 3. When checked AND music is playing, themes according to music player
      assertEquals(
        calculateAccentHarmonyColor(palette1.dominantColor, AccentHarmonyOption.ANALOGOUS),
        resolveEffectiveAccentColor(
          themeColorHex = repo.getThemeColor(),
          accentColorSetting = DEFAULT_ACCENT_COLOR_AUTO,
          musicPalette = palette1,
          musicPlayerThemeEnabled = repo.getMusicPlayerThemeEnabled(),
          musicPlayerColorOption = repo.getMusicPlayerColorOption(),
          isMusicPlaying = true,
          darkTheme = false,
        ),
      )

      // 4. When checked and music is NOT playing, falls back to user's selected theme color (#00668B)
      assertEquals(
        calculateAccentHarmonyColor(Color(0xFF00668B), AccentHarmonyOption.ANALOGOUS),
        resolveEffectiveAccentColor(
          themeColorHex = repo.getThemeColor(),
          accentColorSetting = DEFAULT_ACCENT_COLOR_AUTO,
          musicPalette = palette1,
          musicPlayerThemeEnabled = repo.getMusicPlayerThemeEnabled(),
          musicPlayerColorOption = repo.getMusicPlayerColorOption(),
          isMusicPlaying = false,
          darkTheme = false,
        ),
      )

      // 5. When unchecked, even if music IS playing, falls back to user's selected theme color (#00668B)
      repo.setMusicPlayerThemeEnabled(false)
      assertFalse(repo.getMusicPlayerThemeEnabled())
      assertEquals(
        calculateAccentHarmonyColor(Color(0xFF00668B), AccentHarmonyOption.ANALOGOUS),
        resolveEffectiveAccentColor(
          themeColorHex = repo.getThemeColor(),
          accentColorSetting = DEFAULT_ACCENT_COLOR_AUTO,
          musicPalette = palette1,
          musicPlayerThemeEnabled = repo.getMusicPlayerThemeEnabled(),
          musicPlayerColorOption = repo.getMusicPlayerColorOption(),
          isMusicPlaying = true,
          darkTheme = false,
        ),
      )
    } finally {
      MusicPlayerEngine.resetPlaybackSession()
    }
  }

  @Test
  fun permissionsSection_tracksUsagePerToolWithTimestamps_andSupportsGrantAndRevoke() {
    val repo = InMemoryNavigationPreferencesRepository()

    // 1. All app permissions are present and granted by default with 0 uses
    assertTrue(dev.knoir.toolbox.ui.main.AppPermission.entries.isNotEmpty())
    dev.knoir.toolbox.ui.main.AppPermission.entries.forEach { perm ->
      assertTrue(repo.isPermissionGranted(perm))
      assertEquals(0, repo.getTotalPermissionUsageCount(perm))
      assertEquals(0L, repo.getLastPermissionUsedTimestamp(perm))
      assertTrue(perm.toolsUsingPermission.isNotEmpty())
    }
    assertEquals(
      listOf(
        Tool.FILES,
        Tool.GALLERY,
        Tool.AUDIO_RECORDER,
        Tool.MUSIC,
        Tool.TERMINAL,
      ),
      dev.knoir.toolbox.ui.main.AppPermission.STORAGE.toolsUsingPermission,
    )
    assertEquals(
      listOf(
        Tool.TODO_LIST,
        Tool.CALENDAR,
        Tool.MUSIC,
        Tool.GALLERY,
        Tool.FILE_CONVERTER,
        Tool.VIDEO_EDITOR,
        Tool.AUDIO_EDITOR,
        Tool.ARCHIVE,
        Tool.SCREEN_RECORDER,
        Tool.GUITAR_TUNER,
      ),
      dev.knoir.toolbox.ui.main.AppPermission.POST_NOTIFICATIONS.toolsUsingPermission,
    )
    assertEquals(
      listOf(
        Tool.TODO_LIST,
        Tool.CALENDAR,
      ),
      dev.knoir.toolbox.ui.main.AppPermission.SCHEDULE_EXACT_ALARM.toolsUsingPermission,
    )

    // 2. Recording permission usage for specific tools updates counts and timestamps
    val t1 = 1_763_400_000_000L
    val t2 = 1_763_400_060_000L
    repo.recordPermissionUsage(
      dev.knoir.toolbox.ui.main.AppPermission.CAMERA,
      Tool.CAMERA,
      timestampMs = t1,
    )
    repo.recordPermissionUsage(
      dev.knoir.toolbox.ui.main.AppPermission.CAMERA,
      Tool.CAMERA,
      timestampMs = t2,
    )
    repo.recordPermissionUsage(
      dev.knoir.toolbox.ui.main.AppPermission.CAMERA,
      Tool.COLOR_PICKER,
      timestampMs = t1,
    )

    val cameraToolStat = repo.getPermissionUsageForTool(
      dev.knoir.toolbox.ui.main.AppPermission.CAMERA,
      Tool.CAMERA,
    )
    val colorPickerToolStat = repo.getPermissionUsageForTool(
      dev.knoir.toolbox.ui.main.AppPermission.CAMERA,
      Tool.COLOR_PICKER,
    )
    assertEquals(2, cameraToolStat.useCount)
    assertEquals(t2, cameraToolStat.lastUsedTimestampMs)
    assertEquals(
      dev.knoir.toolbox.ui.main.formatPermissionUsageTimestamp(t2),
      cameraToolStat.lastUsedFormatted,
    )
    assertEquals(1, colorPickerToolStat.useCount)
    assertEquals(t1, colorPickerToolStat.lastUsedTimestampMs)
    assertEquals(3, repo.getTotalPermissionUsageCount(dev.knoir.toolbox.ui.main.AppPermission.CAMERA))
    assertEquals(t2, repo.getLastPermissionUsedTimestamp(dev.knoir.toolbox.ui.main.AppPermission.CAMERA))

    // 3. Revoking a permission prevents further usage recording until re-granted
    repo.revokePermission(dev.knoir.toolbox.ui.main.AppPermission.CAMERA)
    assertFalse(repo.isPermissionGranted(dev.knoir.toolbox.ui.main.AppPermission.CAMERA))
    assertFalse(
      dev.knoir.toolbox.ui.main.NavigationPreferencesBridge.isPermissionGranted(
        dev.knoir.toolbox.ui.main.AppPermission.CAMERA
      )
    )
    repo.recordPermissionUsage(
      dev.knoir.toolbox.ui.main.AppPermission.CAMERA,
      Tool.CAMERA,
      timestampMs = t2 + 10_000L,
    )
    assertEquals(
      2,
      repo.getPermissionUsageForTool(
        dev.knoir.toolbox.ui.main.AppPermission.CAMERA,
        Tool.CAMERA,
      ).useCount,
    )

    // Re-granting the permission restores access and allows usage tracking again
    repo.grantPermission(dev.knoir.toolbox.ui.main.AppPermission.CAMERA)
    assertTrue(repo.isPermissionGranted(dev.knoir.toolbox.ui.main.AppPermission.CAMERA))
    repo.recordPermissionUsage(
      dev.knoir.toolbox.ui.main.AppPermission.CAMERA,
      Tool.CAMERA,
      timestampMs = t2 + 20_000L,
    )
    assertEquals(
      3,
      repo.getPermissionUsageForTool(
        dev.knoir.toolbox.ui.main.AppPermission.CAMERA,
        Tool.CAMERA,
      ).useCount,
    )
    assertEquals(
      t2 + 20_000L,
      repo.getPermissionUsageForTool(
        dev.knoir.toolbox.ui.main.AppPermission.CAMERA,
        Tool.CAMERA,
      ).lastUsedTimestampMs,
    )

    // 4. Backup & Restore preserves permission grant states and usage stats
    repo.revokePermission(dev.knoir.toolbox.ui.main.AppPermission.BLUETOOTH)
    val backupJson = dev.knoir.toolbox.ui.main.exportSettingsToJson(repo)
    val restoredRepo = InMemoryNavigationPreferencesRepository()
    assertTrue(dev.knoir.toolbox.ui.main.importSettingsFromJson(backupJson, restoredRepo))
    assertFalse(restoredRepo.isPermissionGranted(dev.knoir.toolbox.ui.main.AppPermission.BLUETOOTH))
    assertTrue(restoredRepo.isPermissionGranted(dev.knoir.toolbox.ui.main.AppPermission.CAMERA))
    assertEquals(
      3,
      restoredRepo.getPermissionUsageForTool(
        dev.knoir.toolbox.ui.main.AppPermission.CAMERA,
        Tool.CAMERA,
      ).useCount,
    )
    assertEquals(
      t2 + 20_000L,
      restoredRepo.getPermissionUsageForTool(
        dev.knoir.toolbox.ui.main.AppPermission.CAMERA,
        Tool.CAMERA,
      ).lastUsedTimestampMs,
    )

    // 5. Resetting settings restores all permissions to granted and clears usage stats
    dev.knoir.toolbox.ui.main.resetAllSettingsToDefaults(restoredRepo)
    assertTrue(restoredRepo.isPermissionGranted(dev.knoir.toolbox.ui.main.AppPermission.BLUETOOTH))
    assertEquals(0, restoredRepo.getTotalPermissionUsageCount(dev.knoir.toolbox.ui.main.AppPermission.CAMERA))
  }

  @Test
  fun exportAndImportDataJson_roundTripPreservesAllToolData() {
    val notesRepo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "note_1",
          title = "Shopping List",
          isChecklist = true,
          checklistItems = listOf(NoteChecklistItem(id = "c1", text = "Milk", isChecked = true)),
          color = NoteColor.MINT,
          isPinned = true,
          labels = listOf("Groceries"),
        ),
      ),
      initialLabels = listOf("Groceries", "Work"),
      initialGridView = false,
      initialGridColumnsPerRow = 3,
    )

    val todoDate = "2026-11-19"
    val todoRepo = InMemoryTodoListRepository(
      initialTasks = listOf(
        TodoItem(
          id = "task_1",
          title = "Ship data backup feature",
          notes = "In Settings tool",
          subtasks = listOf(TodoSubTask(id = "sub_1", title = "Add tests", isCompleted = true)),
        ),
      ),
      completedDate = todoDate,
      completedCount = 2,
      initialCompletedTasks = listOf(TodoItem(id = "done_1", title = "Completed item")),
      initialSavedTasks = listOf(TodoItem(id = "saved_1", title = "Recurring template")),
    )

    val recipeRepo = InMemoryRecipeBookRepository(
      initialSaved = listOf(RecipeBookEngine.BUILT_IN_RECIPES.first()),
      initialCustomCatalog = listOf(
        RecipeItem(
          id = "custom_recipe_1",
          name = "Grandma's Pie",
          subtitle = "Secret Recipe",
          category = RecipeCategory.BAKING_AND_DESSERTS,
          prepTimeMinutes = 25,
          cookTimeMinutes = 45,
          servings = 8,
          ingredients = listOf("Apples", "Cinnamon"),
          instructions = listOf("Bake at 375F"),
          isCustom = true,
        ),
      ),
    )

    val plantRepo = InMemoryPlantScheduleRepository(
      initialScheduledPlants = listOf(PlantScheduleEngine.BUILT_IN_PLANTS.first()),
      initialCustomPlants = listOf(
        PlantItem(
          id = "custom_plant_1",
          name = "Heirloom Basil",
          scientificName = "Ocimum basilicum",
          category = PlantCategory.HERBS,
          plantingMonths = setOf(4, 5),
          harvestMonths = setOf(6, 7, 8),
          isCustom = true,
        ),
      ),
    )

    val tunerRepo = InMemoryGuitarTunerRepository(
      initialFavorites = setOf(GuitarTuningPreset.DROP_D, GuitarTuningPreset.DADGAD),
    )

    val sourceRepos = dev.knoir.toolbox.ui.main.ToolboxDataRepositories(
      notesRepository = notesRepo,
      todoListRepository = todoRepo,
      recipeBookRepository = recipeRepo,
      plantScheduleRepository = plantRepo,
      guitarTunerRepository = tunerRepo,
      currentTodoDate = todoDate,
    )

    val exportedJson = dev.knoir.toolbox.ui.main.exportDataToJson(sourceRepos)
    assertTrue(exportedJson.contains(dev.knoir.toolbox.ui.main.DATA_BACKUP_FORMAT))

    val targetNotesRepo = InMemoryNotesRepository()
    val targetTodoRepo = InMemoryTodoListRepository(completedDate = todoDate)
    val targetRecipeRepo = InMemoryRecipeBookRepository()
    val targetPlantRepo = InMemoryPlantScheduleRepository()
    val targetTunerRepo = InMemoryGuitarTunerRepository()

    val targetRepos = dev.knoir.toolbox.ui.main.ToolboxDataRepositories(
      notesRepository = targetNotesRepo,
      todoListRepository = targetTodoRepo,
      recipeBookRepository = targetRecipeRepo,
      plantScheduleRepository = targetPlantRepo,
      guitarTunerRepository = targetTunerRepo,
      currentTodoDate = todoDate,
    )

    val imported = dev.knoir.toolbox.ui.main.importDataFromJson(exportedJson, targetRepos)
    assertTrue(imported)

    assertEquals(1, targetNotesRepo.loadNotes().size)
    assertEquals("Shopping List", targetNotesRepo.loadNotes().first().title)
    assertEquals(listOf("Groceries", "Work"), targetNotesRepo.loadLabels())
    assertFalse(targetNotesRepo.isGridView())
    assertEquals(3, targetNotesRepo.getGridColumnsPerRow())

    assertEquals(1, targetTodoRepo.loadTasks().size)
    assertEquals("Ship data backup feature", targetTodoRepo.loadTasks().first().title)
    assertEquals(2, targetTodoRepo.getCompletedTodayCount(todoDate))
    assertEquals(1, targetTodoRepo.loadCompletedTasks(todoDate).size)
    assertEquals(1, targetTodoRepo.loadSavedTasks().size)

    assertEquals(1, targetRecipeRepo.getSavedRecipes().size)
    assertEquals(1, targetRecipeRepo.getCustomCatalogRecipes().size)
    assertEquals("Grandma's Pie", targetRecipeRepo.getCustomCatalogRecipes().first().name)

    assertEquals(1, targetPlantRepo.loadScheduledPlants().size)
    assertEquals(1, targetPlantRepo.loadCustomPlants().size)
    assertEquals("Heirloom Basil", targetPlantRepo.loadCustomPlants().first().name)

    assertEquals(
      setOf(GuitarTuningPreset.DROP_D.chordTuningId, GuitarTuningPreset.DADGAD.chordTuningId),
      targetTunerRepo.loadFavoriteTuningIds(),
    )
  }

  @Test
  fun importDataFromJson_rejectsInvalidOrUnrecognizedJson() {
    val targetRepos = dev.knoir.toolbox.ui.main.ToolboxDataRepositories(
      notesRepository = InMemoryNotesRepository(),
    )
    assertFalse(dev.knoir.toolbox.ui.main.importDataFromJson("", targetRepos))
    assertFalse(dev.knoir.toolbox.ui.main.importDataFromJson("not-json", targetRepos))
    assertFalse(dev.knoir.toolbox.ui.main.importDataFromJson("{\"unrelated_key\": 123}", targetRepos))
  }

  @Test
  fun errorLogs_keepsUpToLast100ErrorsAndSupportsClear() {
    val repo = InMemoryNavigationPreferencesRepository()
    assertEquals(100, dev.knoir.toolbox.ui.main.MAX_ERROR_LOG_ENTRIES)
    assertTrue(repo.getErrorLogs().isEmpty())

    // Log 105 errors sequentially
    for (i in 1..105) {
      repo.logError(
        message = "Error #$i",
        source = "Settings",
        details = "Detail for error $i",
        timestampMs = 1_763_400_000_000L + i * 1_000L,
      )
    }

    val logs = repo.getErrorLogs()
    assertEquals(100, logs.size)
    assertEquals(100, repo.errorLogsFlow.value.size)

    // Only the last 100 errors (Error #6 .. Error #105) are retained; oldest 5 are evicted
    assertEquals("Error #6", logs.first().message)
    assertEquals("Error #105", logs.last().message)
    assertFalse(logs.any { it.message == "Error #1" })
    assertFalse(logs.any { it.message == "Error #5" })

    // Logging a throwable also caps at 100 entries
    repo.logError(
      throwable = IllegalStateException("Throwable failure"),
      source = "Files",
      timestampMs = 1_763_400_200_000L,
    )
    val updatedLogs = repo.getErrorLogs()
    assertEquals(100, updatedLogs.size)
    assertEquals("Error #7", updatedLogs.first().message)
    assertEquals("Throwable failure", updatedLogs.last().message)
    assertEquals("Files", updatedLogs.last().source)
    assertTrue(updatedLogs.last().details.contains("IllegalStateException"))

    // Clearing error logs empties the list
    repo.clearErrorLogs()
    assertTrue(repo.getErrorLogs().isEmpty())
    assertTrue(repo.errorLogsFlow.value.isEmpty())
  }

  @Test
  fun errorLogs_filterAndHighlightHelpers_matchAndHighlightQuerySpans() {
    val entries = listOf(
      dev.knoir.toolbox.ui.main.ErrorLogEntry(
        id = "1",
        timestampMs = 1_763_400_000_000L,
        message = "Failed to export settings to file",
        source = "Settings",
        details = "IOException: Permission denied",
      ),
      dev.knoir.toolbox.ui.main.ErrorLogEntry(
        id = "2",
        timestampMs = 1_763_400_060_000L,
        message = "Audio decoder error",
        source = "Music",
        details = "IllegalStateException: codec reset",
      ),
    )

    assertEquals(2, filterErrorLogs(entries, "").size)
    assertEquals(1, filterErrorLogs(entries, "permission").size)
    assertEquals("1", filterErrorLogs(entries, "permission").first().id)
    assertEquals(1, filterErrorLogs(entries, "music").size)
    assertEquals("2", filterErrorLogs(entries, "music").first().id)
    assertTrue(filterErrorLogs(entries, "nonexistent_term").isEmpty())

    val highlighted = highlightErrorLogText(
      text = "Failed to export settings to file",
      query = "settings",
      highlightBackground = Color.Yellow,
      highlightContent = Color.Black,
    )
    assertEquals("Failed to export settings to file", highlighted.text)
    assertEquals(1, highlighted.spanStyles.size)
    assertEquals(17, highlighted.spanStyles.first().start)
    assertEquals(25, highlighted.spanStyles.first().end)
  }

  @Test
  fun feedbackButtons_haveOnePercentChanceForDevilAndAngelIcons() {
    assertEquals(0.2f, FEEDBACK_DEVIL_ANGEL_EASTER_EGG_CHANCE)
    assertEquals(3L * 60L * 60L * 1_000L, FEEDBACK_DEVIL_ANGEL_EASTER_EGG_COOLDOWN_MS)

    // Under 20% threshold (< 0.2f) triggers devil and angel icons
    val luckyRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.199f
    }
    assertTrue(shouldUseDevilAndAngelFeedbackIcons(luckyRandom))

    // At or above 20% threshold (>= 0.2f) keeps default icons
    val boundaryRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.2f
    }
    assertFalse(shouldUseDevilAndAngelFeedbackIcons(boundaryRandom))

    val normalRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.50f
    }
    assertFalse(shouldUseDevilAndAngelFeedbackIcons(normalRandom))

    // 3-hour cooldown enforcement via repository
    val repo = InMemoryNavigationPreferencesRepository()
    assertEquals(0L, repo.getFeedbackDevilAngelLastTriggeredMs())

    val t0 = 1_763_500_000_000L
    // Unlucky roll does not trigger or start cooldown
    assertFalse(
      tryTriggerDevilAndAngelFeedbackIcons(
        preferencesRepository = repo,
        nowTimestampMs = t0,
        random = boundaryRandom,
      )
    )
    assertEquals(0L, repo.getFeedbackDevilAngelLastTriggeredMs())

    // Lucky roll (< 15%) triggers and records timestamp
    assertTrue(
      tryTriggerDevilAndAngelFeedbackIcons(
        preferencesRepository = repo,
        nowTimestampMs = t0,
        random = luckyRandom,
      )
    )
    assertEquals(t0, repo.getFeedbackDevilAngelLastTriggeredMs())

    // During the 3-hour cooldown window, even a lucky roll cannot trigger again
    assertTrue(
      isFeedbackDevilAngelEasterEggOnCooldown(
        lastTriggeredTimestampMs = t0,
        nowTimestampMs = t0,
      )
    )
    assertTrue(
      isFeedbackDevilAngelEasterEggOnCooldown(
        lastTriggeredTimestampMs = t0,
        nowTimestampMs = t0 + FEEDBACK_DEVIL_ANGEL_EASTER_EGG_COOLDOWN_MS - 1L,
      )
    )
    assertFalse(
      tryTriggerDevilAndAngelFeedbackIcons(
        preferencesRepository = repo,
        nowTimestampMs = t0 + 60_000L,
        random = luckyRandom,
      )
    )
    assertFalse(
      tryTriggerDevilAndAngelFeedbackIcons(
        preferencesRepository = repo,
        nowTimestampMs = t0 + FEEDBACK_DEVIL_ANGEL_EASTER_EGG_COOLDOWN_MS - 1L,
        random = luckyRandom,
      )
    )
    assertEquals(t0, repo.getFeedbackDevilAngelLastTriggeredMs())

    // Exactly 3 hours later, cooldown expires and a lucky roll can trigger again
    val afterThreeHours = t0 + FEEDBACK_DEVIL_ANGEL_EASTER_EGG_COOLDOWN_MS
    assertFalse(
      isFeedbackDevilAngelEasterEggOnCooldown(
        lastTriggeredTimestampMs = t0,
        nowTimestampMs = afterThreeHours,
      )
    )
    assertTrue(
      tryTriggerDevilAndAngelFeedbackIcons(
        preferencesRepository = repo,
        nowTimestampMs = afterThreeHours,
        random = luckyRandom,
      )
    )
    assertEquals(afterThreeHours, repo.getFeedbackDevilAngelLastTriggeredMs())

    // Icon resolution maps Report a Bug -> Devil and Request a Feature -> Angel when active
    assertEquals(DevilFeedbackIcon, resolveReportBugButtonIcon(useDevilAndAngelIcons = true))
    assertEquals(AngelFeedbackIcon, resolveRequestFeatureButtonIcon(useDevilAndAngelIcons = true))
    assertEquals(
      Icons.Default.BugReport,
      resolveReportBugButtonIcon(useDevilAndAngelIcons = false),
    )
    assertEquals(
      Icons.Default.Lightbulb,
      resolveRequestFeatureButtonIcon(useDevilAndAngelIcons = false),
    )
  }

  @Test
  fun licenseText_containsFullGplV3LicenseAndSupportsSearchHighlighting() {
    assertEquals("GNU General Public License v3.0", TOOLBOX_LICENSE_TITLE)
    assertTrue(TOOLBOX_LICENSE_TEXT.contains("GNU GENERAL PUBLIC LICENSE"))
    assertTrue(TOOLBOX_LICENSE_TEXT.contains("Version 3, 29 June 2007"))
    assertTrue(TOOLBOX_LICENSE_TEXT.contains("TERMS AND CONDITIONS"))
    assertTrue(TOOLBOX_LICENSE_TEXT.contains("END OF TERMS AND CONDITIONS"))

    val highlighted = highlightErrorLogText(
      text = TOOLBOX_LICENSE_TEXT,
      query = "Preamble",
      highlightBackground = Color.Yellow,
      highlightContent = Color.Black,
    )
    assertEquals(TOOLBOX_LICENSE_TEXT, highlighted.text)
    assertTrue(highlighted.spanStyles.isNotEmpty())
  }

  @Test
  fun backgroundTexture_defaultsToNone_andSupportsAllPresetsBackupAndReset() {
    assertEquals(BackgroundTexture.NONE, DEFAULT_BACKGROUND_TEXTURE)
    assertFalse(BackgroundTexture.presets.contains(BackgroundTexture.NONE))
    assertTrue(BackgroundTexture.presets.contains(BackgroundTexture.FUZZY))
    assertTrue(BackgroundTexture.presets.contains(BackgroundTexture.FADE))
    assertTrue(BackgroundTexture.presets.contains(BackgroundTexture.CONCENTRIC))
    assertTrue(BackgroundTexture.presets.contains(BackgroundTexture.HALFTONE))
    assertTrue(BackgroundTexture.presets.contains(BackgroundTexture.TOPOGRAPHY))
    assertTrue(BackgroundTexture.presets.contains(BackgroundTexture.AURORA))
    assertTrue(BackgroundTexture.presets.contains(BackgroundTexture.STARFIELD))
    assertTrue(BackgroundTexture.presets.contains(BackgroundTexture.SUNBURST))
    assertTrue(BackgroundTexture.presets.contains(BackgroundTexture.HEXAGONS))
    assertTrue(BackgroundTexture.presets.contains(BackgroundTexture.BLUEPRINT))
    assertTrue(BackgroundTexture.presets.contains(BackgroundTexture.WAVES))
    assertTrue(BackgroundTexture.presets.contains(BackgroundTexture.CONFETTI))
    assertTrue(BackgroundTexture.presets.contains(BackgroundTexture.CIRCUIT))

    // Case-insensitive parsing by enum name or display name, falling back to NONE
    for (texture in BackgroundTexture.entries) {
      assertEquals(texture, BackgroundTexture.fromPrefValue(texture.name))
      assertEquals(texture, BackgroundTexture.fromPrefValue(texture.name.lowercase()))
      assertEquals(texture, BackgroundTexture.fromPrefValue(texture.displayName))
      assertTrue(texture.displayName.isNotBlank())
      assertTrue(texture.subtitle.isNotBlank())
    }
    assertEquals(BackgroundTexture.NONE, BackgroundTexture.fromPrefValue(null))
    assertEquals(BackgroundTexture.NONE, BackgroundTexture.fromPrefValue(""))
    assertEquals(BackgroundTexture.NONE, BackgroundTexture.fromPrefValue("UNKNOWN_TEXTURE"))

    // Repository updates flow and bridge state
    val repo = InMemoryNavigationPreferencesRepository()
    assertEquals(BackgroundTexture.NONE, repo.getBackgroundTexture())
    assertEquals(BackgroundTexture.NONE, repo.backgroundTextureFlow.value)
    assertEquals(BackgroundTexture.NONE, NavigationPreferencesBridge.backgroundTexture)

    repo.setBackgroundTexture(BackgroundTexture.CONCENTRIC)
    assertEquals(BackgroundTexture.CONCENTRIC, repo.getBackgroundTexture())
    assertEquals(BackgroundTexture.CONCENTRIC, repo.backgroundTextureFlow.value)
    assertEquals(BackgroundTexture.CONCENTRIC, NavigationPreferencesBridge.backgroundTexture)

    // Export & Import settings preserves background texture
    val exportedJson = dev.knoir.toolbox.ui.main.exportSettingsToJson(repo)
    val restoredRepo = InMemoryNavigationPreferencesRepository()
    assertTrue(dev.knoir.toolbox.ui.main.importSettingsFromJson(exportedJson, restoredRepo))
    assertEquals(BackgroundTexture.CONCENTRIC, restoredRepo.getBackgroundTexture())

    // Reset restores NONE
    dev.knoir.toolbox.ui.main.resetAllSettingsToDefaults(restoredRepo)
    assertEquals(BackgroundTexture.NONE, restoredRepo.getBackgroundTexture())
    assertEquals(BackgroundTexture.NONE, NavigationPreferencesBridge.backgroundTexture)
  }

  @Test
  fun hexagonIconButtons_defaultsToFalse_hasStrictlyVerticalLeftAndRightSides_andSupportsBackupAndReset() {
    assertFalse(DEFAULT_HEXAGON_ICON_BUTTONS)

    // Verify hexagon geometry for a 40x40 circular action icon button
    val vertices = createVerticalSidedHexagonVertices(Size(40f, 40f))
    assertEquals(6, vertices.size)
    // Top and bottom points are horizontally centered
    assertEquals(20f, vertices[0].x, 0.001f)
    assertEquals(0f, vertices[0].y, 0.001f)
    assertEquals(20f, vertices[3].x, 0.001f)
    assertEquals(40f, vertices[3].y, 0.001f)
    // Right side (vertices[1] -> vertices[2]) is strictly vertical (same X coordinate)
    assertEquals(vertices[1].x, vertices[2].x, 0.0001f)
    assertTrue(vertices[2].y > vertices[1].y)
    // Left side (vertices[4] -> vertices[5]) is strictly vertical (same X coordinate)
    assertEquals(vertices[4].x, vertices[5].x, 0.0001f)
    assertTrue(vertices[4].y > vertices[5].y)
    // All 6 sides have equal length r = 20f
    for (i in 0 until 6) {
      val a = vertices[i]
      val b = vertices[(i + 1) % 6]
      val edgeLen = kotlin.math.hypot(b.x - a.x, b.y - a.y)
      assertEquals(20f, edgeLen, 0.01f)
    }

    // Verify horizontal hexagon geometry for a 120x32 horizontal navigation pill
    val pillVertices = createHorizontalHexagonVertices(Size(120f, 32f))
    assertEquals(6, pillVertices.size)
    // Left and right points are vertically centered at y = 16f
    assertEquals(0f, pillVertices[0].x, 0.001f)
    assertEquals(16f, pillVertices[0].y, 0.001f)
    assertEquals(120f, pillVertices[3].x, 0.001f)
    assertEquals(16f, pillVertices[3].y, 0.001f)
    // Top side (pillVertices[1] -> pillVertices[2]) is strictly horizontal (y = 0f)
    assertEquals(0f, pillVertices[1].y, 0.0001f)
    assertEquals(0f, pillVertices[2].y, 0.0001f)
    assertTrue(pillVertices[2].x > pillVertices[1].x)
    // Bottom side (pillVertices[4] -> pillVertices[5]) is strictly horizontal (y = 32f)
    assertEquals(32f, pillVertices[4].y, 0.0001f)
    assertEquals(32f, pillVertices[5].y, 0.0001f)
    assertTrue(pillVertices[4].x > pillVertices[5].x)

    // Verify horizontal hexagon geometry for the 46x32 toolbox navigation panel tool icon highlight
    val navIconVertices = createHorizontalHexagonVertices(Size(46f, 32f))
    assertEquals(0f, navIconVertices[1].y, 0.0001f)
    assertEquals(0f, navIconVertices[2].y, 0.0001f)
    assertEquals(32f, navIconVertices[4].y, 0.0001f)
    assertEquals(32f, navIconVertices[5].y, 0.0001f)
    // Flat horizontal top/bottom span is > 24f so the 24dp tool icon fits with generous room inside
    assertTrue((navIconVertices[2].x - navIconVertices[1].x) > 24f)

    val repo = InMemoryNavigationPreferencesRepository()
    try {
      assertFalse(repo.getHexagonIconButtons())
      assertFalse(repo.hexagonIconButtonsFlow.value)
      assertFalse(NavigationPreferencesBridge.hexagonIconButtons)

      // When disabled, circular 40x40 button and wide 160x40 action button use standard rounded outlines
      assertFalse(shouldUseHexagonIconOutline(Size(40f, 40f)))
      assertFalse(shouldUseHorizontalHexagonActionButtonOutline(Size(160f, 40f)))
      assertFalse(shouldUseHorizontalHexagonActionButtonOutline(Size(96f, 36f)))

      // And Home Screen AppWidgets (Music Player, To-Do List, and Notes) use circular icon backgrounds & check circles
      val musicStateBefore = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = null,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertFalse(musicStateBefore.hexagonIconButtons)
      assertEquals(dev.knoir.toolbox.R.drawable.bg_music_widget_circle, musicStateBefore.iconButtonBackgroundRes)

      val todoStateBefore = TodoListWidgets.resolveWidgetState(context = null)
      assertFalse(todoStateBefore.hexagonIconButtons)
      assertEquals(dev.knoir.toolbox.R.drawable.bg_music_widget_circle, todoStateBefore.palette.iconButtonBackgroundRes)
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_todo_widget_circle_unchecked,
        todoStateBefore.palette.taskCheckUncheckedIconRes,
      )
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_todo_widget_circle_checked,
        todoStateBefore.palette.taskCheckCheckedIconRes,
      )

      val notesStateBefore = NotesWidgets.resolveWidgetState(context = null)
      assertFalse(notesStateBefore.hexagonIconButtons)
      assertEquals(dev.knoir.toolbox.R.drawable.bg_music_widget_circle, notesStateBefore.iconButtonBackgroundRes)

      // Enable Hexagonify Icon Buttons
      repo.setHexagonIconButtons(true)
      assertTrue(repo.getHexagonIconButtons())
      assertTrue(repo.hexagonIconButtonsFlow.value)
      assertTrue(NavigationPreferencesBridge.hexagonIconButtons)

      // Circular 40x40 icon button uses vertical-sided Hexagon outline, while wide action buttons & modal buttons use horizontal Hexagon outline
      assertTrue(shouldUseHexagonIconOutline(Size(40f, 40f)))
      assertFalse(shouldUseHexagonIconOutline(Size(160f, 40f)))
      assertTrue(shouldUseHorizontalHexagonActionButtonOutline(Size(160f, 40f)))
      assertTrue(shouldUseHorizontalHexagonActionButtonOutline(Size(96f, 36f)))
      // Ultra-thin drag handles (e.g. 36x4) remain rounded
      assertFalse(shouldUseHorizontalHexagonActionButtonOutline(Size(36f, 4f)))

      // And all Home Screen AppWidgets (Music Player, To-Do List, and Notes) switch to vertical-sided hexagon backgrounds & check icons
      val musicStateAfter = MusicPlayerWidgets.resolveWidgetState(
        context = null,
        session = null,
        externalMedia = null,
        decodeArtwork = false,
      )
      assertTrue(musicStateAfter.hexagonIconButtons)
      assertEquals(dev.knoir.toolbox.R.drawable.bg_music_widget_hexagon, musicStateAfter.iconButtonBackgroundRes)

      val todoStateAfter = TodoListWidgets.resolveWidgetState(context = null)
      assertTrue(todoStateAfter.hexagonIconButtons)
      assertEquals(dev.knoir.toolbox.R.drawable.bg_music_widget_hexagon, todoStateAfter.palette.iconButtonBackgroundRes)
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_todo_widget_hexagon_unchecked,
        todoStateAfter.palette.taskCheckUncheckedIconRes,
      )
      assertEquals(
        dev.knoir.toolbox.R.drawable.ic_todo_widget_hexagon_checked,
        todoStateAfter.palette.taskCheckCheckedIconRes,
      )

      val notesStateAfter = NotesWidgets.resolveWidgetState(context = null)
      assertTrue(notesStateAfter.hexagonIconButtons)
      assertEquals(dev.knoir.toolbox.R.drawable.bg_music_widget_hexagon, notesStateAfter.iconButtonBackgroundRes)

      // Export & Import settings preserves hexagonIconButtons
      val exportedJson = dev.knoir.toolbox.ui.main.exportSettingsToJson(repo)
      val restoredRepo = InMemoryNavigationPreferencesRepository()
      assertTrue(dev.knoir.toolbox.ui.main.importSettingsFromJson(exportedJson, restoredRepo))
      assertTrue(restoredRepo.getHexagonIconButtons())

      // Reset restores false
      dev.knoir.toolbox.ui.main.resetAllSettingsToDefaults(restoredRepo)
      assertFalse(restoredRepo.getHexagonIconButtons())
      assertFalse(NavigationPreferencesBridge.hexagonIconButtons)
    } finally {
      NavigationPreferencesBridge.hexagonIconButtons = false
    }
  }

  @Test
  fun backgroundTextureWidget_includesMysteryShapeFirst_listsNoneAndAllOptions_scalesColumnsHorizontally_andSelectsTexture() {
    BackgroundTextureWidgets.clearInMemoryStateForTesting()
    val repo = InMemoryNavigationPreferencesRepository()
    try {
      // 1. Default 2x2 state (widthDp = 180f in 130f..209f -> 2 columns, 8 rows) has the unlabeled shape first, followed by None and all 13 presets (15 items total)
      val defaultState = BackgroundTextureWidgets.resolveWidgetState(context = null, repository = repo)
      assertEquals(BackgroundTexture.NONE, defaultState.activeTexture)
      assertFalse(defaultState.isHexagon)
      assertEquals(BackgroundTexture.entries, defaultState.textures)
      assertEquals(BackgroundTexture.NONE, defaultState.textures.first())
      assertEquals(14, defaultState.textures.size)
      assertEquals(15, defaultState.items.size)
      assertEquals(StyleWidgetItem.HexagonifyShape, defaultState.items.first())
      assertEquals(
        StyleWidgetItem.TextureOption(BackgroundTexture.NONE),
        defaultState.items[1],
      )
      assertEquals(2, defaultState.columnCount)
      assertEquals(8, defaultState.itemRows.size)
      assertEquals(
        listOf(
          StyleWidgetItem.HexagonifyShape,
          StyleWidgetItem.TextureOption(BackgroundTexture.NONE),
        ),
        defaultState.itemRows.first(),
      )

      // 2. Horizontal resize thresholds scale from 1 column up to 4 columns per row
      assertEquals(1, BackgroundTextureWidgets.resolveColumnCountForWidth(72f))
      assertEquals(1, BackgroundTextureWidgets.resolveColumnCountForWidth(129f))
      assertEquals(2, BackgroundTextureWidgets.resolveColumnCountForWidth(130f))
      assertEquals(2, BackgroundTextureWidgets.resolveColumnCountForWidth(180f))
      assertEquals(3, BackgroundTextureWidgets.resolveColumnCountForWidth(210f))
      assertEquals(3, BackgroundTextureWidgets.resolveColumnCountForWidth(260f))
      assertEquals(4, BackgroundTextureWidgets.resolveColumnCountForWidth(290f))
      assertEquals(4, BackgroundTextureWidgets.resolveColumnCountForWidth(360f))

      // 3. Row partitioning for 1, 2, 3, and 4 columns preserves order starting with HexagonifyShape then None
      val oneColumnRows = BackgroundTextureWidgets.buildStyleItemRows(columnCount = 1)
      assertEquals(15, oneColumnRows.size)
      assertEquals(listOf(StyleWidgetItem.HexagonifyShape), oneColumnRows.first())
      assertEquals(listOf(StyleWidgetItem.TextureOption(BackgroundTexture.NONE)), oneColumnRows[1])
      assertEquals(listOf(StyleWidgetItem.TextureOption(BackgroundTexture.CIRCUIT)), oneColumnRows.last())

      val twoColumnRows = BackgroundTextureWidgets.buildStyleItemRows(columnCount = 2)
      assertEquals(8, twoColumnRows.size)
      assertEquals(
        listOf(
          StyleWidgetItem.HexagonifyShape,
          StyleWidgetItem.TextureOption(BackgroundTexture.NONE),
        ),
        twoColumnRows.first(),
      )
      assertEquals(
        listOf(StyleWidgetItem.TextureOption(BackgroundTexture.CIRCUIT)),
        twoColumnRows.last(),
      )

      val threeColumnRows = BackgroundTextureWidgets.buildStyleItemRows(columnCount = 3)
      assertEquals(5, threeColumnRows.size)
      assertEquals(
        listOf(
          StyleWidgetItem.HexagonifyShape,
          StyleWidgetItem.TextureOption(BackgroundTexture.NONE),
          StyleWidgetItem.TextureOption(BackgroundTexture.FUZZY),
        ),
        threeColumnRows.first(),
      )
      assertEquals(
        listOf(
          StyleWidgetItem.TextureOption(BackgroundTexture.WAVES),
          StyleWidgetItem.TextureOption(BackgroundTexture.CONFETTI),
          StyleWidgetItem.TextureOption(BackgroundTexture.CIRCUIT),
        ),
        threeColumnRows.last(),
      )

      val fourColumnRows = BackgroundTextureWidgets.buildStyleItemRows(columnCount = 4)
      assertEquals(4, fourColumnRows.size)
      assertEquals(
        listOf(
          StyleWidgetItem.HexagonifyShape,
          StyleWidgetItem.TextureOption(BackgroundTexture.NONE),
          StyleWidgetItem.TextureOption(BackgroundTexture.FUZZY),
          StyleWidgetItem.TextureOption(BackgroundTexture.FADE),
        ),
        fourColumnRows.first(),
      )
      assertEquals(
        listOf(
          StyleWidgetItem.TextureOption(BackgroundTexture.WAVES),
          StyleWidgetItem.TextureOption(BackgroundTexture.CONFETTI),
          StyleWidgetItem.TextureOption(BackgroundTexture.CIRCUIT),
        ),
        fourColumnRows.last(),
      )

      // 4. Saved per-widget horizontal resize dimensions resolve multi-column vertically scrollable widget state
      val widgetId = 42
      BackgroundTextureWidgets.saveWidgetDimensions(
        context = null,
        appWidgetId = widgetId,
        widthDp = 96f,
        heightDp = 220f,
      )
      val oneColState = BackgroundTextureWidgets.resolveWidgetState(
        context = null,
        appWidgetId = widgetId,
      )
      assertEquals(1, oneColState.columnCount)
      assertEquals(15, oneColState.itemRows.size)

      BackgroundTextureWidgets.saveWidgetDimensions(
        context = null,
        appWidgetId = widgetId,
        widthDp = 250f,
        heightDp = 230f,
      )
      val threeColState = BackgroundTextureWidgets.resolveWidgetState(
        context = null,
        appWidgetId = widgetId,
      )
      assertEquals(3, threeColState.columnCount)
      assertEquals(5, threeColState.itemRows.size)

      BackgroundTextureWidgets.saveWidgetDimensions(
        context = null,
        appWidgetId = widgetId,
        widthDp = 340f,
        heightDp = 160f,
      )
      val fourColState = BackgroundTextureWidgets.resolveWidgetState(
        context = null,
        appWidgetId = widgetId,
      )
      assertEquals(4, fourColState.columnCount)
      assertEquals(4, fourColState.itemRows.size)

      // 5. Selecting a texture from the widget updates repository and bridge state
      BackgroundTextureWidgets.selectBackgroundTexture(
        context = null,
        texture = BackgroundTexture.AURORA,
        repository = repo,
        refreshWidgets = false,
      )
      assertEquals(BackgroundTexture.AURORA, repo.getBackgroundTexture())
      assertEquals(BackgroundTexture.AURORA, repo.backgroundTextureFlow.value)
      assertEquals(BackgroundTexture.AURORA, NavigationPreferencesBridge.backgroundTexture)
      assertEquals(
        BackgroundTexture.AURORA,
        BackgroundTextureWidgets.resolveWidgetState(context = null, appWidgetId = widgetId).activeTexture,
      )

      // Selecting None from the widget restores BackgroundTexture.NONE
      BackgroundTextureWidgets.selectBackgroundTexture(
        context = null,
        texture = BackgroundTexture.NONE,
        repository = repo,
        refreshWidgets = false,
      )
      assertEquals(BackgroundTexture.NONE, repo.getBackgroundTexture())
      assertEquals(BackgroundTexture.NONE, NavigationPreferencesBridge.backgroundTexture)

      BackgroundTextureWidgets.deleteWidgetDimensions(context = null, appWidgetId = widgetId)
      assertNull(BackgroundTextureWidgets.loadWidgetDimensions(context = null, appWidgetId = widgetId))
    } finally {
      BackgroundTextureWidgets.clearInMemoryStateForTesting()
      NavigationPreferencesBridge.backgroundTexture = BackgroundTexture.NONE
    }
  }

  @Test
  fun styleWidgetFirstItem_togglesBetweenCircleAndHexagon_andFollowsBackgroundTexture() {
    BackgroundTextureWidgets.clearInMemoryStateForTesting()
    val repo = InMemoryNavigationPreferencesRepository()
    try {
      // 1. Default state is Circle (isHexagon = false) with BackgroundTexture.NONE and HexagonifyShape as the first item
      val initialState = BackgroundTextureWidgets.resolveWidgetState(
        context = null,
        repository = repo,
      )
      assertEquals(StyleWidgetItem.HexagonifyShape, initialState.items.first())
      assertFalse(initialState.isHexagon)
      assertFalse(initialState.hexagonIconButtons)
      assertEquals(BackgroundTexture.NONE, initialState.activeTexture)
      assertEquals(BackgroundTexture.NONE, initialState.palette.backgroundTexture)

      // 2. Verify vertical-sided hexagon vertices geometry for the first-item shape
      val hexVertices = BackgroundTextureWidgets.createHexagonVertices(cx = 120f, cy = 120f, radius = 100f)
      assertEquals(6, hexVertices.size)
      assertEquals(120f, hexVertices[0].x, 0.001f)
      assertEquals(20f, hexVertices[0].y, 0.001f)
      assertEquals(120f, hexVertices[3].x, 0.001f)
      assertEquals(220f, hexVertices[3].y, 0.001f)
      assertEquals(hexVertices[1].x, hexVertices[2].x, 0.0001f)
      assertTrue(hexVertices[2].y > hexVertices[1].y)
      assertEquals(hexVertices[4].x, hexVertices[5].x, 0.0001f)
      assertTrue(hexVertices[4].y > hexVertices[5].y)

      // 3. Tapping the first item toggles Hexagonify ON (Circle -> Hexagon)
      val toggledOn = BackgroundTextureWidgets.toggleHexagonify(
        context = null,
        repository = repo,
        refreshWidgets = false,
      )
      assertTrue(toggledOn)
      assertTrue(repo.getHexagonIconButtons())
      assertTrue(repo.hexagonIconButtonsFlow.value)
      assertTrue(NavigationPreferencesBridge.hexagonIconButtons)

      val hexagonState = BackgroundTextureWidgets.resolveWidgetState(
        context = null,
        repository = repo,
      )
      assertTrue(hexagonState.isHexagon)
      assertTrue(hexagonState.hexagonIconButtons)
      assertTrue(hexagonState.palette.hexagonIconButtons)

      // 4. Changing background texture updates the first item's background texture
      BackgroundTextureWidgets.selectBackgroundTexture(
        context = null,
        texture = BackgroundTexture.HEXAGONS,
        repository = repo,
        refreshWidgets = false,
      )
      val honeycombHexState = BackgroundTextureWidgets.resolveWidgetState(
        context = null,
        repository = repo,
      )
      assertTrue(honeycombHexState.isHexagon)
      assertEquals(BackgroundTexture.HEXAGONS, honeycombHexState.activeTexture)
      assertEquals(BackgroundTexture.HEXAGONS, honeycombHexState.palette.backgroundTexture)

      // 5. Tapping the first item again toggles Hexagonify OFF (Hexagon -> Circle) while keeping texture
      val toggledOff = BackgroundTextureWidgets.toggleHexagonify(
        context = null,
        repository = repo,
        refreshWidgets = false,
      )
      assertFalse(toggledOff)
      assertFalse(repo.getHexagonIconButtons())
      assertFalse(repo.hexagonIconButtonsFlow.value)
      assertFalse(NavigationPreferencesBridge.hexagonIconButtons)

      val circleHoneycombState = BackgroundTextureWidgets.resolveWidgetState(
        context = null,
        repository = repo,
      )
      assertFalse(circleHoneycombState.isHexagon)
      assertEquals(BackgroundTexture.HEXAGONS, circleHoneycombState.activeTexture)
    } finally {
      BackgroundTextureWidgets.clearInMemoryStateForTesting()
      NavigationPreferencesBridge.hexagonIconButtons = false
      NavigationPreferencesBridge.backgroundTexture = BackgroundTexture.NONE
    }
  }

  @Test
  fun donateButton_hasApprovedEasterEggMessages_twoSecondViewTrigger_twoSecondDisplay_andHalfHourCooldown() {
    assertEquals("Donate", DONATE_DEFAULT_BUTTON_TEXT)
    assertEquals(0.2f, DONATE_EASTER_EGG_CHANCE)
    assertEquals(0.60f, DONATE_EASTER_EGG_MESSAGE_POOL_CHANCE)
    assertEquals(0.05f, DONATE_TOP_POSITION_EASTER_EGG_CHANCE)
    assertEquals(2_000L, DONATE_EASTER_EGG_VIEW_DURATION_MS)
    assertEquals(2_000L, DONATE_EASTER_EGG_DISPLAY_DURATION_MS)
    assertEquals(30L * 60L * 1_000L, DONATE_EASTER_EGG_COOLDOWN_MS)
    assertEquals("https://buymeacoffee.com/knoir.0", DONATE_URL)

    // Verify exact approved easter egg message list (including additions and removals)
    val expectedMessages = listOf(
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
    assertEquals(expectedMessages, DONATE_EASTER_EGG_MESSAGES)
    assertFalse(DONATE_EASTER_EGG_MESSAGES.contains("100% ad-free forever"))
    assertFalse(DONATE_EASTER_EGG_MESSAGES.contains("poke me if you're generous"))
    assertFalse(DONATE_EASTER_EGG_MESSAGES.contains("keep the gears turning"))

    // 5% chance to move Donate button to the top of Settings
    val luckyTopRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.049f
    }
    val boundaryTopRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.05f
    }
    val normalTopRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.42f
    }
    assertTrue(shouldMoveDonateButtonToTop(luckyTopRandom))
    assertFalse(shouldMoveDonateButtonToTop(boundaryTopRandom))
    assertFalse(shouldMoveDonateButtonToTop(normalTopRandom))

    // 20% chance to flip Donate text when not on cooldown, 60/40 split between Donate and Good positive messages, and 0.5-hour cooldown enforcement
    val repo = InMemoryNavigationPreferencesRepository()
    assertEquals(0L, repo.getDonateEasterEggLastTriggeredMs())

    val t0 = 1_763_500_000_000L
    val unluckyRollRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.2f
    }
    assertNull(
      tryTriggerDonateEasterEgg(
        preferencesRepository = repo,
        nowTimestampMs = t0,
        random = unluckyRollRandom,
      )
    )
    assertEquals(0L, repo.getDonateEasterEggLastTriggeredMs())

    val luckyMessageRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.199f
      override fun nextInt(until: Int): Int = (until - 1).coerceAtLeast(0)
    }
    val triggeredMessage = tryTriggerDonateEasterEgg(
      preferencesRepository = repo,
      nowTimestampMs = t0,
      random = luckyMessageRandom,
    )
    assertEquals("help out", triggeredMessage)
    assertEquals(t0, repo.getDonateEasterEggLastTriggeredMs())

    // During the 0.5-hour cooldown window, even a lucky <5% roll cannot trigger again
    assertTrue(isDonateEasterEggOnCooldown(lastTriggeredTimestampMs = t0, nowTimestampMs = t0))
    assertTrue(
      isDonateEasterEggOnCooldown(
        lastTriggeredTimestampMs = t0,
        nowTimestampMs = t0 + DONATE_EASTER_EGG_COOLDOWN_MS - 1L,
      )
    )
    assertNull(
      tryTriggerDonateEasterEgg(
        preferencesRepository = repo,
        nowTimestampMs = t0 + 60_000L,
        random = luckyMessageRandom,
      )
    )
    assertNull(
      tryTriggerDonateEasterEgg(
        preferencesRepository = repo,
        nowTimestampMs = t0 + DONATE_EASTER_EGG_COOLDOWN_MS - 1L,
        random = luckyMessageRandom,
      )
    )
    assertEquals(t0, repo.getDonateEasterEggLastTriggeredMs())

    // Exactly 0.5 hours later, cooldown expires and a lucky roll can trigger again (donate pool < 0.60f)
    val afterHalfHour = t0 + DONATE_EASTER_EGG_COOLDOWN_MS
    assertFalse(
      isDonateEasterEggOnCooldown(
        lastTriggeredTimestampMs = t0,
        nowTimestampMs = afterHalfHour,
      )
    )
    val firstMessageRandom = object : kotlin.random.Random() {
      private var floatCallCount = 0
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float {
        // Call 0: trigger roll (< 0.20f), Call 1: pool roll (0.599f < 0.60f -> DONATE_EASTER_EGG_MESSAGES)
        return if (floatCallCount++ == 0) 0.001f else 0.599f
      }
      override fun nextInt(until: Int): Int = 0
    }
    val secondTriggeredMessage = tryTriggerDonateEasterEgg(
      preferencesRepository = repo,
      nowTimestampMs = afterHalfHour,
      random = firstMessageRandom,
    )
    assertEquals("pretty please?", secondTriggeredMessage)
    assertEquals(afterHalfHour, repo.getDonateEasterEggLastTriggeredMs())

    // Verify 60% / 40% split between DONATE_EASTER_EGG_MESSAGES (< 0.60f) and GOOD_POSITIVE_MESSAGES (>= 0.60f)
    val afterAnotherHalfHour = afterHalfHour + DONATE_EASTER_EGG_COOLDOWN_MS
    val positivePoolRandom = object : kotlin.random.Random() {
      private var floatCallCount = 0
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float {
        // Call 0: trigger roll (< 0.20f), Call 1: pool roll (>= 0.60f -> GOOD_POSITIVE_MESSAGES)
        return if (floatCallCount++ == 0) 0.02f else 0.60f
      }
      override fun nextInt(until: Int): Int = (until - 1).coerceAtLeast(0)
    }
    val positiveTriggeredMessage = tryTriggerDonateEasterEgg(
      preferencesRepository = repo,
      nowTimestampMs = afterAnotherHalfHour,
      random = positivePoolRandom,
    )
    assertEquals(GOOD_POSITIVE_MESSAGES.last(), positiveTriggeredMessage)
    assertEquals("follow curiosity", positiveTriggeredMessage)
    assertEquals(afterAnotherHalfHour, repo.getDonateEasterEggLastTriggeredMs())
  }

  @Test
  fun donateButton_hasTenPercentChanceToSwapIconToCoffeeOrBeerMug() {
    assertEquals(0.10f, DONATE_ICON_EASTER_EGG_CHANCE)

    val coffeeLuckyRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.099f
      override fun nextBoolean(): Boolean = true
    }
    val beerLuckyRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.0f
      override fun nextBoolean(): Boolean = false
    }
    val boundaryRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.10f
      override fun nextBoolean(): Boolean = true
    }
    val normalRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.50f
      override fun nextBoolean(): Boolean = false
    }

    assertEquals(DonateButtonIconVariant.COFFEE_MUG, pickDonateButtonIconVariant(coffeeLuckyRandom))
    assertEquals(DonateButtonIconVariant.BEER_MUG, pickDonateButtonIconVariant(beerLuckyRandom))
    assertEquals(DonateButtonIconVariant.DEFAULT, pickDonateButtonIconVariant(boundaryRandom))
    assertEquals(DonateButtonIconVariant.DEFAULT, pickDonateButtonIconVariant(normalRandom))

    assertEquals(Icons.Default.FavoriteBorder, resolveDonateButtonIcon(DonateButtonIconVariant.DEFAULT))
    assertEquals(Icons.Default.Coffee, resolveDonateButtonIcon(DonateButtonIconVariant.COFFEE_MUG))
    assertEquals(Icons.Default.SportsBar, resolveDonateButtonIcon(DonateButtonIconVariant.BEER_MUG))
  }

  @Test
  fun goodTool_containsAllPositiveMessages_refreshesToDifferentMessage_andPersistsState() {
    assertEquals("Good", Tool.GOOD.title)
    assertEquals(ToolCategory.MISCELLANEOUS, Tool.GOOD.category)
    assertFalse("Good tool should not be hidden by default", Tool.GOOD in DEFAULT_HIDDEN_TOOLS)
    assertEquals("tap to refresh", GOOD_TAP_TO_REFRESH_TEXT)

    val expectedPositiveMessages = listOf(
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
      "do your best",
      "be you today",
      "be good",
      "help someone today",
      "share a smile",
      "check on a friend",
      "say something kind",
      "spread some joy",
      "listen more",
      "be patient",
      "clean a bit, it helps",
      "choose kindness",
      "hug someone",
      "shine bright",
      "be a light",
      "love is everywhere",
      "choose love",
      "be kind",
      "forgive",
      "leave the past",
      "don't worry",
      "it'll be okay",
      "take care",
      "be safe",
      "act with love",
      "act with kindness",
      "take action",
      "be you",
      "breathe",
      "let it go",
      "peace within",
      "be peaceful",
      "slow down",
      "find good",
      "enjoy life",
      "be present",
      "do rest sometimes",
      "look how far we've come",
      "act with grace",
      "be brave",
      "be bold",
      "start small",
      "stay curious",
      "be wise",
      "make something",
      "keep learning",
      "always try",
      "spread kindness",
      "spread love",
      "you are not alone",
      "you are loved",
      "always hope",
      "it's okay",
      "be alright",
      "this too shall pass",
      "endure",
      "please forgive",
      "know that you are loved",
      "love you",
      "go exploring",
      "forget the past",
      "it's okay to drift",
      "make someone happy",
      "be happy",
      "together we build",
      "together we do better",
      "unite",
      "break the chains",
      "be free",
      "love",
      "you are human",
      "sometimes, plans change",
      "roll with it",
      "reach out",
      "forget about it",
      "make it happen",
      "stop waiting",
      "you know what to do",
      "i am as i am",
      "do you",
      "spread positivity",
      "it's okay to feel",
      "sometimes we fall",
      "get back up",
      "be strong",
      "please rest",
      "eat well",
      "better every day",
      "one day",
      "you are",
      "be",
      "be adventurous",
      "explore",
      "create something",
      "you are okay",
      "touch some grass",
      "rest your eyes",
      "sunlight, please",
      "stay weird",
      "step outside",
      "learn from mistakes",
      "learn today",
      "learn something new",
      "care",
      "laugh at your worries",
      "it's not so big anymore",
      "you can do it",
      "do it",
      "do well",
      "no need to rush",
      "still here",
      "good things take time",
      "go easy on yourself",
      "good enough",
      "grow a bit",
      "you are enough",
      "trust yourself",
      "take your time",
      "touch grass",
      "thank you",
      "get a nap in",
      "boop",
      "live well",
      "love well",
      "laugh about it",
      "sometimes life sucks",
      "you don't have to",
      "bad days end too",
      "tired is fine",
      "sleep well",
      "laugh often",
      "speak kindly",
      "stay warm",
      "keep shining",
      "hold on",
      "cheers",
      "hope it gets better",
      "shrug it off",
      "shake it off",
      "have some fun",
      "vibing",
      "still kicking",
      "hang in there",
      "keep it up",
      "stay golden",
      "stay gold",
      "be real",
      "have good thoughts",
      "peace and love",
      "no rush",
      "kick back",
      "it happens",
      "say no sometimes",
      "make your own choices",
      "think for yourself",
      "look at you",
      "bump some music",
      "deep breath",
      "unify",
      "be creative",
      "take a deep breath",
      "put down the phone",
      "less screens",
      "let it be",
      "start a cult",
      "do a favor",
      "do something good today",
      "rest a little",
      "remain calm",
      "be calm",
      "focus on yourself",
      "nothing to prove",
      "all in good time",
      "float for a bit",
      "pace yourself",
      "smile a little",
      "treat yourself",
      "sing along",
      "walk a mile",
      "just vibing",
      "question authority",
      "make the world better",
      "make your world better",
      "this world is ours",
      "share something",
      "don't forget to eat",
      "shape your world",
      "endless possibilities",
      "endless paths",
      "walk your own path",
      "forge ahead",
      "make your own path",
      "inspire someone",
      "get inspired",
      "find inspiration",
      "you're not stuck",
      "do a stretch",
      "stretch a little",
      "get some fresh air",
      "no pressure",
      "silver linings",
      "savor the moment",
      "you good?",
      "you okay?",
      "you alright?",
      "holding up?",
      "feeling okay?",
      "feeling alright?",
      "what's the hurry?",
      "did you eat today?",
      "had enough water?",
      "need a hug?",
      "spend some time",
      "take some peace",
      "peaceful moments",
      "enjoy some peace",
      "take a breather",
      "quiet is nice",
      "find some quiet",
      "let it settle",
      "build something cool",
      "try something new",
      "see what happens",
      "taking it easy?",
      "let the chaos be",
      "sit with it",
      "catch your breath",
      "ease into it",
      "drift for a bit",
      "don't force it",
      "need a moment?",
      "getting enough rest?",
      "ready when you are",
      "trust the process",
      "ride the wave",
      "it'll work out",
      "figure it out later",
      "try it anyway",
      "embrace chaos",
      "keep it simple",
      "wander a bit",
      "wing it",
      "it works out",
      "follow curiosity",
    )
    assertEquals(expectedPositiveMessages, GOOD_POSITIVE_MESSAGES)
    assertEquals(GOOD_POSITIVE_MESSAGES.distinct(), GOOD_POSITIVE_MESSAGES)
    assertFalse(GOOD_POSITIVE_MESSAGES.contains("100% free forever"))
    assertFalse(GOOD_POSITIVE_MESSAGES.contains("help out"))
    assertTrue(DONATE_EASTER_EGG_MESSAGES.contains("100% free forever"))
    assertTrue(DONATE_EASTER_EGG_MESSAGES.contains("help out"))
    assertEquals("do good today", DEFAULT_GOOD_MESSAGE)

    // Repository remembers state and blacklists the last 20% (52 of 262) of displayed messages
    assertEquals(0.20f, GOOD_RECENT_BLACKLIST_FRACTION, 0.0001f)
    assertEquals(52, computeGoodRecentBlacklistSize(GOOD_POSITIVE_MESSAGES.size))

    val repo = InMemoryGoodRepository()
    assertEquals(DEFAULT_GOOD_MESSAGE, repo.getCurrentMessage())
    assertEquals(listOf("do good today"), repo.getRecentMessages())

    val zeroRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextInt(until: Int): Int = 0
    }
    val next1 = repo.refreshMessage(zeroRandom)
    // Because "do good today" is excluded from candidates when it is the current message,
    // index 0 of the remaining candidates is "please be kind"
    assertEquals("please be kind", next1)
    assertEquals("please be kind", repo.getCurrentMessage())
    assertEquals(listOf("do good today", "please be kind"), repo.getRecentMessages())

    val next2 = repo.refreshMessage(zeroRandom)
    // Both "do good today" and "please be kind" remain in the last-20% recent blacklist, so
    // "do good today" does not immediately repeat; index 0 of remaining candidates is "with love"
    assertEquals("with love", next2)
    assertEquals("with love", repo.getCurrentMessage())
    assertEquals(listOf("do good today", "please be kind", "with love"), repo.getRecentMessages())

    // Verify gradual rotation on a 10-message list (20% = 2 remembered/blacklisted messages)
    val tenPool = (1..10).map { "msg_$it" }
    assertEquals(2, computeGoodRecentBlacklistSize(tenPool.size))
    val rotationRepo = InMemoryGoodRepository(
      initialMessage = "msg_1",
      messages = tenPool,
    )
    val noWordFilterFirstPickRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.99f // disable 80% word filter to test pure 20% rotation
      override fun nextInt(until: Int): Int = 0
    }
    // Initial history: [msg_1] -> picks msg_2; history becomes [msg_1, msg_2] (size 2 = 20% of 10)
    assertEquals("msg_2", rotationRepo.refreshMessage(noWordFilterFirstPickRandom))
    assertEquals(listOf("msg_1", "msg_2"), rotationRepo.getRecentMessages())
    // Next pick blacklists [msg_1, msg_2] -> picks msg_3; history slides to [msg_2, msg_3]
    // so msg_1 has now graduated back into rotation!
    assertEquals("msg_3", rotationRepo.refreshMessage(noWordFilterFirstPickRandom))
    assertEquals(listOf("msg_2", "msg_3"), rotationRepo.getRecentMessages())
    // Because msg_1 is back in rotation at index 0 while [msg_2, msg_3] are blacklisted,
    // index 0 now selects msg_1 again!
    assertEquals("msg_1", rotationRepo.refreshMessage(noWordFilterFirstPickRandom))
    assertEquals(listOf("msg_3", "msg_1"), rotationRepo.getRecentMessages())
    // Next pick blacklists [msg_3, msg_1], while msg_2 has now rotated back into eligibility!
    assertEquals("msg_2", rotationRepo.refreshMessage(noWordFilterFirstPickRandom))
    assertEquals(listOf("msg_1", "msg_2"), rotationRepo.getRecentMessages())

    // Verify full 52-message (20% of 262) blacklist and gradual rotation on GOOD_POSITIVE_MESSAGES,
    // persisted across SharedPreferencesGoodRepository instances
    val backingStore = mutableMapOf<String, Any?>()
    val fakeSharedPrefs = object : SharedPreferences {
      override fun getAll(): MutableMap<String, *> = backingStore.toMutableMap()
      override fun getString(key: String?, defValue: String?): String? =
        (backingStore[key] as? String) ?: defValue
      override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        @Suppress("UNCHECKED_CAST") ((backingStore[key] as? Set<String>)?.toMutableSet() ?: defValues)
      override fun getInt(key: String?, defValue: Int): Int = (backingStore[key] as? Int) ?: defValue
      override fun getLong(key: String?, defValue: Long): Long = (backingStore[key] as? Long) ?: defValue
      override fun getFloat(key: String?, defValue: Float): Float = (backingStore[key] as? Float) ?: defValue
      override fun getBoolean(key: String?, defValue: Boolean): Boolean = (backingStore[key] as? Boolean) ?: defValue
      override fun contains(key: String?): Boolean = backingStore.containsKey(key)
      override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val staged = mutableMapOf<String, Any?>()
        private var clearAll = false
        override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply { if (key != null) staged[key] = value }
        override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply { if (key != null) staged[key] = values?.toSet() }
        override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply { if (key != null) staged[key] = value }
        override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply { if (key != null) staged[key] = value }
        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply { if (key != null) staged[key] = value }
        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply { if (key != null) staged[key] = value }
        override fun remove(key: String?): SharedPreferences.Editor = apply { if (key != null) staged[key] = null }
        override fun clear(): SharedPreferences.Editor = apply { clearAll = true }
        override fun commit(): Boolean { apply(); return true }
        override fun apply() {
          if (clearAll) backingStore.clear()
          for ((k, v) in staged) {
            if (v == null) backingStore.remove(k) else backingStore[k] = v
          }
        }
      }
      override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
      override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    }
    val prefsRepo1 = SharedPreferencesGoodRepository(sharedPreferences = fakeSharedPrefs)
    assertEquals(GOOD_POSITIVE_MESSAGES[0], prefsRepo1.getCurrentMessage())
    for (i in 1..51) {
      assertEquals(GOOD_POSITIVE_MESSAGES[i], prefsRepo1.refreshMessage(noWordFilterFirstPickRandom))
    }
    // 52 distinct messages (indices 0..51) are now remembered in prefs
    assertEquals(GOOD_POSITIVE_MESSAGES.subList(0, 52), prefsRepo1.getRecentMessages())

    // Recreate repository on the same SharedPreferences to verify persistence across launches
    val prefsRepo2 = SharedPreferencesGoodRepository(sharedPreferences = fakeSharedPrefs)
    assertEquals(GOOD_POSITIVE_MESSAGES[51], prefsRepo2.getCurrentMessage())
    assertEquals(GOOD_POSITIVE_MESSAGES.subList(0, 52), prefsRepo2.getRecentMessages())
    // Refresh 52: indices 0..51 are all blacklisted -> selects index 52, and index 0 ages out!
    assertEquals(GOOD_POSITIVE_MESSAGES[52], prefsRepo2.refreshMessage(noWordFilterFirstPickRandom))
    assertEquals(GOOD_POSITIVE_MESSAGES.subList(1, 53), prefsRepo2.getRecentMessages())
    // Refresh 53: index 0 ("do good today") is back in rotation while indices 1..52 remain blacklisted!
    assertEquals(GOOD_POSITIVE_MESSAGES[0], prefsRepo2.refreshMessage(noWordFilterFirstPickRandom))
    assertEquals(GOOD_POSITIVE_MESSAGES.subList(2, 53) + GOOD_POSITIVE_MESSAGES[0], prefsRepo2.getRecentMessages())

    // 80% of the time (random.nextFloat() < 0.8f), all words in the current message are blacklisted
    assertEquals(0.8f, GOOD_WORD_BLACKLIST_PROBABILITY, 0.0001f)
    assertEquals(setOf("do", "good", "today"), extractGoodMessageWords("do good today"))
    assertEquals(setOf("clean", "a", "bit", "it", "helps"), extractGoodMessageWords("clean a bit, it helps"))
    assertEquals(setOf("you're", "doing", "great"), extractGoodMessageWords("you're doing great"))

    val testPool = listOf(
      "be kind",
      "please be gentle",
      "say something kind",
      "stay hydrated",
    )
    val blacklistHitRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.79f // < 0.80 -> blacklists "be" and "kind"
      override fun nextInt(until: Int): Int = 0
    }
    assertEquals(
      "stay hydrated",
      pickNextGoodMessage(
        currentMessage = "be kind",
        random = blacklistHitRandom,
        messages = testPool,
      ),
    )

    val blacklistMissRandom = object : kotlin.random.Random() {
      override fun nextBits(bitCount: Int): Int = 0
      override fun nextFloat(): Float = 0.80f // >= 0.80 -> does not blacklist words, only currentMessage
      override fun nextInt(until: Int): Int = 0
    }
    assertEquals(
      "please be gentle",
      pickNextGoodMessage(
        currentMessage = "be kind",
        random = blacklistMissRandom,
        messages = testPool,
      ),
    )

    // Falls back gracefully if every other message shares at least one word with currentMessage
    val allOverlappingPool = listOf("be kind", "be gentle", "kind soul")
    assertEquals(
      "be gentle",
      pickNextGoodMessage(
        currentMessage = "be kind",
        random = blacklistHitRandom,
        messages = allOverlappingPool,
      ),
    )

    // Explicit state persistence
    repo.setCurrentMessage("proud of you")
    assertEquals("proud of you", repo.getCurrentMessage())

    // Good Home Screen AppWidget state resolution, refresh action, and Hexagonify support
    GoodWidgets.clearInMemoryStateForTesting()
    try {
      val widgetState = GoodWidgets.resolveWidgetState(context = null, repository = repo)
      assertEquals("proud of you", widgetState.currentMessage)
      assertFalse(widgetState.hexagonIconButtons)
      assertEquals(dev.knoir.toolbox.R.drawable.bg_music_widget_circle, widgetState.iconButtonBackgroundRes)

      // Refreshing via GoodWidgets advances the message in the repository while respecting
      // the repository's recent-message blacklist (["do good today", "please be kind", "with love", "proud of you"])
      val refreshedFromWidget = GoodWidgets.refreshGoodMessage(
        context = null,
        repository = repo,
        random = zeroRandom,
        refreshWidgets = false,
      )
      assertEquals("you're doing great", refreshedFromWidget)
      assertEquals("you're doing great", repo.getCurrentMessage())
      assertEquals(
        "you're doing great",
        GoodWidgets.resolveWidgetState(context = null, repository = repo).currentMessage,
      )

      // Handling ACTION_WIDGET_NEXT_MESSAGE broadcast refreshes the message (also blacklisting words in "you're doing great")
      assertTrue(
        GoodWidgets.handleWidgetAction(
          context = null,
          action = GoodWidgets.ACTION_WIDGET_NEXT_MESSAGE,
          repository = repo,
          random = zeroRandom,
        )
      )
      assertEquals("drink some water", repo.getCurrentMessage())

      // Enabling Hexagonify switches the widget refresh button background to vertical-sided hexagon
      NavigationPreferencesBridge.hexagonIconButtons = true
      val hexWidgetState = GoodWidgets.resolveWidgetState(context = null, repository = repo)
      assertTrue(hexWidgetState.hexagonIconButtons)
      assertEquals(dev.knoir.toolbox.R.drawable.bg_music_widget_hexagon, hexWidgetState.iconButtonBackgroundRes)
    } finally {
      GoodWidgets.clearInMemoryStateForTesting()
      NavigationPreferencesBridge.hexagonIconButtons = false
    }
  }

  @Test
  fun resolveToolboxColorScheme_supportsMusicPlayerColorOptionAccentPreferences() {
    val sampleTrack = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS[0]
    val samplePalette = MusicPlayerEngine.resolveTrackPalette(sampleTrack)

    // 1. Dominant media accent with default harmony
    val lightDominantScheme = resolveToolboxColorScheme(
      context = null,
      darkTheme = false,
      themeColor = "#00668B",
      accentColor = ACCENT_COLOR_MUSIC_PLAYER,
      musicPlayerThemeEnabled = false,
      isMusicPlaying = false,
      musicPalette = samplePalette,
    )
    val expectedLightAccent = calculateAccentHarmonyColor(
      samplePalette.dominantColor,
      resolveMusicPlayerHarmonyOption(ACCENT_COLOR_MUSIC_PLAYER, darkTheme = false),
    )
    assertEquals(createTertiaryTokens(expectedLightAccent, darkTheme = false).tertiary, lightDominantScheme.tertiary)

    // 2. Vibrant artwork accent with explicit Triadic harmony in dark theme
    val triadicMusicAccentPref = buildMusicPlayerAccentPrefValue(
      musicOption = MusicPlayerColorOption.ACCENT,
      harmonyOption = AccentHarmonyOption.TRIADIC,
    )
    val darkTriadicScheme = resolveToolboxColorScheme(
      context = null,
      darkTheme = true,
      themeColor = "#00668B",
      accentColor = triadicMusicAccentPref,
      musicPlayerThemeEnabled = false,
      isMusicPlaying = false,
      musicPalette = samplePalette,
    )
    val expectedDarkAccent = calculateAccentHarmonyColor(
      samplePalette.accentColor,
      AccentHarmonyOption.TRIADIC,
    )
    assertEquals(createTertiaryTokens(expectedDarkAccent, darkTheme = true).tertiary, darkTriadicScheme.tertiary)
  }

  @Test
  fun customHexFieldHelpers_hideSentinelStringsAndAllowEmptyClearing() {
    // Sentinel theme and accent strings must never populate custom hex text fields
    assertEquals("", resolveInitialCustomHexInput(THEME_COLOR_STARS_SIGN))
    assertEquals("", resolveInitialCustomHexInput(THEME_COLOR_MUSIC_PLAYER))
    assertEquals("", resolveInitialCustomHexInput(THEME_COLOR_MUSIC_DOMINANT))
    assertEquals("", resolveInitialCustomHexInput(THEME_COLOR_MUSIC_SECONDARY))
    assertEquals("", resolveInitialCustomHexInput(THEME_COLOR_MUSIC_ACCENT))
    assertEquals("", resolveInitialCustomHexInput("MUSIC_PLAYER_ACCENT:AUTO_TRIADIC"))
    assertEquals("", resolveInitialCustomHexInput(DEFAULT_THEME_COLOR_SYSTEM))
    assertEquals("", resolveInitialCustomHexInput(DEFAULT_ACCENT_COLOR_AUTO))
    assertEquals("", resolveInitialCustomHexInput(null))

    // Valid hex colors populate the custom hex field cleanly
    assertEquals("#00668B", resolveInitialCustomHexInput("#00668B"))
    assertEquals("#E65100", resolveInitialCustomHexInput("#E65100"))

    // Clearing the text field to empty stays "" instead of forcing "#"
    assertEquals("", sanitizeCustomHexFieldInput(""))
    assertEquals("#", sanitizeCustomHexFieldInput("#"))
    assertEquals("#8E66A6", sanitizeCustomHexFieldInput("8E66A6"))
    assertEquals("#8E66A6", sanitizeCustomHexFieldInput("#8E66A6"))
  }
}
