package dev.knoir.toolbox.ui.settings

import dev.knoir.toolbox.ui.main.AppPermission
import dev.knoir.toolbox.ui.main.CategorySortingOption
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.ToolCategory
import dev.knoir.toolbox.ui.main.ToolSortOrder
import dev.knoir.toolbox.ui.main.ToolSortingOption
import dev.knoir.toolbox.ui.tools.OpenSourceAttributions
import dev.knoir.toolbox.ui.tools.createToolboxAppSettingsConfig
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertTrue
import org.junit.Test

class AppSettingsConfigTest {

  @Test
  fun fullToolboxConfig_enablesAllMultiToolAndDynamicThemeCapabilities() {
    val config = createToolboxAppSettingsConfig()

    assertEquals("Toolbox", config.appName)
    assertTrue(config.isMultiTool)
    assertFalse(config.isSingleTool)
    assertTrue(config.supportsNavigationAndTools)
    assertTrue(config.supportsCategorySorting)
    assertTrue(config.supportsStarSignTheme)
    assertTrue(config.supportsSystemMediaTheme)
    assertTrue(config.supportsPermissions)
    assertTrue(config.backupProvider.canBackupData)
    assertTrue(config.toolStorageProvider.descriptorFor(Tool.MUSIC)?.hasCache == true)
    assertTrue(config.toolStorageProvider.descriptorFor(Tool.MUSIC)?.hasDataBackup == true)
    assertNull(config.toolStorageProvider.descriptorFor(Tool.CALCULATOR))
    assertEquals(AppPermission.entries.size, config.permissions.size)
    assertEquals(OpenSourceAttributions.all.size, config.attributions.size)
    assertFalse(Tool.SETTINGS in config.configurableTools)
  }

  @Test
  fun productivityBundle_singleCategoryMultiToolConfig_adaptsSortingPermissionsAndAttributions() {
    val config = AppSettingsConfig.forAppModule(
      appName = "Productivity",
      availableTools = listOf(Tool.NOTES, Tool.TODO_LIST, Tool.CALENDAR),
    )

    assertEquals("Productivity", config.appName)
    assertTrue(config.isMultiTool)
    assertFalse(config.isSingleTool)
    assertTrue(config.supportsNavigationAndTools)
    // All 3 tools belong to ToolCategory.PRODUCTIVITY -> no Categories sort mode or accordions
    assertFalse(config.supportsCategorySorting)
    assertEquals(listOf(ToolCategory.PRODUCTIVITY), config.availableCategories)

    // Capability-driven dynamic themes disabled unless provided
    assertFalse(config.supportsStarSignTheme)
    assertFalse(config.supportsSystemMediaTheme)

    // Permissions strictly scoped to Notes, To Do, Calendar
    assertEquals(
      setOf(
        AppPermission.CALENDAR,
        AppPermission.POST_NOTIFICATIONS,
        AppPermission.SCHEDULE_EXACT_ALARM,
        AppPermission.VIBRATE,
        AppPermission.RECEIVE_BOOT_COMPLETED,
      ),
      config.permissions.toSet(),
    )
    assertFalse(AppPermission.CAMERA in config.permissions)
    assertFalse(AppPermission.BLUETOOTH in config.permissions)
    assertFalse(AppPermission.STORAGE in config.permissions)
    assertFalse(AppPermission.NOTIFICATION_LISTENER in config.permissions)

    // Calendar permission tool list excludes Search since Search isn't in Productivity
    assertEquals(listOf(Tool.CALENDAR), config.toolsUsingPermission(AppPermission.CALENDAR))

    // Only core app-wide attributions (no FFmpeg, ONNX, Whisper, SRD 5.2.1)
    assertTrue(config.attributions.all { it.isCoreAppWide })
    assertEquals("productivity_settings_backup.json", config.backupProvider.settingsBackupFilename)
    assertFalse(config.backupProvider.canBackupData)
  }

