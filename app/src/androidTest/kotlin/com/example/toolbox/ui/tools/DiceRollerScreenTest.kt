package com.example.toolbox.ui.tools

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.example.toolbox.ui.theme.ToolboxTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DiceRollerScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @OptIn(ExperimentalMaterial3Api::class)
  @Test
  fun testSaveAndLoadButtons_layoutAndFunctionality() {
    val initialSaved = mutableListOf<SavedDiceRoll>()

    composeTestRule.setContent {
      ToolboxTheme {
        DiceRollerScreen(
          initialSheetValue = SheetValue.PartiallyExpanded,
          initialHistory = emptyList(),
          initialSavedRolls = initialSaved,
          onSaveRolls = { updated ->
            initialSaved.clear()
            initialSaved.addAll(updated)
          },
        )
      }
    }

    // 1. Verify Save and Load buttons are displayed
    val saveButton = composeTestRule.onNodeWithTag("dice_roller_save_button")
    val loadButton = composeTestRule.onNodeWithTag("dice_roller_load_button")
    val rollButton = composeTestRule.onNodeWithTag("dice_roller_roll_button")

    saveButton.assertIsDisplayed()
    loadButton.assertIsDisplayed()
    rollButton.assertIsDisplayed()

    // 2. Verify Load button is to the left of the Roll button, and Roll is to the left of Save
    val rollBounds = rollButton.getUnclippedBoundsInRoot()
    val saveBounds = saveButton.getUnclippedBoundsInRoot()
    val loadBounds = loadButton.getUnclippedBoundsInRoot()

    assertTrue("Load button should be to the left of Roll button", loadBounds.left < rollBounds.left)
    assertTrue("Roll button should be to the left of Save button", rollBounds.left < saveBounds.left)

    // 3. Click Save button to open save roll dialog
    saveButton.performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Save Roll").assertIsDisplayed()
    composeTestRule.onNodeWithTag("save_roll_name_input").assertIsDisplayed()

    // Type a name for the roll
    composeTestRule.onNodeWithTag("save_roll_name_input").performTextInput("Fireball")
    composeTestRule.waitForIdle()

    // Click confirm to save
    composeTestRule.onNodeWithTag("save_roll_confirm_button").performClick()
    composeTestRule.waitForIdle()

    // 4. Click Load button to open saved rolls sheet
    loadButton.performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("saved_rolls_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithText("Fireball").assertIsDisplayed()

    // 5. Tap on the saved roll to roll it and dismiss sheet
    composeTestRule.onNodeWithText("Fireball").performClick()
    composeTestRule.waitForIdle()

    // Sheet should be dismissed and label displayed top center on the hero card
    composeTestRule.onNodeWithTag("saved_rolls_sheet").assertDoesNotExist()
    composeTestRule.onNodeWithTag("dice_roller_hero_label").assertIsDisplayed()
    composeTestRule.onNodeWithText("Fireball").assertIsDisplayed()
  }

  @OptIn(ExperimentalMaterial3Api::class)
  @Test
  fun testToolbarSpellSearch_rollsSpellDisplaysTopCenterLabelAndPrefillsSaveDialog() {
    val savedList = mutableListOf<SavedDiceRoll>()

    composeTestRule.setContent {
      ToolboxTheme {
        DiceRollerScreen(
          initialSheetValue = SheetValue.PartiallyExpanded,
          initialHistory = emptyList(),
          initialSavedRolls = savedList,
          onSaveRolls = { updated ->
            savedList.clear()
            savedList.addAll(updated)
          },
        )
      }
    }

    // 1. Verify top toolbar and search button are displayed
    composeTestRule.onNodeWithTag("dice_roller_top_bar").assertIsDisplayed()
    composeTestRule.onNodeWithText("Dice").assertIsDisplayed()
    composeTestRule.onNodeWithTag("toggle_search_bar_button").assertIsDisplayed()

    // 2. Tap search button to switch to D&D spell search view
    composeTestRule.onNodeWithTag("toggle_search_bar_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("toolbar_search_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dice_roller_spell_search_view").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dice_roller_hero_card").assertDoesNotExist()

    // 3. Common spells are displayed; filter by "Magic" and tap on "Magic Missile"
    composeTestRule.onNodeWithText("Fireball").assertIsDisplayed()
    composeTestRule.onNodeWithText("Magic Missile").assertIsDisplayed()
    composeTestRule.onNodeWithTag("spell_search_input").performTextInput("Magic")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Magic Missile").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // 4. Verify returned to roll view, rolled the spell (3d4 + 3), and label is displayed top center on hero card
    composeTestRule.onNodeWithTag("dice_roller_spell_search_view").assertDoesNotExist()
    val heroCard = composeTestRule.onNodeWithTag("dice_roller_hero_card")
    val heroLabel = composeTestRule.onNodeWithTag("dice_roller_hero_label")
    heroCard.assertIsDisplayed()
    heroLabel.assertIsDisplayed()
    composeTestRule.onNodeWithText("Magic Missile").assertIsDisplayed()
    composeTestRule.onNodeWithText("Roll 3d4 + 3").assertIsDisplayed()

    val heroBounds = heroCard.getUnclippedBoundsInRoot()
    val labelBounds = heroLabel.getUnclippedBoundsInRoot()
    val heroCenterX = (heroBounds.left + heroBounds.right) / 2
    val labelCenterX = (labelBounds.left + labelBounds.right) / 2
    val heroCenterY = (heroBounds.top + heroBounds.bottom) / 2
    val labelCenterY = (labelBounds.top + labelBounds.bottom) / 2

    // Label is horizontally centered and in the top portion of the hero card
    assertTrue(
      "Label should be horizontally centered on hero card",
      kotlin.math.abs(heroCenterX.value - labelCenterX.value) < 12f,
    )
    assertTrue(
      "Label should be in the top portion of hero card",
      labelCenterY < heroCenterY,
    )

    // 5. Hitting the Save button prefills the save dialog with the roll label
    composeTestRule.onNodeWithTag("dice_roller_save_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Save Roll").assertIsDisplayed()
    composeTestRule.onNodeWithText("Magic Missile").assertIsDisplayed()

    // Confirming save immediately saves with the prefilled label and links to the spell
    composeTestRule.onNodeWithTag("save_roll_confirm_button").performClick()
    composeTestRule.waitForIdle()

    assertTrue(
      savedList.any {
        it.name == "Magic Missile" && it.notation == "3d4 + 3" && it.spellId == "magic_missile"
      },
    )
  }

  @OptIn(ExperimentalMaterial3Api::class)
  @Test
  fun testSpellInfoButtonAndModal_fromSpellbookAndSavedRolls() {
    val savedList = mutableListOf<SavedDiceRoll>()

    composeTestRule.setContent {
      ToolboxTheme {
        DiceRollerScreen(
          initialSheetValue = SheetValue.PartiallyExpanded,
          initialHistory = emptyList(),
          initialSavedRolls = savedList,
          onSaveRolls = { updated ->
            savedList.clear()
            savedList.addAll(updated)
          },
        )
      }
    }

    // 1. Initially, hero card shows "TAP TO ROLL" and no spell info button
    composeTestRule.onNodeWithText("TAP TO ROLL").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dice_roller_hero_spell_info_button").assertDoesNotExist()

    // 2. Roll Fireball from spellbook -> TAP TO ROLL is replaced by the info icon button
    composeTestRule.onNodeWithTag("toggle_search_bar_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("spell_search_input").performTextInput("Fireball")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("spell_card_fireball").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("TAP TO ROLL").assertDoesNotExist()
    val infoBtn = composeTestRule.onNodeWithTag("dice_roller_hero_spell_info_button")
    infoBtn.assertIsDisplayed()

    // 3. Tap info icon button -> opens modal with Fireball spell information
    infoBtn.performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("spell_info_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithText("Fireball").assertIsDisplayed()
    composeTestRule.onNodeWithText("Range: 150 feet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("spell_info_close_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("spell_info_dialog").assertDoesNotExist()

    // 4. Save Fireball without changing the name -> stays linked to fireball
    composeTestRule.onNodeWithTag("dice_roller_save_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("save_roll_confirm_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("fireball", savedList.first().spellId)

    // 5. Save again AFTER changing the name -> unlinks spellId and hides info icon button
    composeTestRule.onNodeWithTag("dice_roller_save_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithContentDescription("Clear text").performClick()
    composeTestRule.onNodeWithTag("save_roll_name_input").performTextInput("Custom Blast")
    composeTestRule.onNodeWithTag("save_roll_confirm_button").performClick()
    composeTestRule.waitForIdle()

    val renamedRoll = savedList.first { it.name == "Custom Blast" }
    assertNull(renamedRoll.spellId)
    composeTestRule.onNodeWithTag("dice_roller_hero_spell_info_button").assertDoesNotExist()

    // 6. Roll the linked Fireball preset from Saved Rolls -> info icon button reappears and opens modal
    composeTestRule.onNodeWithTag("dice_roller_load_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Fireball").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("dice_roller_hero_spell_info_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("spell_info_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithText("Fireball").assertIsDisplayed()
    composeTestRule.onNodeWithTag("spell_info_close_button").performClick()
    composeTestRule.waitForIdle()

    // 7. Selecting another die clears the selected spell label and info button from the hero card
    composeTestRule.onNodeWithTag("dice_roller_hero_label").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dice_roller_hero_spell_info_button").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("d20").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dice_roller_hero_label").assertDoesNotExist()
    composeTestRule.onNodeWithTag("dice_roller_hero_spell_info_button").assertDoesNotExist()
  }

  @OptIn(ExperimentalMaterial3Api::class)
  @Test
  fun testSearchPanel_weaponsFilterAndBottomRightAttributionFabModal() {
    composeTestRule.setContent {
      ToolboxTheme {
        DiceRollerScreen(
          initialSheetValue = SheetValue.PartiallyExpanded,
          initialHistory = emptyList(),
          initialSavedRolls = emptyList(),
        )
      }
    }

    // 1. Open search view
    composeTestRule.onNodeWithTag("toggle_search_bar_button").performClick()
    composeTestRule.waitForIdle()

    val searchView = composeTestRule.onNodeWithTag("dice_roller_spell_search_view")
    val infoFab = composeTestRule.onNodeWithTag("srd_attribution_fab")
    searchView.assertIsDisplayed()
    infoFab.assertIsDisplayed()

    // 2. Verify info FAB is positioned at the bottom right of the search panel
    val searchBounds = searchView.getUnclippedBoundsInRoot()
    val fabBounds = infoFab.getUnclippedBoundsInRoot()
    val searchCenterX = (searchBounds.left + searchBounds.right) / 2
    val searchCenterY = (searchBounds.top + searchBounds.bottom) / 2
    val fabCenterX = (fabBounds.left + fabBounds.right) / 2
    val fabCenterY = (fabBounds.top + fabBounds.bottom) / 2

    assertTrue("Info FAB should be on the right side of the search panel", fabCenterX > searchCenterX)
    assertTrue("Info FAB should be in the bottom portion of the search panel", fabCenterY > searchCenterY)

    // 3. Click the info FAB to open the SRD 5.2.1 CC-BY-4.0 attribution modal
    infoFab.performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("srd_attribution_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithText("SRD 5.2.1 Attribution").assertIsDisplayed()
    composeTestRule.onNodeWithTag("srd_attribution_text").assertIsDisplayed()
    composeTestRule.onNodeWithText(DndSpellCatalog.SRD_ATTRIBUTION_TEXT).assertIsDisplayed()

    // 4. Close attribution dialog
    composeTestRule.onNodeWithTag("srd_attribution_close_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("srd_attribution_dialog").assertDoesNotExist()

    // 5. Filter by Weapons category pill and roll Greatsword (2d6)
    composeTestRule.onNodeWithTag("spell_category_chip_WEAPONS").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("spell_search_input").performTextInput("Greatsword")
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Greatsword").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("dice_roller_hero_label").assertIsDisplayed()
    composeTestRule.onNodeWithText("Greatsword").assertIsDisplayed()
    composeTestRule.onNodeWithText("Roll 2d6").assertIsDisplayed()
  }

  @OptIn(ExperimentalMaterial3Api::class)
  @Test
  fun testHoldToRepeatAndModifierMax40() {
    composeTestRule.setContent {
      ToolboxTheme {
        DiceRollerScreen(
          initialSheetValue = SheetValue.PartiallyExpanded,
          initialHistory = emptyList(),
          initialSavedRolls = emptyList(),
        )
      }
    }

    // Press and hold "Increase Modifier" to reach the maximum of +40
    val increaseModButton = composeTestRule.onNodeWithContentDescription("Increase Modifier")
    increaseModButton.performTouchInput {
      down(center)
      advanceEventTime(4000L)
      up()
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("+40").assertIsDisplayed()

    // Press and hold "Increase Dice Count" to increase count via hold
    val increaseCountButton = composeTestRule.onNodeWithContentDescription("Increase Dice Count")
    increaseCountButton.performTouchInput {
      down(center)
      advanceEventTime(2000L)
      up()
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("20d20").assertIsDisplayed()
  }

  @OptIn(ExperimentalMaterial3Api::class)
  @Test
  fun testAdvantageSelector_hexagonifiedWhenEnabled() {
    composeTestRule.setContent {
      ToolboxTheme(hexagonIconButtons = true) {
        DiceRollerScreen(
          initialSheetValue = SheetValue.PartiallyExpanded,
          initialHistory = emptyList(),
          initialSavedRolls = emptyList(),
        )
      }
    }

    val selectorNode = composeTestRule.onNodeWithTag("dice_roller_advantage_selector")
    selectorNode.assertIsDisplayed()
    val disBtn = composeTestRule.onNodeWithTag("dice_roller_mode_disadvantage")
    val normBtn = composeTestRule.onNodeWithTag("dice_roller_mode_normal")
    val advBtn = composeTestRule.onNodeWithTag("dice_roller_mode_advantage")

    disBtn.assertIsDisplayed().assertIsNotSelected()
    normBtn.assertIsDisplayed().assertIsSelected()
    advBtn.assertIsDisplayed().assertIsNotSelected()

    val outerBounds = selectorNode.getUnclippedBoundsInRoot()
    val disBounds = disBtn.getUnclippedBoundsInRoot()
    val advBounds = advBtn.getUnclippedBoundsInRoot()
    assertTrue("Leftmost segment should be nested inside unified outer selector", disBounds.left > outerBounds.left)
    assertTrue("Rightmost segment should be nested inside unified outer selector", advBounds.right < outerBounds.right)

    advBtn.performClick()
    composeTestRule.waitForIdle()
    advBtn.assertIsSelected()
    normBtn.assertIsNotSelected()
    composeTestRule.onNodeWithText("Roll 1d20 (Adv)").assertIsDisplayed()

    disBtn.performClick()
    composeTestRule.waitForIdle()
    disBtn.assertIsSelected()
    advBtn.assertIsNotSelected()
    composeTestRule.onNodeWithText("Roll 1d20 (Dis)").assertIsDisplayed()
  }

  @OptIn(ExperimentalMaterial3Api::class)
  @Test
  fun testSearchPanel_attributionFabFloatsAboveKeyboard() {
    var isKeyboardOpen by mutableStateOf(false)

    composeTestRule.setContent {
      val simulatedImePx = if (isKeyboardOpen) {
        with(LocalDensity.current) { 280.dp.roundToPx() }
      } else {
        0
      }
      ToolboxTheme {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 118.dp),
        ) {
          DiceRollerScreen(
            initialSheetValue = SheetValue.PartiallyExpanded,
            initialHistory = emptyList(),
            initialSavedRolls = emptyList(),
            imeBottomInsetOverridePx = simulatedImePx,
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("toggle_search_bar_button").performClick()
    composeTestRule.waitForIdle()

    val rootHeightDp = composeTestRule.onRoot().getUnclippedBoundsInRoot().bottom.value
    val fabNode = composeTestRule.onNodeWithTag("srd_attribution_fab")
    fabNode.assertIsDisplayed()

    val fabBottomClosed = fabNode.getUnclippedBoundsInRoot().bottom.value
    assertEquals(
      "With keyboard closed, attribution FAB should sit 16.dp above the 118.dp bottom dock",
      rootHeightDp - 118f - 16f,
      fabBottomClosed,
      2f,
    )

    isKeyboardOpen = true
    composeTestRule.waitForIdle()

    fabNode.assertIsDisplayed()
    val fabBottomOpen = fabNode.getUnclippedBoundsInRoot().bottom.value
    assertEquals(
      "With keyboard open (280.dp), attribution FAB should float 16.dp above the keyboard",
      rootHeightDp - 280f - 16f,
      fabBottomOpen,
      2f,
    )
    assertTrue("Attribution FAB should move up when keyboard opens", fabBottomOpen < fabBottomClosed)
  }

  @OptIn(ExperimentalMaterial3Api::class)
  @Test
  fun testIntegratedRollHistoryPanel_keepsControlsLiveLikeMusicQueue() {
    composeTestRule.setContent {
      ToolboxTheme {
        DiceRollerScreen(
          initialSheetValue = SheetValue.PartiallyExpanded,
          initialHistory = emptyList(),
          initialSavedRolls = emptyList(),
        )
      }
    }

    // 1. Collapsed state: hero card is displayed, history panel is hidden, grab handle is visible
    composeTestRule.onNodeWithTag("dice_roller_hero_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dice_history_panel").assertDoesNotExist()
    val toggleHandle = composeTestRule.onNodeWithTag("dice_history_panel_toggle")
    val rollButton = composeTestRule.onNodeWithTag("dice_roller_roll_button")
    toggleHandle.assertIsDisplayed()
    rollButton.assertIsDisplayed()

    val rollTopCollapsed = rollButton.getUnclippedBoundsInRoot().top.value

    // 2. Expand Roll History via the integrated grab handle
    toggleHandle.performClick()
    composeTestRule.waitForIdle()

    // Hero card smoothly slides away while Roll button and controls shift up and stay interactive above History
    composeTestRule.onNodeWithTag("dice_roller_hero_card").assertDoesNotExist()
    val historyPanel = composeTestRule.onNodeWithTag("dice_history_panel")
    historyPanel.assertIsDisplayed()
    rollButton.assertIsDisplayed()

    val rollBoundsExpanded = rollButton.getUnclippedBoundsInRoot()
    val historyBoundsExpanded = historyPanel.getUnclippedBoundsInRoot()
    assertTrue(
      "Roll button should move upward as history expands underneath it",
      rollBoundsExpanded.top.value < rollTopCollapsed,
    )
    assertTrue(
      "History panel should sit beneath the live Roll button rather than covering it",
      historyBoundsExpanded.top.value >= rollBoundsExpanded.bottom.value,
    )

    // 3. Roll dice live while Roll History is open -> new roll appears immediately in the history list
    rollButton.performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dice_history_item_1").assertIsDisplayed()

    // Switch die to d8 and roll again while History remains open
    composeTestRule.onNodeWithContentDescription("d8").performClick()
    composeTestRule.waitForIdle()
    rollButton.performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dice_history_item_2").assertIsDisplayed()

    // 4. Tapping an earlier history item cues its die configuration back into the live Roll button
    composeTestRule.onNodeWithTag("dice_history_item_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Roll 1d20").assertIsDisplayed()

    // 5. Collapse Roll History -> hero card returns seamlessly
    toggleHandle.performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dice_history_panel").assertDoesNotExist()
    composeTestRule.onNodeWithTag("dice_roller_hero_card").assertIsDisplayed()
  }
}
