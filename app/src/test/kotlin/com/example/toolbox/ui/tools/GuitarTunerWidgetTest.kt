package com.example.toolbox.ui.tools

import android.content.Intent
import com.example.toolbox.ui.main.EXTRA_GUITAR_TUNER_OPEN_SEARCH
import com.example.toolbox.ui.main.EXTRA_GUITAR_TUNER_PRESET
import com.example.toolbox.ui.main.EXTRA_GUITAR_TUNER_REQUEST_MIC
import com.example.toolbox.ui.main.ToolboxDataRepositories
import com.example.toolbox.ui.main.exportDataToJson
import com.example.toolbox.ui.main.importDataFromJson
import com.example.toolbox.ui.main.InMemoryNavigationPreferencesRepository
import com.example.toolbox.ui.main.parseGuitarTunerOpenSearch
import com.example.toolbox.ui.main.parseGuitarTunerPresetKey
import com.example.toolbox.ui.main.parseGuitarTunerRequestMic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GuitarTunerWidgetTest {

  @Before
  fun setUp() {
    GuitarTunerWidgets.clearInMemoryStateForTesting()
    GuitarTunerEngine.clearWidgetNavigationForTesting()
  }

  @Test
  fun responsiveViewStyle_switchesBetweenCompactBarAndHeroGauge() {
    assertEquals(
      GuitarTunerWidgetViewStyle.COMPACT_BAR,
      GuitarTunerWidgets.resolveWidgetViewStyleForSize(widthDp = 260f, heightDp = 72f),
    )
    assertEquals(
      GuitarTunerWidgetViewStyle.COMPACT_BAR,
      GuitarTunerWidgets.resolveWidgetViewStyleForSize(widthDp = 320f, heightDp = 114.9f),
    )
    assertEquals(
      GuitarTunerWidgetViewStyle.HERO_GAUGE,
      GuitarTunerWidgets.resolveWidgetViewStyleForSize(widthDp = 240f, heightDp = 115f),
    )
    assertEquals(
      GuitarTunerWidgetViewStyle.HERO_GAUGE,
      GuitarTunerWidgets.resolveWidgetViewStyleForSize(widthDp = 320f, heightDp = 220f),
    )
  }

  @Test
  fun initialIdleState_usesStandardTuningAndDefaultFavorites() {
    val state = GuitarTunerWidgets.resolveWidgetState(context = null)
    assertEquals(GuitarTuningPreset.STANDARD, state.selectedPreset)
    assertTrue(state.isFavorite)
    assertEquals(
      setOf(GuitarTuningPreset.STANDARD, GuitarTuningPreset.DROP_D),
      state.favoritePresets,
    )
    assertFalse(state.isListening)
    assertFalse(state.isSignalActive)
    assertFalse(state.isInTune)
    assertEquals("TAP MIC", state.statusBadgeText)
    assertEquals("Tap string or mic", state.compactSubtitleText)
    assertEquals(0, state.selectedStringIndex)
    assertEquals("E", state.activeString.noteName)
  }

  @Test
  fun cyclePresetFromWidget_cyclesFavoritesAndFallsBackToCatalogWhenFewerThanTwoFavorites() {
    GuitarTunerWidgets.saveFavoritePresets(
      context = null,
      favorites = setOf(
        GuitarTuningPreset.STANDARD,
        GuitarTuningPreset.DROP_D,
        GuitarTuningPreset.DADGAD,
      ),
    )

    // Forward through starred favorites in catalog order: Standard -> Drop D -> DADGAD -> Standard
    assertEquals(
      GuitarTuningPreset.DROP_D,
      GuitarTunerWidgets.cyclePresetFromWidget(context = null, direction = 1),
    )
    assertEquals(
      GuitarTuningPreset.DADGAD,
      GuitarTunerWidgets.cyclePresetFromWidget(context = null, direction = 1),
    )
    assertEquals(
      GuitarTuningPreset.STANDARD,
      GuitarTunerWidgets.cyclePresetFromWidget(context = null, direction = 1),
    )
    // Backward wraps to DADGAD
    assertEquals(
      GuitarTuningPreset.DADGAD,
      GuitarTunerWidgets.cyclePresetFromWidget(context = null, direction = -1),
    )

    // With only 1 favorite starred, < / > falls back to all 22 presets so arrows never stall
    GuitarTunerWidgets.saveSelectedPreset(context = null, preset = GuitarTuningPreset.STANDARD)
    GuitarTunerWidgets.saveFavoritePresets(context = null, favorites = setOf(GuitarTuningPreset.STANDARD))
    assertEquals(
      GuitarTuningPreset.entries.size,
      GuitarTunerWidgets.resolveCyclePool(setOf(GuitarTuningPreset.STANDARD)).size,
    )
    assertEquals(
      GuitarTuningPreset.HALF_STEP_DOWN,
      GuitarTunerWidgets.cyclePresetFromWidget(context = null, direction = 1),
    )
    assertEquals(
      GuitarTuningPreset.STANDARD,
      GuitarTunerWidgets.cyclePresetFromWidget(context = null, direction = -1),
    )
    assertEquals(
      GuitarTuningPreset.entries.last(),
      GuitarTunerWidgets.cyclePresetFromWidget(context = null, direction = -1),
    )
  }

  @Test
  fun toggleFavoriteAndStringSelection_updatesWidgetState() {
    GuitarTunerWidgets.saveSelectedPreset(context = null, preset = GuitarTuningPreset.OPEN_G)
    assertFalse(GuitarTunerWidgets.resolveWidgetState(context = null).isFavorite)

    val nowFav = GuitarTunerWidgets.toggleFavoriteFromWidget(context = null)
    assertTrue(nowFav)
    assertTrue(GuitarTunerWidgets.resolveWidgetState(context = null).isFavorite)

    val spec = GuitarTunerWidgets.selectAndPlayStringFromWidget(
      context = null,
      stringIndex = 5, // 1st string in Open G is D4 (293.66 Hz)
      playAudio = false,
    )
    assertEquals(1, spec.stringNumber)
    assertEquals("D", spec.noteName)

    val stateAfterTap = GuitarTunerWidgets.resolveWidgetState(context = null)
    assertEquals(5, stateAfterTap.selectedStringIndex)
    assertEquals("1st D · 294 Hz", stateAfterTap.compactSubtitleText)
  }

  @Test
  fun liveMicrophonePitchReadings_formatListeningFlatSharpAndInTuneStates() {
    // 1. Listening without active signal
    GuitarTunerWidgets.applyLivePitchReading(isListening = true, isSignalActive = false)
    val listeningState = GuitarTunerWidgets.resolveWidgetState(context = null)
    assertTrue(listeningState.isListening)
    assertFalse(listeningState.isSignalActive)
    assertFalse(listeningState.isInTune)
    assertEquals("LISTENING", listeningState.statusBadgeText)
    assertEquals("Listening for strings…", listeningState.compactSubtitleText)

    // 2. Flat reading on 5th string (A2 = 110 Hz, -11 cents)
    GuitarTunerWidgets.applyLivePitchReading(
      isListening = true,
      isSignalActive = true,
      stringIndex = 1,
      centsOffset = -11.2f,
      detectedFrequencyHz = 109.3,
    )
    val flatState = GuitarTunerWidgets.resolveWidgetState(context = null)
    assertTrue(flatState.isSignalActive)
    assertFalse(flatState.isInTune)
    assertEquals("FLAT (♭)", flatState.statusBadgeText)
    assertEquals("5th A · -11 ¢", flatState.compactSubtitleText)

    // 3. Sharp reading on 5th string (+18 cents)
    GuitarTunerWidgets.applyLivePitchReading(
      isListening = true,
      isSignalActive = true,
      stringIndex = 1,
      centsOffset = 18.4f,
      detectedFrequencyHz = 111.2,
    )
    val sharpState = GuitarTunerWidgets.resolveWidgetState(context = null)
    assertFalse(sharpState.isInTune)
    assertEquals("SHARP (♯)", sharpState.statusBadgeText)
    assertEquals("5th A · +18 ¢", sharpState.compactSubtitleText)

    // 4. In Tune within ±GUITAR_TUNER_IN_TUNE_CENTS (±3.0 cents)
    GuitarTunerWidgets.applyLivePitchReading(
      isListening = true,
      isSignalActive = true,
      stringIndex = 1,
      centsOffset = -1.6f,
      detectedFrequencyHz = 109.9,
    )
    val inTuneState = GuitarTunerWidgets.resolveWidgetState(context = null)
    assertTrue(inTuneState.isInTune)
    assertEquals("IN TUNE", inTuneState.statusBadgeText)
    assertEquals("5th A · IN TUNE", inTuneState.compactSubtitleText)

    // 5. Stop listening returns cleanly to idle TAP MIC
    GuitarTunerWidgets.stopListeningSession(context = null)
    val stoppedState = GuitarTunerWidgets.resolveWidgetState(context = null)
    assertFalse(stoppedState.isListening)
    assertFalse(stoppedState.isSignalActive)
    assertEquals("TAP MIC", stoppedState.statusBadgeText)
  }

  @Test
  fun widgetNavigationRequestAndBackupRoundTrip_preserveSelectedPreset() {
    GuitarTunerEngine.requestWidgetNavigation(
      preset = GuitarTuningPreset.DADGAD,
      openSearch = true,
      requestMicPermission = true,
    )
    val pending = GuitarTunerEngine.pendingWidgetNavigation
    assertNotNull(pending)
    assertEquals(GuitarTuningPreset.DADGAD, pending?.preset)
    assertTrue(pending?.openSearch == true)
    assertTrue(pending?.requestMicPermission == true)
    GuitarTunerEngine.consumeWidgetNavigation(pending!!.sequence)
    assertNull(GuitarTunerEngine.pendingWidgetNavigation)

    // Backup & restore round-trip for selectedPreset + favoritePresets
    val sourceTunerRepo = InMemoryGuitarTunerRepository(
      initialFavorites = setOf(GuitarTuningPreset.DROP_C, GuitarTuningPreset.OPEN_D),
      initialSelectedPreset = GuitarTuningPreset.DROP_C,
    )
    val json = exportDataToJson(
      repositories = ToolboxDataRepositories(guitarTunerRepository = sourceTunerRepo),
    )

    val targetTunerRepo = InMemoryGuitarTunerRepository()
    val imported = importDataFromJson(
      jsonString = json,
      repositories = ToolboxDataRepositories(guitarTunerRepository = targetTunerRepo),
    )
    assertTrue(imported)
    assertEquals(GuitarTuningPreset.DROP_C, targetTunerRepo.loadSelectedPreset())
    assertEquals(
      setOf(GuitarTuningPreset.DROP_C, GuitarTuningPreset.OPEN_D),
      targetTunerRepo.loadFavoritePresets(),
    )

    // Null-intent safety on shortcut parser helpers
    val nullIntent: Intent? = null
    assertNull(parseGuitarTunerPresetKey(nullIntent))
    assertFalse(parseGuitarTunerOpenSearch(nullIntent))
    assertFalse(parseGuitarTunerRequestMic(nullIntent))
    assertEquals("6th", GuitarTunerWidgets.formatOrdinalStringNumber(6))
    assertEquals("3rd", GuitarTunerWidgets.formatOrdinalStringNumber(3))
    assertEquals("2nd", GuitarTunerWidgets.formatOrdinalStringNumber(2))
    assertEquals("1st", GuitarTunerWidgets.formatOrdinalStringNumber(1))
    assertEquals("+5 ¢", GuitarTunerWidgets.formatSignedCents(4.7f))
    assertEquals("0 ¢", GuitarTunerWidgets.formatSignedCents(0.2f))
    assertEquals("-8 ¢", GuitarTunerWidgets.formatSignedCents(-8.1f))
    assertEquals(EXTRA_GUITAR_TUNER_PRESET, "extra_guitar_tuner_preset")
    assertEquals(EXTRA_GUITAR_TUNER_OPEN_SEARCH, "extra_guitar_tuner_open_search")
    assertEquals(EXTRA_GUITAR_TUNER_REQUEST_MIC, "extra_guitar_tuner_request_mic")
  }
}