  @Test
  fun cameraStandaloneApp_hidesNavigationSubpageAndScopesPermissionsAndAttributions() {
    val config = AppSettingsConfig.forAppModule(
      appName = "Camera",
      availableTools = listOf(Tool.CAMERA),
    )

    assertTrue(config.isSingleTool)
    assertFalse(config.isMultiTool)
    assertFalse(config.supportsNavigationAndTools)
    assertFalse(config.supportsCategorySorting)
    assertNull(config.coerceSubpage(SettingsSubpage.NAVIGATION_AND_TOOLS))
    assertEquals(SettingsSubpage.APPEARANCE, config.coerceSubpage(SettingsSubpage.APPEARANCE))

    // Permissions scoped to Camera + Microphone
    assertEquals(
      setOf(AppPermission.CAMERA, AppPermission.RECORD_AUDIO),
      config.permissions.toSet(),
    )
    // Per-tool breakdown omitted in 1-tool standalone mode
    assertTrue(config.toolsUsingPermission(AppPermission.CAMERA).isEmpty())

    // Camera attributions include ONNX, PaddleOCR, YOLOX, MobileNetV4, ZXing + core
    val attributionIds = config.attributions.map { it.id }.toSet()
    assertTrue("onnxruntime" in attributionIds)
    assertTrue("paddleocr" in attributionIds)
    assertTrue("yolox" in attributionIds)
    assertTrue("mobilenetv4" in attributionIds)
    assertTrue("zxing" in attributionIds)
    assertFalse("ffmpeg" in attributionIds)
    assertFalse("srd_5_2_1" in attributionIds)
  }

  @Test
  fun musicStandaloneApp_withSystemMediaProvider_enablesMediaThemeAndNotificationListener() {
    val config = AppSettingsConfig.forAppModule(
      appName = "Music",
      availableTools = listOf(Tool.MUSIC),
      systemMediaThemeProvider = {
        SystemMediaThemeSource(
          isPlaying = false,
          isListenerEnabled = true,
          isExternalMediaApp = false,
          activeTrackSummary = null,
          playingStatusSummary = null,
          swatches = emptyList(),
        )
      },
    )

    assertTrue(config.isSingleTool)
    assertTrue(config.supportsSystemMediaTheme)
    assertFalse(config.supportsStarSignTheme)
    assertTrue(AppPermission.NOTIFICATION_LISTENER in config.permissions)
    assertTrue(AppPermission.POST_NOTIFICATIONS in config.permissions)
    assertFalse(AppPermission.CAMERA in config.permissions)
  }

  @Test
  fun boardGamesBundle_hasZeroSensitivePermissionsAndIncludesSrdAttribution() {
    val config = AppSettingsConfig.forAppModule(
      appName = "Board Games",
      availableTools = listOf(Tool.CHESS, Tool.CHECKERS, Tool.TIC_TAC_TOE, Tool.DICE_ROLLER),
    )

    assertTrue(config.isMultiTool)
    // Games + Misc -> 2 categories
    assertTrue(config.supportsCategorySorting)
    assertEquals(listOf(AppPermission.VIBRATE), config.permissions)
    assertTrue(config.attributions.any { it.id == "srd_5_2_1" })
    assertFalse(config.attributions.any { it.id == "onnxruntime" })
    assertEquals("board_games_settings_backup.json", config.backupProvider.settingsBackupFilename)
  }

  @Test
  fun navigationToolsHubSummary_fallsBackFromCategoriesToManualOnSingleCategoryBundle() {
    val singleCatConfig = AppSettingsConfig.forAppModule(
      appName = "Productivity",
      availableTools = listOf(Tool.NOTES, Tool.TODO_LIST, Tool.CALENDAR),
    )
    val summary = buildNavigationToolsHubSummary(
      config = singleCatConfig,
      toolSorting = ToolSortingOption.TOOL_CATEGORIES,
      toolSortOrder = ToolSortOrder.ASCENDING,
      categorySorting = CategorySortingOption.MANUAL,
      toolsPerRow = 3,
    )
    assertEquals("Manual • 3 per row", summary)
  }
}
