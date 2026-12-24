package dev.knoir.toolbox.ui.tools

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.ui.theme.ToolboxTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NotesScreenTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun notesScreen_emptyStateDisplaysAndCanCreateTextNote() {
    val repo = InMemoryNotesRepository()
    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }

    composeTestRule.onNodeWithTag("notes_empty_state").assertIsDisplayed()
    val quickCaptureClosedBounds = composeTestRule.onNodeWithTag("notes_quick_capture_card").fetchSemanticsNode().boundsInRoot
    val pinBounds = composeTestRule.onNodeWithTag("new_pin_note_button").fetchSemanticsNode().boundsInRoot
    val checklistBounds = composeTestRule.onNodeWithTag("new_checklist_button").fetchSemanticsNode().boundsInRoot
    assertTrue("Pin and checklist buttons should not overlap", pinBounds.right <= checklistBounds.left)
    assertEquals(pinBounds.width, checklistBounds.width, 1f)
    assertEquals(pinBounds.height, checklistBounds.height, 1f)

    composeTestRule.onNodeWithTag("take_a_note_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("add_note_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("editor_save_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_pin_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_checklist_toggle").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_archive_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_copy_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_delete_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_title_input").assertIsFocused()
    composeTestRule.onNodeWithTag("editor_title_input").performTextInput("Trail Mix Recipe")
    composeTestRule.onNodeWithTag("editor_content_input").performTextInput("Almonds, cashews, dark chocolate")
    composeTestRule.onNodeWithTag("editor_timestamp").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_color_PEACH").performClick()
    composeTestRule.onNodeWithTag("new_pin_note_button").performClick()
    composeTestRule.onNodeWithTag("editor_toggle_label_picker").performClick()
    composeTestRule.waitForIdle()
    val labelInputCardBounds = composeTestRule.onNodeWithTag("editor_new_label_input_card").fetchSemanticsNode().boundsInRoot
    val addLabelButtonBounds = composeTestRule.onNodeWithTag("editor_add_label_confirm", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    val labelIconBounds = composeTestRule.onNodeWithTag("editor_new_label_icon", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    assertEquals("Add label input should have the same height as the Take a note input", quickCaptureClosedBounds.height, labelInputCardBounds.height, 2f)
    assertTrue("Plus button should be inside input", addLabelButtonBounds.left >= labelInputCardBounds.left && addLabelButtonBounds.right <= labelInputCardBounds.right)
    assertTrue("Label icon should be inside input on the right of plus button", labelIconBounds.left > addLabelButtonBounds.right && labelIconBounds.right <= labelInputCardBounds.right)
    composeTestRule.onNodeWithTag("editor_new_label_input").assertIsFocused()
    composeTestRule.onNodeWithTag("editor_new_label_input").performTextInput("snacks")
    composeTestRule.onNodeWithTag("editor_add_label_confirm").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("editor_label_chip_snacks").assertIsDisplayed()
    val cancelButtonNode = composeTestRule.onNodeWithTag("add_note_cancel_button")
    val confirmButtonNode = composeTestRule.onNodeWithTag("add_note_confirm_button")
    cancelButtonNode.assertIsDisplayed()
    confirmButtonNode.assertIsDisplayed()
    val cancelBounds = cancelButtonNode.fetchSemanticsNode().boundsInRoot
    val confirmBounds = confirmButtonNode.fetchSemanticsNode().boundsInRoot
    assertTrue("Cancel button should be to the left of confirm button", cancelBounds.right < confirmBounds.left)
    confirmButtonNode.performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Trail Mix Recipe").assertIsDisplayed()
    composeTestRule.onNodeWithText("Almonds, cashews, dark chocolate").assertIsDisplayed()
    composeTestRule.onNodeWithTag("notes_section_pinned").assertIsDisplayed()

    // Tapping the bottom-left X button in the add note view discards the draft and closes the panel,
    // and adding a large list never squishes or resizes the bottom X and Check buttons
    composeTestRule.onNodeWithTag("new_checklist_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("add_note_panel").assertIsDisplayed()
    val initialCancelBounds = composeTestRule.onNodeWithTag("add_note_cancel_button").fetchSemanticsNode().boundsInRoot
    val initialConfirmBounds = composeTestRule.onNodeWithTag("add_note_confirm_button").fetchSemanticsNode().boundsInRoot
    assertEquals(initialCancelBounds.width, initialCancelBounds.height, 1f)
    assertEquals(initialConfirmBounds.width, initialConfirmBounds.height, 1f)
    composeTestRule.onNodeWithTag("editor_title_input").performTextInput("Discarded Draft")
    composeTestRule.onNodeWithTag("editor_new_checklist_input").performTextInput((1..20).joinToString("\n") { "Item $it" })
    composeTestRule.waitForIdle()
    val largeListCancelBounds = composeTestRule.onNodeWithTag("add_note_cancel_button").fetchSemanticsNode().boundsInRoot
    val largeListConfirmBounds = composeTestRule.onNodeWithTag("add_note_confirm_button").fetchSemanticsNode().boundsInRoot
    assertEquals("Cancel button width must not change when list grows large", initialCancelBounds.width, largeListCancelBounds.width, 1f)
    assertEquals("Cancel button height must not change when list grows large", initialCancelBounds.height, largeListCancelBounds.height, 1f)
    assertEquals("Confirm button width must not change when list grows large", initialConfirmBounds.width, largeListConfirmBounds.width, 1f)
    assertEquals("Confirm button height must not change when list grows large", initialConfirmBounds.height, largeListConfirmBounds.height, 1f)
    composeTestRule.onNodeWithTag("add_note_cancel_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("add_note_panel").assertIsNotDisplayed()
    composeTestRule.onNodeWithText("Discarded Draft").assertDoesNotExist()
  }

  @Test
  fun notesScreen_tappingNote_opensSingleNoteViewWithAllEditorControls() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "n1",
          title = "Sourdough Starter",
          content = "25g starter, 50g water, 50g flour",
          color = NoteColor.SAND,
          labels = listOf("baking"),
        ),
      ),
      initialLabels = listOf("baking"),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("note_card_n1").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("single_note_view").assertIsDisplayed()
    composeTestRule.onNodeWithTag("single_note_back_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("editor_save_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("single_note_title").assertDoesNotExist()
    composeTestRule.onNodeWithTag("single_note_subtext").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_undo_button").assertIsDisplayed().assertIsNotEnabled()
    composeTestRule.onNodeWithTag("editor_redo_button").assertIsDisplayed().assertIsNotEnabled()
    composeTestRule.onNodeWithTag("editor_pin_button").assertIsDisplayed()
    val undoBounds = composeTestRule.onNodeWithTag("editor_undo_button").fetchSemanticsNode().boundsInRoot
    val redoBounds = composeTestRule.onNodeWithTag("editor_redo_button").fetchSemanticsNode().boundsInRoot
    val editorPinBounds = composeTestRule.onNodeWithTag("editor_pin_button").fetchSemanticsNode().boundsInRoot
    assertTrue("Undo button should be to the left of Redo button", undoBounds.right <= redoBounds.left)
    assertTrue("Redo button should be to the left of Pin button", redoBounds.right <= editorPinBounds.left)
    composeTestRule.onNodeWithTag("editor_checklist_toggle").assertIsDisplayed()
    composeTestRule.onNodeWithTag("editor_archive_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("editor_copy_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_delete_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("editor_title_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("editor_content_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("single_note_bottom_color_bar").assertIsDisplayed()
    val singleNoteBoundsBefore = composeTestRule.onNodeWithTag("single_note_view").fetchSemanticsNode().boundsInRoot
    val colorBarBoundsBefore = composeTestRule.onNodeWithTag("single_note_bottom_color_bar").fetchSemanticsNode().boundsInRoot
    assertEquals(singleNoteBoundsBefore.bottom, colorBarBoundsBefore.bottom, 1f)

    // Bottom bar contains palette icon on bottom left, edited timestamp in the middle, and label icon on bottom right
    val paletteBtnNode = composeTestRule.onNodeWithTag("single_note_palette_button")
    val timestampNode = composeTestRule.onNodeWithTag("single_note_timestamp")
    val labelBtnNode = composeTestRule.onNodeWithTag("single_note_label_button")
    paletteBtnNode.assertIsDisplayed()
    timestampNode.assertIsDisplayed()
    labelBtnNode.assertIsDisplayed()
    val paletteBounds = paletteBtnNode.fetchSemanticsNode().boundsInRoot
    val timestampBounds = timestampNode.fetchSemanticsNode().boundsInRoot
    val labelBounds = labelBtnNode.fetchSemanticsNode().boundsInRoot
    assertTrue("Palette button should be to the left of timestamp", paletteBounds.right <= timestampBounds.left)
    assertTrue("Timestamp should be to the left of label button", timestampBounds.right <= labelBounds.left)

    // Both panels are initially collapsed
    composeTestRule.onNodeWithTag("single_note_color_selector_panel").assertDoesNotExist()
    composeTestRule.onNodeWithTag("single_note_label_controls_panel").assertDoesNotExist()

    // Tapping in the empty space below the note content focuses the content field with cursor at the end
    composeTestRule.onNodeWithTag("single_note_editor_empty_space").performTouchInput {
      click(androidx.compose.ui.geometry.Offset(centerX, bottom - 20f))
    }
    composeTestRule.waitForIdle()
    val contentNode = composeTestRule.onNodeWithTag("editor_content_input")
    contentNode.assertIsFocused()
    val selection = contentNode.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.TextSelectionRange]
    assertEquals(androidx.compose.ui.text.TextRange("25g starter, 50g water, 50g flour".length), selection)

    // Tapping label icon slides up label controls
    labelBtnNode.performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("single_note_label_controls_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("editor_label_chip_baking").assertIsDisplayed()
    composeTestRule.onNodeWithTag("single_note_color_selector_panel").assertDoesNotExist()

    // Tapping palette icon slides up color selector and dismisses label controls
    paletteBtnNode.performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("single_note_color_selector_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("single_note_label_controls_panel").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_color_SAGE").performClick()

    // Tapping label icon again dismisses color selector and slides up label controls
    labelBtnNode.performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("single_note_label_controls_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("single_note_color_selector_panel").assertDoesNotExist()

    composeTestRule.onNodeWithTag("editor_pin_button").performClick()
    composeTestRule.onNodeWithTag("single_note_back_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("single_note_view").assertIsNotDisplayed()
    val updated = repo.loadNotes().first()
    assertEquals(NoteColor.SAGE, updated.color)
    assertTrue(updated.isPinned)
  }

  @Test
  fun notesScreen_checklistCreationAndInlineToggleWork() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "chk-1",
          title = "Grocery Run",
          isChecklist = true,
          checklistItems = listOf(
            NoteChecklistItem(id = "item-1", text = "Oat milk", isChecked = false),
            NoteChecklistItem(id = "item-2", text = "Coffee beans", isChecked = false),
          ),
          color = NoteColor.MINT,
        ),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }

    composeTestRule.onNodeWithText("Grocery Run").assertIsDisplayed()
    composeTestRule.onNodeWithText("Oat milk").assertIsDisplayed()

    // Tapping the checklist item row text opens the note instead of checking the item
    composeTestRule.onNodeWithText("Oat milk").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("single_note_view").assertIsDisplayed()
    composeTestRule.onNodeWithTag("single_note_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("single_note_view").assertIsNotDisplayed()
    composeTestRule.onNodeWithText("Oat milk").assertIsDisplayed()

    // Check off 'Oat milk' directly from the note card's checkbox
    composeTestRule.onNodeWithTag("note_card_check_item_item-1").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("+ 1 checked item").assertIsDisplayed()

    // Open the checklist note, type in the checklist input, and verify checked item 'Oat milk' is suggested
    composeTestRule.onNodeWithTag("note_card_chk-1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("single_note_view").assertIsDisplayed()
    val titleInputBounds = composeTestRule.onNodeWithTag("editor_title_input").fetchSemanticsNode().boundsInRoot
    val checklistRowBounds = composeTestRule.onNodeWithTag("editor_checklist_row_item-2").fetchSemanticsNode().boundsInRoot
    val checklistDragBounds = composeTestRule.onNodeWithTag("editor_checklist_drag_item-2").fetchSemanticsNode().boundsInRoot
    assertEquals("Checklist row left edge should align with title/textarea left edge", titleInputBounds.left, checklistRowBounds.left, 1f)
    assertEquals("Checklist row right edge should align with title/textarea right edge", titleInputBounds.right, checklistRowBounds.right, 1f)
    assertEquals("Checklist item leading handle should sit flush with row left edge", titleInputBounds.left, checklistDragBounds.left, 1f)
    composeTestRule.onNodeWithTag("editor_checked_suggestions").assertDoesNotExist()

    composeTestRule.onNodeWithTag("editor_new_checklist_input").performTextInput("Oat")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("editor_checked_suggestions").assertIsDisplayed()
    composeTestRule.onNodeWithTag("editor_checked_suggestion_item-1").assertIsDisplayed()

    // Tapping the suggested checked item unchecks (restores) it and clears the input
    composeTestRule.onNodeWithTag("editor_checked_suggestion_item-1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("editor_checked_suggestions").assertDoesNotExist()

    // Pasting a list with return characters into the new item input automatically adds the entire list immediately
    composeTestRule.onNodeWithTag("editor_new_checklist_input").performTextInput("Apples\nBananas\nCherries")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Apples").assertIsDisplayed()
    composeTestRule.onNodeWithText("Bananas").assertIsDisplayed()
    composeTestRule.onNodeWithText("Cherries").assertIsDisplayed()

    composeTestRule.onNodeWithTag("single_note_back_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Oat milk").assertIsDisplayed()
    composeTestRule.onNodeWithText("Apples").assertIsDisplayed()
    composeTestRule.onNodeWithText("Bananas").assertIsDisplayed()
    composeTestRule.onNodeWithText("Cherries").assertIsDisplayed()
    composeTestRule.onNodeWithText("+ 1 checked item").assertDoesNotExist()
  }

  @Test
  fun notesScreen_checklistWithMoreThanSixItems_showsFiveAndMoreItemsAtBottomLeftWithTimestampAtBottomRight() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "chk-many",
          title = "Packing List",
          isChecklist = true,
          checklistItems = (1..7).map { idx ->
            NoteChecklistItem(id = "item-$idx", text = "Gear $idx", isChecked = false)
          },
          color = NoteColor.SAGE,
        ),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    (1..5).forEach { idx ->
      composeTestRule.onNodeWithText("Gear $idx").assertIsDisplayed()
    }
    composeTestRule.onNodeWithText("Gear 6").assertDoesNotExist()
    composeTestRule.onNodeWithText("Gear 7").assertDoesNotExist()

    val moreNode = composeTestRule.onNodeWithTag("note_card_more_items_chk-many")
    val timestampNode = composeTestRule.onNodeWithTag("note_card_timestamp_chk-many")
    moreNode.assertIsDisplayed()
    composeTestRule.onNodeWithText("2 more items").assertIsDisplayed()
    timestampNode.assertIsDisplayed()

    val moreBounds = moreNode.fetchSemanticsNode().boundsInRoot
    val timestampBounds = timestampNode.fetchSemanticsNode().boundsInRoot
    assertTrue(moreBounds.left < timestampBounds.left)

    // Checking one item leaves 6 unchecked items -> all 6 are shown and "# more items" disappears
    composeTestRule.onNodeWithTag("note_card_check_item_item-1").performClick()
    composeTestRule.waitForIdle()

    (2..7).forEach { idx ->
      composeTestRule.onNodeWithText("Gear $idx").assertIsDisplayed()
    }
    composeTestRule.onNodeWithTag("note_card_more_items_chk-many").assertDoesNotExist()
  }

  @Test
  fun notesScreen_toolbarIntegratedSearchAndColorFilterWork() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "n1",
          title = "Camping Gear",
          content = "Sleeping bag",
          color = NoteColor.SAGE,
        ),
        NoteItem(
          id = "n2",
          title = "Coffee Recipe",
          content = "Pour over ratio",
          color = NoteColor.PEACH,
        ),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }

    composeTestRule.onNodeWithText("Camping Gear").assertIsDisplayed()
    composeTestRule.onNodeWithText("Coffee Recipe").assertIsDisplayed()

    // Open toolbar-integrated search
    composeTestRule.onNodeWithTag("notes_search_toggle").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("notes_toolbar_search_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("notes_color_filter_bar").assertIsDisplayed()

    // Filter by color PEACH while searching
    composeTestRule.onNodeWithTag("notes_color_filter_PEACH").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Coffee Recipe").assertIsDisplayed()
    composeTestRule.onNodeWithText("Camping Gear").assertIsNotDisplayed()

    // Clear color filter and type query
    composeTestRule.onNodeWithTag("notes_color_filter_PEACH").performClick()
    composeTestRule.onNodeWithTag("notes_search_input").performTextInput("Camping")
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Camping Gear").assertIsDisplayed()
    composeTestRule.onNodeWithText("Coffee Recipe").assertIsNotDisplayed()

    // Close search
    composeTestRule.onNodeWithTag("notes_search_close").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Camping Gear").assertIsDisplayed()
    composeTestRule.onNodeWithText("Coffee Recipe").assertIsDisplayed()
  }

  @Test
  fun notesScreen_longPressAndDrag_rearrangesNotesInBothGridAndListViews() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "n1",
          title = "Note One",
          content = "First note body",
          color = NoteColor.SAGE,
        ),
        NoteItem(
          id = "n2",
          title = "Note Two",
          content = "Second note body",
          color = NoteColor.PEACH,
        ),
        NoteItem(
          id = "n3",
          title = "Note Three",
          content = "Third note body",
          color = NoteColor.MINT,
        ),
      ),
      initialGridView = true,
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    // 1. Grid View (2 columns): n1 is on the left, n2 is on the right
    val n1Node = composeTestRule.onNodeWithTag("note_card_n1")
    val n2Node = composeTestRule.onNodeWithTag("note_card_n2")
    val initialN1Bounds = n1Node.fetchSemanticsNode().boundsInRoot
    val initialN2Bounds = n2Node.fetchSemanticsNode().boundsInRoot
    assertTrue(initialN1Bounds.left < initialN2Bounds.left)

    val gridDelta = initialN2Bounds.center - initialN1Bounds.center
    n1Node.performTouchInput {
      down(center)
      advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100L)
      moveBy(gridDelta)
      advanceEventTime(100L)
      up()
    }
    composeTestRule.waitForIdle()

    assertEquals(listOf("n2", "n1", "n3"), repo.loadNotes().map { it.id })
    assertTrue(
      n2Node.fetchSemanticsNode().boundsInRoot.left <
        n1Node.fetchSemanticsNode().boundsInRoot.left
    )

    // 2. Cycle 2-column Grid -> 3-column Grid -> List View (1 column) and drag n2 down onto n3
    composeTestRule.onNodeWithTag("notes_columns_per_row_count").assertTextEquals("2")
    composeTestRule.onNodeWithTag("notes_view_mode_toggle").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("notes_columns_per_row_count").assertTextEquals("3")
    composeTestRule.onNodeWithTag("notes_view_mode_toggle").performClick()
    composeTestRule.waitForIdle()

    val n3Node = composeTestRule.onNodeWithTag("note_card_n3")
    val listN2Bounds = n2Node.fetchSemanticsNode().boundsInRoot
    val listN3Bounds = n3Node.fetchSemanticsNode().boundsInRoot
    assertTrue(listN2Bounds.top < listN3Bounds.top)

    val listDelta = listN3Bounds.center - listN2Bounds.center
    n2Node.performTouchInput {
      down(center)
      advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100L)
      moveBy(listDelta)
      advanceEventTime(100L)
      up()
    }
    composeTestRule.waitForIdle()

    assertEquals(listOf("n1", "n3", "n2"), repo.loadNotes().map { it.id })
    assertTrue(
      n3Node.fetchSemanticsNode().boundsInRoot.top <
        n2Node.fetchSemanticsNode().boundsInRoot.top
    )
  }

  @Test
  fun notesScreen_manageLabelsDialog_addsValidatesAndDeletesLabels() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "n1",
          title = "Camping Gear",
          content = "Sleeping bag",
          labels = listOf("outdoors"),
        ),
      ),
      initialLabels = listOf("outdoors"),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    // Open Add & Manage Labels dialog from the Manage Labels button
    composeTestRule.onNodeWithTag("notes_manage_labels_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("manage_labels_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithText("Add & Manage Labels").assertIsDisplayed()
    composeTestRule.onNodeWithText("1 Active Label").assertIsDisplayed()

    // Enter a new label and quick-add via the inline '+' button
    composeTestRule.onNodeWithTag("manage_labels_input").performTextInput("recipes")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("manage_labels_add_button").performClick()
    composeTestRule.waitForIdle()

    assertTrue(repo.loadLabels().contains("recipes"))
    composeTestRule.onNodeWithText("2 Active Labels").assertIsDisplayed()

    // Close dialog via Done button
    composeTestRule.onNodeWithTag("manage_labels_done_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("notes_filter_label_recipes").assertIsDisplayed()
    composeTestRule.onNodeWithTag("notes_filter_label_delete_recipes").assertIsDisplayed()
    composeTestRule.onNodeWithText("recipes").assertIsDisplayed()
    composeTestRule.onNodeWithText("#recipes").assertDoesNotExist()

    // 1. Deleting an unused custom label ("recipes") via the x icon on the pill removes it immediately without confirmation modal
    composeTestRule.onNodeWithTag("notes_filter_label_delete_recipes").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("delete_label_confirm_dialog").assertDoesNotExist()
    composeTestRule.onNodeWithTag("notes_filter_label_recipes").assertDoesNotExist()
    assertTrue(!repo.loadLabels().contains("recipes"))

    // 2. Deleting a custom label in use by notes ("outdoors") via the x icon on the pill prompts confirmation modal
    composeTestRule.onNodeWithTag("notes_filter_label_delete_outdoors").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("delete_label_confirm_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithText("Delete Label?").assertIsDisplayed()

    // Cancel keeps the label and note intact
    composeTestRule.onNodeWithTag("cancel_delete_label_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("delete_label_confirm_dialog").assertDoesNotExist()
    composeTestRule.onNodeWithTag("notes_filter_label_outdoors").assertIsDisplayed()
    assertEquals(listOf("outdoors"), repo.loadNotes().single().labels)

    // Confirm removes the label from all notes and from the pill bar while preserving the note itself
    composeTestRule.onNodeWithTag("notes_filter_label_delete_outdoors").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("confirm_delete_label_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("delete_label_confirm_dialog").assertDoesNotExist()
    composeTestRule.onNodeWithTag("notes_filter_label_outdoors").assertDoesNotExist()
    assertTrue(repo.loadLabels().isEmpty())
    assertTrue(repo.loadNotes().single().labels.isEmpty())
    composeTestRule.onNodeWithText("Camping Gear").assertIsDisplayed()
  }

  @Test
  fun notesScreen_holdingDownOnNotes_multiSelectsNotes() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "n1",
          title = "First Note",
          content = "Body one",
        ),
        NoteItem(
          id = "n2",
          title = "Second Note",
          content = "Body two",
        ),
        NoteItem(
          id = "n3",
          title = "Third Note",
          content = "Body three",
        ),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    // Hold down on the first note (with slight finger movement) -> enters multi-select mode
    composeTestRule.onNodeWithTag("note_card_n1").performTouchInput {
      down(center)
      advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100L)
      moveBy(androidx.compose.ui.geometry.Offset(3f, 2f))
      up()
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("notes_selection_top_bar").assertIsDisplayed()
    composeTestRule.onNodeWithText("1 selected").assertIsDisplayed()
    composeTestRule.onNodeWithTag("note_card_checkbox_n1").assertIsDisplayed()

    // Hold down on the second note -> adds it to selection
    composeTestRule.onNodeWithTag("note_card_n2").performTouchInput {
      down(center)
      advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100L)
      up()
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("2 selected").assertIsDisplayed()

    // Tapping the third note in selection mode also selects it
    composeTestRule.onNodeWithTag("note_card_n3").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("3 selected").assertIsDisplayed()

    // Clear selection via top bar close button
    composeTestRule.onNodeWithTag("notes_clear_selection").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("notes_selection_top_bar").assertIsNotDisplayed()
  }

  @Test
  fun notesScreen_quickCaptureBarMatchesTodoQuickAddBarSize() {
    val notesRepo = InMemoryNotesRepository()
    val todoRepo = InMemoryTodoListRepository()
    var showTodo = androidx.compose.runtime.mutableStateOf(false)

    composeTestRule.setContent {
      ToolboxTheme {
        if (showTodo.value) {
          TodoListScreen(repository = todoRepo)
        } else {
          NotesScreen(repository = notesRepo)
        }
      }
    }
    composeTestRule.waitForIdle()

    val notesBarBounds = composeTestRule.onNodeWithTag("notes_quick_capture_card").fetchSemanticsNode().boundsInRoot

    // Open checklist add-note view and verify list item input matches Take a note bar height
    // and places the 28.dp add button inside the input to the left of the text field
    composeTestRule.onNodeWithTag("new_checklist_button").performClick()
    composeTestRule.waitForIdle()

    val checklistInputCardBounds = composeTestRule.onNodeWithTag("editor_checklist_input_card").fetchSemanticsNode().boundsInRoot
    val checklistAddBtnBounds = composeTestRule.onNodeWithTag("editor_add_checklist_item").fetchSemanticsNode().boundsInRoot
    val checklistTextInputBounds = composeTestRule.onNodeWithTag("editor_new_checklist_input").fetchSemanticsNode().boundsInRoot

    assertEquals(notesBarBounds.height, checklistInputCardBounds.height, 1f)
    assertTrue(checklistAddBtnBounds.left >= checklistInputCardBounds.left)
    assertTrue(checklistAddBtnBounds.right <= checklistTextInputBounds.left)
    assertTrue(checklistAddBtnBounds.top >= checklistInputCardBounds.top)
    assertTrue(checklistAddBtnBounds.bottom <= checklistInputCardBounds.bottom)

    composeTestRule.runOnIdle {
      todoRepo.saveTasks(listOf(TodoItem(id = "task-1", title = "Match height test")))
      showTodo.value = true
    }
    composeTestRule.waitForIdle()

    val todoBarBounds = composeTestRule.onNodeWithTag("todo_quick_add_card").fetchSemanticsNode().boundsInRoot
    val todoItemBounds = composeTestRule.onNodeWithTag("todo_item_card_task-1").fetchSemanticsNode().boundsInRoot

    assertEquals(todoBarBounds.width, notesBarBounds.width, 1f)
    assertEquals(todoBarBounds.height, notesBarBounds.height, 1f)
    assertEquals(todoBarBounds.height, todoItemBounds.height, 1f)
  }

  @Test
  fun notesScreen_requiresScopedStorageAccessToNotesRoot_andSavesTextFiles() {
    val tempRootDir = java.nio.file.Files.createTempDirectory("notes_scoped_root").toFile()
    val notesDir = java.io.File(tempRootDir, "Notes")
    try {
      val repo = InMemoryNotesRepository(
        initialNotesFolderGranted = false,
        notesDirectory = notesDir,
      )
      var requestedFolder: NotesFolder? = null

      composeTestRule.setContent {
        ToolboxTheme {
          NotesScreen(
            repository = repo,
            initialGrantedFolderPaths = emptySet(),
            onRequestFolderSystemAccess = { folder, onResult ->
              requestedFolder = folder
              onResult(true)
            },
          )
        }
      }
      composeTestRule.waitForIdle()

      // 1. Before granting scoped storage access to /Notes, tool shows locked storage view and hides quick capture bar
      composeTestRule.onNodeWithTag("locked_storage_state").assertIsDisplayed()
      composeTestRule.onNodeWithTag("notes_quick_capture_card").assertDoesNotExist()
      composeTestRule.onNodeWithTag("folder_lock_icon_Notes", useUnmergedTree = true).assertExists()

      // 2. Tapping a locked navigation pill displays the /Notes folder permission request view
      composeTestRule.onNodeWithTag("notes_filter_all").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("folder_permission_view").assertIsDisplayed()
      composeTestRule.onNodeWithText("Allow access to files in /Notes?").assertIsDisplayed()

      val systemIntent = NotesEngine.createFolderAccessIntent(
        context = composeTestRule.activity,
        folder = DEFAULT_NOTES_SCOPED_FOLDER,
        userRoot = tempRootDir,
      )
      assertEquals(android.content.Intent.ACTION_OPEN_DOCUMENT_TREE, systemIntent.action)

      // 3. Tapping "Allow" grants scoped storage access to /Notes and unlocks the Notes tool
      composeTestRule.onNodeWithTag("allow_folder_permission_button").performClick()
      composeTestRule.waitForIdle()

      assertEquals(DEFAULT_NOTES_SCOPED_FOLDER, requestedFolder)
      composeTestRule.onNodeWithTag("locked_storage_state").assertDoesNotExist()
      composeTestRule.onNodeWithTag("folder_permission_view").assertDoesNotExist()
      composeTestRule.onNodeWithTag("notes_quick_capture_card").assertIsDisplayed()

      // 4. Create a checklist note with labels and verify it is saved as a .text file in /Notes with '- ' and '+ ' list syntax
      //    and '#Label Name 1, #Label Name 2' on the last line (without showing '#' in the UI)
      composeTestRule.onNodeWithTag("new_checklist_button").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("editor_title_input").performTextInput("Toolbox Supplies")
      composeTestRule.onNodeWithTag("editor_new_checklist_input").performTextInput("Wrench\nScrewdriver")
      composeTestRule.onNodeWithTag("editor_add_checklist_item").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("editor_toggle_label_picker").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("editor_new_label_input").performTextInput("Hardware Store")
      composeTestRule.onNodeWithTag("editor_add_label_confirm").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("editor_new_label_input").performTextInput("Weekend DIY")
      composeTestRule.onNodeWithTag("editor_add_label_confirm").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("add_note_confirm_button").performClick()
      composeTestRule.waitForIdle()

      // UI displays label names without '#'
      composeTestRule.onNodeWithTag("notes_filter_label_Hardware Store").assertIsDisplayed()
      composeTestRule.onNodeWithTag("notes_filter_label_Weekend DIY").assertIsDisplayed()
      composeTestRule.onNodeWithText("#Hardware Store").assertDoesNotExist()
      composeTestRule.onNodeWithText("#Weekend DIY").assertDoesNotExist()

      val savedTextFile = java.io.File(notesDir, "Toolbox Supplies.text")
      assertTrue("Expected .text file in /Notes", savedTextFile.exists())
      assertEquals(
        "# Toolbox Supplies\n\n- Wrench\n- Screwdriver\n\n#Hardware Store, #Weekend DIY",
        savedTextFile.readText(),
      )

      // Checking off the first item replaces '-' with '+' in the .text file while keeping the #Label CSV footer line
      val firstItemId = repo.loadNotes().single().checklistItems.first().id
      composeTestRule.onNodeWithTag("note_card_check_item_$firstItemId").performClick()
      composeTestRule.waitForIdle()

      assertEquals(
        "# Toolbox Supplies\n\n+ Wrench\n- Screwdriver\n\n#Hardware Store, #Weekend DIY",
        savedTextFile.readText(),
      )
    } finally {
      tempRootDir.deleteRecursively()
    }
  }

  @Test
  fun notesWidgetConfigureDialog_allowsChoosingAllPinnedOrSpecificLabel() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "n1",
          title = "Pinned Note",
          content = "Important content",
          isPinned = true,
          labels = listOf("work"),
        ),
        NoteItem(
          id = "n2",
          title = "Other Note",
          content = "Secondary content",
          isPinned = false,
          labels = listOf("recipes"),
        ),
      ),
      initialLabels = listOf("work", "recipes"),
    )

    var confirmedConfig: NotesWidgetConfig? = null
    var persistedNewLabels: List<String> = emptyList()

    composeTestRule.setContent {
      ToolboxTheme {
        NotesWidgetConfigureDialog(
          initialConfig = NotesWidgetConfig(),
          repository = repo,
          onConfirm = { config, newLabels ->
            confirmedConfig = config
            persistedNewLabels = newLabels
          },
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("notes_widget_configure_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("notes_widget_option_all").assertIsDisplayed()
    composeTestRule.onNodeWithTag("notes_widget_option_pinned").assertIsDisplayed()
    composeTestRule.onNodeWithTag("notes_widget_option_label").assertIsDisplayed()

    // Select Pinned Notes
    composeTestRule.onNodeWithTag("notes_widget_option_pinned").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("notes_widget_label_picker_card").assertDoesNotExist()

    // Select Specific Label -> shows label chips and new label creator
    composeTestRule.onNodeWithTag("notes_widget_option_label").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("notes_widget_label_picker_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("notes_widget_label_chip_work").assertIsDisplayed()
    composeTestRule.onNodeWithTag("notes_widget_label_chip_recipes").assertIsDisplayed()

    // Pick 'recipes' label chip and confirm
    composeTestRule.onNodeWithTag("notes_widget_label_chip_recipes").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("notes_widget_confirm_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals(NotesWidgetFilterMode.LABEL, confirmedConfig?.effectiveFilterMode)
    assertEquals("recipes", confirmedConfig?.normalizedLabelName)
    assertTrue(persistedNewLabels.isEmpty())
  }

  @Test
  fun todoListScreen_requiresScopedStorageAccessToTodoRoot_andSavesSingleTodoTextFile() {
    val tempRootDir = java.nio.file.Files.createTempDirectory("todo_scoped_root").toFile()
    val todoDir = java.io.File(tempRootDir, "ToDo")
    try {
      val todoRepo = InMemoryTodoListRepository(
        initialTodoFolderGranted = false,
        todoDirectory = todoDir,
      )
      var requestedFolder: TodoFolder? = null

      composeTestRule.setContent {
        ToolboxTheme {
          TodoListScreen(
            repository = todoRepo,
            initialGrantedFolderPaths = emptySet(),
            onRequestFolderSystemAccess = { folder, onResult ->
              requestedFolder = folder
              onResult(true)
            },
          )
        }
      }
      composeTestRule.waitForIdle()

      // 1. Before granting scoped storage access to /ToDo, tool shows locked storage view and hides quick-add bar
      composeTestRule.onNodeWithTag("locked_storage_state").assertIsDisplayed()
      composeTestRule.onNodeWithTag("todo_quick_add_card").assertDoesNotExist()
      composeTestRule.onNodeWithTag("folder_lock_icon_ToDo", useUnmergedTree = true).assertExists()

      // 2. Tapping a locked navigation pill displays the /ToDo folder permission request view
      composeTestRule.onNodeWithTag("todo_task_count_label").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("folder_permission_view").assertIsDisplayed()
      composeTestRule.onNodeWithText("Allow access to files in /ToDo?").assertIsDisplayed()

      val systemIntent = TodoListEngine.createFolderAccessIntent(
        context = composeTestRule.activity,
        folder = DEFAULT_TODO_SCOPED_FOLDER,
        userRoot = tempRootDir,
      )
      assertEquals(android.content.Intent.ACTION_OPEN_DOCUMENT_TREE, systemIntent.action)

      // 3. Tapping "Allow" grants scoped storage access to /ToDo and unlocks the To Do tool
      composeTestRule.onNodeWithTag("allow_folder_permission_button").performClick()
      composeTestRule.waitForIdle()

      assertEquals(DEFAULT_TODO_SCOPED_FOLDER, requestedFolder)
      composeTestRule.onNodeWithTag("locked_storage_state").assertDoesNotExist()
      composeTestRule.onNodeWithTag("folder_permission_view").assertDoesNotExist()
      composeTestRule.onNodeWithTag("todo_quick_add_card").assertIsDisplayed()

      // 4. Add tasks and nested subtasks, and verify the whole To Do list is saved as a single /ToDo/to-do.text file
      composeTestRule.onNodeWithTag("todo_input_title").performTextInput("Assemble pedalboard")
      composeTestRule.onNodeWithTag("todo_add_button").performClick()
      composeTestRule.waitForIdle()

      val task1 = todoRepo.loadTasks().single()
      composeTestRule.onNodeWithTag("todo_add_subtask_toggle_${task1.id}").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("todo_subtask_input_${task1.id}")
        .performTextInput("- Mount power supply\n\t- Route 9V cables")
      composeTestRule.onNodeWithTag("todo_subtask_input_${task1.id}")
        .performImeAction()
      composeTestRule.waitForIdle()

      val savedTodoFile = java.io.File(todoDir, "to-do.text")
      assertTrue("Expected to-do.text file in /ToDo", savedTodoFile.exists())
      assertEquals(
        "# To Do\n\n- Assemble pedalboard\n\t- Mount power supply\n\t\t- Route 9V cables",
        savedTodoFile.readText(),
      )
    } finally {
      tempRootDir.deleteRecursively()
    }
  }

  @Test
  fun todoListScreen_quickActions_focusAddTaskAndOpenScheduleView() {
    val todoRepo = InMemoryTodoListRepository()
    composeTestRule.setContent {
      ToolboxTheme {
        TodoListScreen(repository = todoRepo)
      }
    }
    composeTestRule.waitForIdle()

    // 1. Plus (+) button quick action focuses "Add a task..." input
    composeTestRule.runOnIdle {
      TodoListEngine.requestQuickAction(openSchedule = false)
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("todo_input_title").assertIsFocused()

    // 2. Schedule button quick action opens the Schedule view
    composeTestRule.runOnIdle {
      TodoListEngine.requestQuickAction(openSchedule = true)
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("No scheduled tasks").assertIsDisplayed()
  }

  @Test
  fun todoListScreen_typingNewTask_suggestsItemsFromSavedTasksList() {
    val savedMorning = TodoItem(
      id = "saved-morning",
      title = "Morning Routine",
      subtasks = listOf(
        TodoSubTask(id = "sub-1", title = "Make coffee"),
        TodoSubTask(id = "sub-2", title = "Stretch"),
      ),
    )
    val savedGrocery = TodoItem(
      id = "saved-grocery",
      title = "Grocery Shopping",
    )
    val todoRepo = InMemoryTodoListRepository(
      initialSavedTasks = listOf(savedMorning, savedGrocery),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        TodoListScreen(repository = todoRepo)
      }
    }
    composeTestRule.waitForIdle()

    // No suggestions shown when input is empty
    composeTestRule.onNodeWithTag("todo_saved_suggestions").assertDoesNotExist()

    // Typing "Morn" shows matching saved task suggestion above the quick-add input bar
    composeTestRule.onNodeWithTag("todo_input_title").performTextInput("Morn")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("todo_saved_suggestions").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_saved_suggestion_saved-morning").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_saved_suggestion_saved-grocery").assertDoesNotExist()

    // Tapping the suggestion adds the saved task (including its subtasks) and clears the input
    composeTestRule.onNodeWithTag("todo_saved_suggestion_saved-morning").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("todo_saved_suggestions").assertDoesNotExist()
    composeTestRule.onNodeWithText("Morning Routine").assertIsDisplayed()
    composeTestRule.onNodeWithText("Make coffee").assertIsDisplayed()
    composeTestRule.onNodeWithText("Stretch").assertIsDisplayed()
  }

  @Test
  fun todoListScreen_savedTasksPullUpPanel_expandsAddsTemplatesLiveAndCollapses() {
    val savedMorning = TodoItem(
      id = "saved-morning",
      title = "Morning Routine",
    )
    val savedGrocery = TodoItem(
      id = "saved-grocery",
      title = "Grocery Shopping",
    )
    val todoRepo = InMemoryTodoListRepository(
      initialSavedTasks = listOf(savedMorning, savedGrocery),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        TodoListScreen(repository = todoRepo)
      }
    }
    composeTestRule.waitForIdle()

    // Persistent grab handle bar is visible at the bottom with saved tasks count on the right
    val toggleBar = composeTestRule.onNodeWithTag("todo_saved_tasks_panel_toggle")
    toggleBar.assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_saved_tasks_drag_handle", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithText("2 saved tasks", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_saved_tasks_sheet").assertDoesNotExist()
    composeTestRule.onNodeWithTag("todo_pill_saved_tasks_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("todo_saved_tasks_button").assertDoesNotExist()

    // Tap grab handle bar to expand Saved Tasks pull-up panel
    toggleBar.performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("todo_saved_tasks_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_save_template_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_saved_item_saved-morning").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_saved_item_saved-grocery").assertIsDisplayed()

    // Tapping saved templates adds them immediately while keeping the pull-up panel open & updating pill count live
    composeTestRule.onNodeWithTag("todo_saved_item_saved-morning").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("1 task").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_saved_tasks_sheet").assertIsDisplayed()

    composeTestRule.onNodeWithTag("todo_saved_item_saved-grocery").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("2 tasks").assertIsDisplayed()

    // Tap grab handle bar again to collapse panel and reveal the added tasks in the list
    toggleBar.performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("todo_saved_tasks_sheet").assertDoesNotExist()
    composeTestRule.onNodeWithText("Morning Routine").assertIsDisplayed()
    composeTestRule.onNodeWithText("Grocery Shopping").assertIsDisplayed()
  }

  @Test
  fun todoListScreen_savedTasksDragHandle_reordersAndPersistsSavedTasks() {
    val todoRepo = InMemoryTodoListRepository(
      initialTasks = emptyList(),
      initialSavedTasks = listOf(
        TodoItem(id = "saved-1", title = "First Saved"),
        TodoItem(id = "saved-2", title = "Second Saved"),
        TodoItem(id = "saved-3", title = "Third Saved"),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        TodoListScreen(repository = todoRepo)
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("todo_saved_tasks_panel_toggle").performClick()
    composeTestRule.waitForIdle()

    val firstHandle = composeTestRule.onNodeWithTag("todo_saved_item_drag_saved-1", useUnmergedTree = true)
    val thirdCardBounds = composeTestRule
      .onNodeWithTag("todo_saved_item_saved-3")
      .fetchSemanticsNode()
      .boundsInRoot
    val firstHandleBounds = firstHandle.fetchSemanticsNode().boundsInRoot
    val dragDeltaY = (thirdCardBounds.center.y - firstHandleBounds.center.y) + 24f

    firstHandle.performTouchInput {
      down(center)
      moveBy(androidx.compose.ui.geometry.Offset(0f, dragDeltaY / 2f))
      advanceEventTime(40L)
      moveBy(androidx.compose.ui.geometry.Offset(0f, dragDeltaY / 2f))
      advanceEventTime(40L)
      up()
    }
    composeTestRule.waitForIdle()

    assertEquals(
      listOf("saved-2", "saved-3", "saved-1"),
      todoRepo.loadSavedTasks().map { it.id },
    )
  }

  @Test
  fun notesScreen_reorderingChecklistItemsNearVisibleEdges_autoScrollsAndReordersList() {
    val items = (1..22).map { index ->
      NoteChecklistItem(
        id = "chk-item-$index",
        text = "Checklist entry $index",
        isChecked = false,
      )
    }
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "chk-large",
          title = "Large Packing List",
          isChecklist = true,
          checklistItems = items,
        ),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    // Open the checklist note in full-screen single note view
    composeTestRule.onNodeWithTag("note_card_chk-large").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("single_note_view").assertIsDisplayed()

    val viewportBounds = composeTestRule
      .onNodeWithTag("single_note_editor_empty_space")
      .fetchSemanticsNode()
      .boundsInRoot
    val firstHandleNode = composeTestRule.onNodeWithTag("editor_checklist_drag_chk-item-1")
    val handleBounds = firstHandleNode.fetchSemanticsNode().boundsInRoot
    val dragToBottomEdgeDeltaY = (viewportBounds.bottom - 12f) - handleBounds.center.y

    // Drag the first checklist item toward the bottom visible edge and hold so the list auto-scrolls
    firstHandleNode.performTouchInput {
      down(center)
      moveBy(androidx.compose.ui.geometry.Offset(0f, dragToBottomEdgeDeltaY / 2f))
      advanceEventTime(50L)
      moveBy(androidx.compose.ui.geometry.Offset(0f, dragToBottomEdgeDeltaY / 2f))
      repeat(45) {
        advanceEventTime(20L)
      }
      up()
    }
    composeTestRule.waitForIdle()

    // Save by navigating back and verify item 1 moved far down past the initially visible items
    composeTestRule.onNodeWithTag("single_note_back_button").performClick()
    composeTestRule.waitForIdle()

    val savedOrder = repo.loadNotes().single().uncheckedItems.map { it.id }
    val movedIndex = savedOrder.indexOf("chk-item-1")
    assertTrue(
      "Expected chk-item-1 to auto-scroll and reorder well past initial position (movedIndex=$movedIndex)",
      movedIndex > 10,
    )
  }

  @Test
  fun todoListScreen_reorderingTasksNearVisibleEdges_autoScrollsAndReordersList() {
    val initialTasks = (1..18).map { index ->
      TodoItem(
        id = "todo-task-$index",
        title = "Scrollable Task $index",
      )
    }
    val todoRepo = InMemoryTodoListRepository(initialTasks = initialTasks)

    composeTestRule.setContent {
      ToolboxTheme {
        TodoListScreen(repository = todoRepo)
      }
    }
    composeTestRule.waitForIdle()

    val quickAddBounds = composeTestRule
      .onNodeWithTag("todo_quick_add_card")
      .fetchSemanticsNode()
      .boundsInRoot
    val firstTaskHandleNode = composeTestRule.onNodeWithTag("todo_item_drag_todo-task-1")
    val handleBounds = firstTaskHandleNode.fetchSemanticsNode().boundsInRoot
    val dragToBottomEdgeDeltaY = (quickAddBounds.top - 12f) - handleBounds.center.y

    // Drag task 1 toward the visible bottom edge above the Quick-Add bar and hold to auto-scroll
    firstTaskHandleNode.performTouchInput {
      down(center)
      moveBy(androidx.compose.ui.geometry.Offset(0f, dragToBottomEdgeDeltaY / 2f))
      advanceEventTime(50L)
      moveBy(androidx.compose.ui.geometry.Offset(0f, dragToBottomEdgeDeltaY / 2f))
      repeat(45) {
        advanceEventTime(20L)
      }
      up()
    }
    composeTestRule.waitForIdle()

    val savedOrder = todoRepo.loadTasks().map { it.id }
    val movedIndex = savedOrder.indexOf("todo-task-1")
    assertTrue(
      "Expected todo-task-1 to auto-scroll and reorder past the initially visible tasks (movedIndex=$movedIndex)",
      movedIndex > 6,
    )
  }

  @Test
  fun notesScreen_tappingNearTopOfLongNote_placesCursorWhereTappedWithoutScrollingToBottom() {
    val longLines = (1..80).joinToString("\n") { index ->
      "Paragraph line $index with enough descriptive content to fill the editor"
    }
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "long-note-1",
          title = "Long Research Note",
          content = longLines,
          color = NoteColor.SAND,
        ),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    // Open the long note
    composeTestRule.onNodeWithTag("note_card_long-note-1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("single_note_view").assertIsDisplayed()

    val titleNode = composeTestRule.onNodeWithTag("editor_title_input")
    val contentNode = composeTestRule.onNodeWithTag("editor_content_input")
    val titleTopBefore = titleNode.fetchSemanticsNode().boundsInRoot.top

    // Tap near the top of the long note content
    contentNode.performTouchInput {
      click(androidx.compose.ui.geometry.Offset(left + 24f, top + 20f))
    }
    composeTestRule.waitForIdle()

    contentNode.assertIsFocused()
    val selection = contentNode.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.TextSelectionRange]
    assertTrue(
      "Expected cursor to be placed near the top where tapped, but was $selection",
      selection.start < 120 && selection.end < 120,
    )
    val titleTopAfter = titleNode.fetchSemanticsNode().boundsInRoot.top
    assertEquals(
      "Expected note not to scroll down to the bottom when tapping near the top",
      titleTopBefore,
      titleTopAfter,
      5f,
    )
  }

  @Test
  fun notesScreen_slidingChecklistDragHandle_locksAxisToSingleTabAndCollapsesNestedGroupOnVerticalDrag() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "chk-nest",
          title = "Camping Pack",
          isChecklist = true,
          checklistItems = listOf(
            NoteChecklistItem(id = "item-parent", text = "Shelter", isChecked = false),
            NoteChecklistItem(id = "item-child-1", text = "Tent poles", isChecked = false),
            NoteChecklistItem(id = "item-child-2", text = "Shock cord", isChecked = false),
            NoteChecklistItem(id = "item-other", text = "Sleeping bag", isChecked = false),
          ),
        ),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    // Open checklist note in SingleNoteView
    composeTestRule.onNodeWithTag("note_card_chk-nest").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("single_note_view").assertIsDisplayed()

    val stepPx = with(composeTestRule.density) { CHECKLIST_INDENT_STEP_DP.dp.toPx() }
    val parentRowBounds = composeTestRule
      .onNodeWithTag("editor_checklist_row_item-parent")
      .fetchSemanticsNode()
      .boundsInRoot
    val child1InitialBounds = composeTestRule
      .onNodeWithTag("editor_checklist_row_item-child-1")
      .fetchSemanticsNode()
      .boundsInRoot
    assertEquals(parentRowBounds.left, child1InitialBounds.left, 1f)

    // 1. Slide 'Tent poles' right by 2.4x stepPx with slight vertical drift -> locks vertically
    //    (does NOT reorder vertically) and locks horizontally at exactly 1 tab width (stepPx)
    composeTestRule.onNodeWithTag("editor_checklist_drag_item-child-1").performTouchInput {
      down(center)
      moveBy(androidx.compose.ui.geometry.Offset(stepPx * 1.2f, 4f))
      advanceEventTime(30L)
      moveBy(androidx.compose.ui.geometry.Offset(stepPx * 1.2f, 40f))
      advanceEventTime(30L)
      up()
    }
    composeTestRule.waitForIdle()

    val child1NestedBounds = composeTestRule
      .onNodeWithTag("editor_checklist_row_item-child-1")
      .fetchSemanticsNode()
      .boundsInRoot
    assertEquals(parentRowBounds.left + stepPx, child1NestedBounds.left, 2f)
    assertEquals(child1InitialBounds.top, child1NestedBounds.top, 2f)

    // 2. Slide 'Shock cord' right -> also locks at 1 tab width under 'Shelter'
    composeTestRule.onNodeWithTag("editor_checklist_drag_item-child-2").performTouchInput {
      down(center)
      moveBy(androidx.compose.ui.geometry.Offset(stepPx * 1.3f, 0f))
      advanceEventTime(30L)
      up()
    }
    composeTestRule.waitForIdle()

    val child2NestedLeft = composeTestRule
      .onNodeWithTag("editor_checklist_row_item-child-2")
      .fetchSemanticsNode()
      .boundsInRoot
      .left
    assertEquals(parentRowBounds.left + stepPx, child2NestedLeft, 2f)

    // 3. Drag top checklist item 'Shelter' vertically past 'Sleeping bag':
    //    - While moving (before up()), 'Tent poles' and 'Shock cord' collapse and '+2' badge shows
    //    - On place (after up()), all nested items uncollapse together in the new position
    val otherBoundsBefore = composeTestRule
      .onNodeWithTag("editor_checklist_row_item-other")
      .fetchSemanticsNode()
      .boundsInRoot
    val dragDownDeltaY = (otherBoundsBefore.bottom - parentRowBounds.top) + 20f

    composeTestRule.onNodeWithTag("editor_checklist_drag_item-parent").performTouchInput {
      down(center)
      moveBy(androidx.compose.ui.geometry.Offset(0f, dragDownDeltaY * 0.5f))
      advanceEventTime(40L)
      moveBy(androidx.compose.ui.geometry.Offset(6f, dragDownDeltaY * 0.5f))
      advanceEventTime(40L)
    }
    composeTestRule.waitForIdle()

    // Collapsed while moving!
    composeTestRule.onNodeWithTag("editor_checklist_row_item-child-1").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_checklist_row_item-child-2").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_checklist_collapsed_badge_item-parent").assertIsDisplayed()

    // Release finger to place
    composeTestRule.onNodeWithTag("editor_checklist_drag_item-parent").performTouchInput {
      up()
    }
    composeTestRule.waitForIdle()

    // Uncollapsed on place!
    composeTestRule.onNodeWithTag("editor_checklist_collapsed_badge_item-parent").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_checklist_row_item-child-1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("editor_checklist_row_item-child-2").assertIsDisplayed()

    // Save by navigating back and verify persisted order, indent levels & single-tab .text formatting
    composeTestRule.onNodeWithTag("single_note_back_button").performClick()
    composeTestRule.waitForIdle()

    val savedNote = repo.loadNotes().single()
    assertEquals(
      listOf("Sleeping bag", "Shelter", "Tent poles", "Shock cord"),
      savedNote.checklistItems.map { it.text },
    )
    assertEquals(listOf(0, 0, 1, 1), savedNote.checklistItems.map { it.indentLevel })
    assertEquals(
      "# Camping Pack\n\n- Sleeping bag\n- Shelter\n\t- Tent poles\n\t- Shock cord",
      savedNote.toText(),
    )
  }

  @Test
  fun notesScreen_pressingReturnWhileEditingChecklistItem_insertsAndFocusesNewItemAfterCursor() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "chk-return",
          title = "Market List",
          isChecklist = true,
          checklistItems = listOf(
            NoteChecklistItem(id = "item-1", text = "Apples Bananas", isChecked = false, indentLevel = 1),
            NoteChecklistItem(id = "item-last", text = "Dates", isChecked = false, indentLevel = 0),
          ),
        ),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("note_card_chk-return").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("single_note_view").assertIsDisplayed()

    // 1. Place cursor between "Apples" and "Bananas", then press Return ("\n") -> splits into "Apples" and "Bananas"
    val firstField = composeTestRule.onNodeWithTag("editor_checklist_text_item-1")
    firstField.performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("editor_checklist_text_item-1").performSemanticsAction(
      androidx.compose.ui.semantics.SemanticsActions.SetSelection
    ) { setSelection ->
      setSelection(6, 7, false)
    }
    composeTestRule.waitForIdle()
    firstField.performTextInput("\n")
    composeTestRule.waitForIdle()

    // Now Move to end of "Bananas" (which is currently focused!) and press Return ("\n") + type "Cherries"
    composeTestRule.onNodeWithText("Bananas").assertIsFocused()
    composeTestRule.onNodeWithText("Bananas").performSemanticsAction(
      androidx.compose.ui.semantics.SemanticsActions.SetSelection
    ) { setSelection ->
      setSelection("Bananas".length, "Bananas".length, false)
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Bananas").performTextInput("\n")
    composeTestRule.waitForIdle()

    // Type into whichever field is now focused (the newly inserted blank checklist item right after "Bananas")
    composeTestRule.onAllNodes(androidx.compose.ui.test.isFocused())[0].performTextInput("Cherries")
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("single_note_back_button").performClick()
    composeTestRule.waitForIdle()

    val saved = repo.loadNotes().single()
    assertEquals(
      listOf("Apples", "Bananas", "Cherries", "Dates"),
      saved.checklistItems.map { it.text },
    )
    assertEquals(
      listOf(1, 1, 1, 0),
      saved.checklistItems.map { it.indentLevel },
    )
  }

  @Test
  fun notesScreen_editingChecklist_floatsListItemInputLikeTakeANoteBar() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "chk-float",
          title = "Packing Checklist",
          isChecklist = true,
          checklistItems = (1..15).map { idx ->
            NoteChecklistItem(id = "f-item-$idx", text = "Checklist item $idx")
          },
        ),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    val quickCaptureBounds = composeTestRule
      .onNodeWithTag("notes_quick_capture_card")
      .fetchSemanticsNode()
      .boundsInRoot

    composeTestRule.onNodeWithTag("note_card_chk-float").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("single_note_view").assertIsDisplayed()

    val viewportBounds = composeTestRule
      .onNodeWithTag("single_note_editor_empty_space")
      .fetchSemanticsNode()
      .boundsInRoot
    val floatingInputCardBounds = composeTestRule
      .onNodeWithTag("editor_checklist_input_card")
      .fetchSemanticsNode()
      .boundsInRoot
    val bottomColorBarBounds = composeTestRule
      .onNodeWithTag("single_note_bottom_color_bar")
      .fetchSemanticsNode()
      .boundsInRoot

    // Matches "Take a note..." floating width, horizontal margins, and pill height
    assertEquals(quickCaptureBounds.left, floatingInputCardBounds.left, 1f)
    assertEquals(quickCaptureBounds.right, floatingInputCardBounds.right, 1f)
    assertEquals(quickCaptureBounds.width, floatingInputCardBounds.width, 1f)
    assertEquals(quickCaptureBounds.height, floatingInputCardBounds.height, 1f)

    // Floats inside the scrollable editor viewport above the bottom bar (not docked outside the scroll viewport)
    assertTrue(
      "Expected checklist input card to float inside editor viewport above bottom bar",
      floatingInputCardBounds.top > viewportBounds.top &&
        floatingInputCardBounds.bottom < viewportBounds.bottom &&
        viewportBounds.bottom <= bottomColorBarBounds.top + 2f,
    )
  }

  @Test
  fun notesScreen_editingChecklist_continuousVerticalDragAcrossMultipleItemsDoesNotStop() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "chk-multi-drag",
          title = "Continuous Reorder",
          isChecklist = true,
          checklistItems = listOf(
            NoteChecklistItem(id = "m-1", text = "First"),
            NoteChecklistItem(id = "m-2", text = "Second"),
            NoteChecklistItem(id = "m-3", text = "Third"),
            NoteChecklistItem(id = "m-4", text = "Fourth"),
          ),
        ),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("note_card_chk-multi-drag").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("single_note_view").assertIsDisplayed()

    val row1Bounds = composeTestRule.onNodeWithTag("editor_checklist_row_m-1").fetchSemanticsNode().boundsInRoot
    val row2Bounds = composeTestRule.onNodeWithTag("editor_checklist_row_m-2").fetchSemanticsNode().boundsInRoot
    val rowStepPx = row2Bounds.top - row1Bounds.top

    // Drag 'First' down one row at a time with full recomposition (waitForIdle) after each single-item swap
    val dragHandle = composeTestRule.onNodeWithTag("editor_checklist_drag_m-1")
    dragHandle.performTouchInput {
      down(center)
      moveBy(androidx.compose.ui.geometry.Offset(0f, rowStepPx * 1.15f))
      advanceEventTime(30L)
    }
    composeTestRule.waitForIdle()

    dragHandle.performTouchInput {
      moveBy(androidx.compose.ui.geometry.Offset(0f, rowStepPx * 1.0f))
      advanceEventTime(30L)
    }
    composeTestRule.waitForIdle()

    dragHandle.performTouchInput {
      moveBy(androidx.compose.ui.geometry.Offset(0f, rowStepPx * 1.0f))
      advanceEventTime(30L)
    }
    composeTestRule.waitForIdle()

    dragHandle.performTouchInput {
      up()
    }
    composeTestRule.waitForIdle()

    val topAfterDownDrag = listOf("m-2", "m-3", "m-4", "m-1").map { id ->
      composeTestRule.onNodeWithTag("editor_checklist_row_$id").fetchSemanticsNode().boundsInRoot.top
    }
    assertTrue(
      "Expected m-1 to drag continuously past all 3 items down to the bottom, got tops=$topAfterDownDrag",
      topAfterDownDrag[0] < topAfterDownDrag[1] &&
        topAfterDownDrag[1] < topAfterDownDrag[2] &&
        topAfterDownDrag[2] < topAfterDownDrag[3],
    )

    // Now drag 'First' continuously back up past multiple items with recompositions between swaps
    dragHandle.performTouchInput {
      down(center)
      moveBy(androidx.compose.ui.geometry.Offset(0f, -rowStepPx * 1.15f))
      advanceEventTime(30L)
    }
    composeTestRule.waitForIdle()

    dragHandle.performTouchInput {
      moveBy(androidx.compose.ui.geometry.Offset(0f, -rowStepPx * 1.0f))
      advanceEventTime(30L)
    }
    composeTestRule.waitForIdle()

    dragHandle.performTouchInput {
      moveBy(androidx.compose.ui.geometry.Offset(0f, -rowStepPx * 1.0f))
      advanceEventTime(30L)
      up()
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("single_note_back_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals(
      listOf("First", "Second", "Third", "Fourth"),
      repo.loadNotes().single().checklistItems.map { it.text },
    )
  }

  @Test
  fun notesScreen_editingChecklistWithKeyboardOpen_positionsListItemInputJustAboveKeyboardLikeAddANote() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "chk-ime",
          title = "Groceries",
          isChecklist = true,
          checklistItems = listOf(
            NoteChecklistItem(id = "i-1", text = "Apples"),
            NoteChecklistItem(id = "i-2", text = "Bread"),
          ),
        ),
      ),
    )

    composeTestRule.setContent {
      val simulatedImePx = with(LocalDensity.current) {
        280.dp.roundToPx()
      }
      ToolboxTheme {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 118.dp),
        ) {
          NotesScreen(
            repository = repo,
            imeBottomInsetOverridePx = simulatedImePx,
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    val addNoteBarBoundsWithKeyboard = composeTestRule
      .onNodeWithTag("notes_quick_capture_card")
      .fetchSemanticsNode()
      .boundsInRoot

    composeTestRule.onNodeWithTag("note_card_chk-ime").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("single_note_view").assertIsDisplayed()

    val checklistInputBoundsWhenUnfocused = composeTestRule
      .onNodeWithTag("editor_checklist_input_card")
      .fetchSemanticsNode()
      .boundsInRoot

    assertTrue(
      "Checklist item input should stay at the bottom (not float above the keyboard) when not focused",
      checklistInputBoundsWhenUnfocused.bottom > addNoteBarBoundsWithKeyboard.bottom + 20f,
    )

    composeTestRule.onNodeWithTag("editor_new_checklist_input").performClick()
    composeTestRule.waitForIdle()

    val checklistInputBoundsWhenFocused = composeTestRule
      .onNodeWithTag("editor_checklist_input_card")
      .fetchSemanticsNode()
      .boundsInRoot

    assertEquals(
      "Checklist item input should sit at the exact same distance just above the keyboard as the add-a-note bar when focused",
      addNoteBarBoundsWithKeyboard.bottom,
      checklistInputBoundsWhenFocused.bottom,
      2f,
    )

    composeTestRule.onNodeWithTag("editor_title_input").performClick()
    composeTestRule.waitForIdle()

    val checklistInputBoundsWhenTitleFocused = composeTestRule
      .onNodeWithTag("editor_checklist_input_card")
      .fetchSemanticsNode()
      .boundsInRoot

    assertEquals(
      "Checklist item input should return to the bottom when another input is focused",
      checklistInputBoundsWhenUnfocused.bottom,
      checklistInputBoundsWhenTitleFocused.bottom,
      2f,
    )
  }

  @Test
  fun todoListScreen_customRecurrence_opensModalSharingCustomRecurrenceContent() {
    val todoRepo = InMemoryTodoListRepository()

    composeTestRule.setContent {
      ToolboxTheme {
        TodoListScreen(repository = todoRepo)
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("todo_input_title").performTextInput("Water ferns")
    composeTestRule.onNodeWithTag("todo_schedule_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("todo_recurrence_custom").performClick()
    composeTestRule.waitForIdle()

    // Modal AlertDialog is displayed (not the full-screen view with back button)
    composeTestRule.onNodeWithTag("custom_recurrence_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("custom_recurrence_back_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("custom_recurrence_cancel_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("custom_recurrence_preview_label").assertIsDisplayed()

    // Shared CustomRecurrenceContent controls are present and interactive
    composeTestRule.onNodeWithTag("todo_custom_recurrence_interval_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("custom_recurrence_unit_selector").assertIsDisplayed()
    composeTestRule.onNodeWithTag("custom_recurrence_ends_never").assertIsDisplayed()

    composeTestRule.onNodeWithTag("todo_custom_recurrence_confirm").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("custom_recurrence_dialog").assertDoesNotExist()
    composeTestRule.onNodeWithTag("todo_schedule_dialog").assertIsDisplayed()
  }

  @Test
  fun todoListScreen_dueNotificationBanner_supportsMarkCompletedAndRescheduleShortcuts() {
    val dueMillis = System.currentTimeMillis() - 5_000L
    val taskA = TodoItem(
      id = "due-task-a",
      title = "Check soldering iron tip",
      scheduledAtMillis = dueMillis,
    )
    val taskB = TodoItem(
      id = "due-task-b",
      title = "Order flux pen",
      scheduledAtMillis = dueMillis,
    )
    val todoRepo = InMemoryTodoListRepository(initialTasks = listOf(taskA, taskB))

    composeTestRule.setContent {
      ToolboxTheme {
        TodoListScreen(repository = todoRepo)
      }
    }
    composeTestRule.waitForIdle()

    // Banner appears with both Mark completed and Reschedule shortcuts
    composeTestRule.onNodeWithTag("todo_due_notification_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_due_notification_complete").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_due_notification_reschedule").assertIsDisplayed()

    // Tap Mark completed on the first due notification -> completes task
    composeTestRule.onNodeWithTag("todo_due_notification_complete").performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, todoRepo.loadTasks().size)

    // Tap Reschedule on the remaining due notification -> opens ScheduleTaskPanel for that task
    composeTestRule.onNodeWithTag("todo_due_notification_reschedule").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("todo_due_notification_banner").assertDoesNotExist()
    composeTestRule.onNodeWithTag("todo_schedule_dialog").assertIsDisplayed()
  }

  @Test
  fun todoListScreen_tappingTaskAndSubtaskText_placesCursorAtTappedOffsetAndSavesWhenSwitching() {
    val task1 = TodoItem(
      id = "tap-task-1",
      title = "Calibrate bench oscilloscope probes",
      subtasks = listOf(
        TodoSubTask(
          id = "tap-sub-1",
          title = "Adjust 10x compensation capacitor",
          isCompleted = false,
        ),
      ),
    )
    val task2 = TodoItem(
      id = "tap-task-2",
      title = "Label BNC cables",
    )
    val todoRepo = InMemoryTodoListRepository(initialTasks = listOf(task1, task2))

    composeTestRule.setContent {
      ToolboxTheme {
        TodoListScreen(repository = todoRepo)
      }
    }
    composeTestRule.waitForIdle()

    // 1. Tap near the beginning of task1's title -> cursor should land near the start (not at the end)
    composeTestRule.onNodeWithTag("todo_item_title_tap-task-1").performTouchInput {
      click(Offset(x = 8f, y = centerY))
    }
    composeTestRule.waitForIdle()

    val startSelection = composeTestRule.onNodeWithTag("todo_edit_title")
      .fetchSemanticsNode()
      .config[SemanticsProperties.TextSelectionRange]
    assertTrue(
      "Expected cursor near start of task title when tapping left edge, got $startSelection",
      startSelection.collapsed && startSelection.start < 5,
    )

    // Insert text at the tapped cursor position, then tap directly into the middle of task2's title
    composeTestRule.onNodeWithTag("todo_edit_title").performTextInput("Now: ")
    composeTestRule.onNodeWithTag("todo_item_title_tap-task-2").performTouchInput {
      click(Offset(x = width * 0.35f, y = centerY))
    }
    composeTestRule.waitForIdle()

    // Verify task1 saved its edit without losing task2's new inline edit session
    assertTrue(
      "Expected task1 edit to be saved when tapping task2",
      todoRepo.loadTasks().first { it.id == "tap-task-1" }.title.startsWith("Now: "),
    )
    val midSelection = composeTestRule.onNodeWithTag("todo_edit_title")
      .fetchSemanticsNode()
      .config[SemanticsProperties.TextSelectionRange]
    assertTrue(
      "Expected cursor inside middle of task2 title, got $midSelection",
      midSelection.collapsed && midSelection.start in 1 until task2.title.length,
    )

    // 2. Tap near the beginning of subtask text -> cursor lands near start of subtask
    composeTestRule.onNodeWithTag("todo_subtask_title_tap-sub-1").performTouchInput {
      click(Offset(x = 6f, y = centerY))
    }
    composeTestRule.waitForIdle()

    val subtaskSelection = composeTestRule.onNodeWithTag("todo_subtask_edit_tap-sub-1")
      .fetchSemanticsNode()
      .config[SemanticsProperties.TextSelectionRange]
    assertTrue(
      "Expected cursor near start of subtask title when tapping left edge, got $subtaskSelection",
      subtaskSelection.collapsed && subtaskSelection.start < 5,
    )
  }

  @Test
  fun todoListScreen_editingExistingTaskOrSubtask_hidesQuickAddBarAndSavedTasksHandle() {
    val task = TodoItem(
      id = "edit-hide-task-1",
      title = "Calibrate oscilloscope probes",
      subtasks = listOf(
        TodoSubTask(
          id = "edit-hide-sub-1",
          title = "Check 10x compensation",
        ),
      ),
    )
    val todoRepo = InMemoryTodoListRepository(initialTasks = listOf(task))

    composeTestRule.setContent {
      ToolboxTheme {
        TodoListScreen(
          repository = todoRepo,
          imeBottomInsetOverridePx = 400,
        )
      }
    }
    composeTestRule.waitForIdle()

    // Idle state: both the quick-add bar and saved tasks grab handle are visible
    composeTestRule.onNodeWithTag("todo_quick_add_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_saved_tasks_panel_toggle").assertIsDisplayed()

    // 1. Editing an existing task title hides both floating bottom controls
    composeTestRule.onNodeWithTag("todo_item_title_edit-hide-task-1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("todo_edit_title").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_quick_add_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("todo_saved_tasks_panel_toggle").assertDoesNotExist()

    // Committing the edit restores both controls
    composeTestRule.onNodeWithTag("todo_edit_title").performImeAction()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("todo_quick_add_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_saved_tasks_panel_toggle").assertIsDisplayed()

    // 2. Editing an existing subtask hides both floating bottom controls
    composeTestRule.onNodeWithTag("todo_subtask_title_edit-hide-sub-1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("todo_subtask_edit_edit-hide-sub-1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_quick_add_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("todo_saved_tasks_panel_toggle").assertDoesNotExist()

    // Committing the subtask edit restores both controls
    composeTestRule.onNodeWithTag("todo_subtask_edit_edit-hide-sub-1").performImeAction()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("todo_quick_add_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_saved_tasks_panel_toggle").assertIsDisplayed()

    // 3. Adding a subtask on an existing task hides both floating bottom controls while focused
    composeTestRule.onNodeWithTag("todo_add_subtask_toggle_edit-hide-task-1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("todo_subtask_input_edit-hide-task-1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_quick_add_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("todo_saved_tasks_panel_toggle").assertDoesNotExist()

    // Closing the subtask input restores both controls
    composeTestRule.onNodeWithTag("todo_add_subtask_toggle_edit-hide-task-1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("todo_quick_add_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("todo_saved_tasks_panel_toggle").assertIsDisplayed()
  }

  @Test
  fun singleNoteEditor_undoAndRedoWorkForTextNoteAndChecklist() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "n-undo",
          title = "Field Notes",
          content = "Initial text",
        ),
        NoteItem(
          id = "chk-undo",
          title = "Packing",
          isChecklist = true,
          checklistItems = listOf(
            NoteChecklistItem(id = "c1", text = "Tent", isChecked = false),
          ),
        ),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    // 1. Text note undo/redo
    composeTestRule.onNodeWithTag("note_card_n-undo").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("editor_undo_button").assertIsDisplayed().assertIsNotEnabled()
    composeTestRule.onNodeWithTag("editor_redo_button").assertIsDisplayed().assertIsNotEnabled()
    composeTestRule.onNodeWithTag("editor_copy_button").assertDoesNotExist()

    composeTestRule.onNodeWithTag("editor_title_input").performTextInput(" 2026")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("editor_undo_button").assertIsEnabled()
    composeTestRule.onNodeWithTag("editor_redo_button").assertIsNotEnabled()

    composeTestRule.onNodeWithTag("editor_undo_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("editor_title_input").assertTextEquals("Field Notes")
    composeTestRule.onNodeWithTag("editor_undo_button").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("editor_redo_button").assertIsEnabled()

    composeTestRule.onNodeWithTag("editor_redo_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("editor_title_input").assertTextEquals("Field Notes 2026")

    composeTestRule.onNodeWithTag("single_note_back_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("Field Notes 2026", repo.loadNotes().first { it.id == "n-undo" }.title)

    // 2. Checklist undo/redo
    composeTestRule.onNodeWithTag("note_card_chk-undo").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("editor_undo_button").assertIsDisplayed().assertIsNotEnabled()
    composeTestRule.onNodeWithTag("editor_redo_button").assertIsDisplayed().assertIsNotEnabled()
    composeTestRule.onNodeWithTag("editor_copy_button").assertDoesNotExist()

    composeTestRule.onNodeWithTag("editor_new_checklist_input").performTextInput("Lantern")
    composeTestRule.onNodeWithTag("editor_add_checklist_item").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Lantern").assertIsDisplayed()
    composeTestRule.onNodeWithTag("editor_undo_button").assertIsEnabled()

    composeTestRule.onNodeWithTag("editor_undo_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Lantern").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_redo_button").assertIsEnabled()

    composeTestRule.onNodeWithTag("editor_redo_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Lantern").assertIsDisplayed()
  }

  @Test
  fun singleNoteEditor_inlineChecklistAddRowAlignsWithCheckboxesAndCreatesFocusedItem() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "chk-inline-add",
          title = "Errands",
          isChecklist = true,
          checklistItems = listOf(
            NoteChecklistItem(id = "e1", text = "Post office", isChecked = false),
            NoteChecklistItem(id = "e2", text = "Hardware store", isChecked = true),
          ),
        ),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("note_card_chk-inline-add").performClick()
    composeTestRule.waitForIdle()

    val checkboxBounds = composeTestRule.onNodeWithTag("editor_checkbox_e1").fetchSemanticsNode().boundsInRoot
    val plusIconBounds = composeTestRule.onNodeWithTag("editor_checklist_inline_add_icon").fetchSemanticsNode().boundsInRoot
    val emptyInputBounds = composeTestRule.onNodeWithTag("editor_checklist_inline_add_input").fetchSemanticsNode().boundsInRoot

    assertEquals(
      "Plus icon should be horizontally aligned with checklist checkboxes",
      checkboxBounds.center.x,
      plusIconBounds.center.x,
      2f,
    )
    assertTrue(
      "Empty input should be directly to the right of the plus icon",
      emptyInputBounds.left >= plusIconBounds.right - 1f,
    )

    // Tapping the empty input next to the plus icon initializes a new empty item at the bottom and focuses it
    composeTestRule.onNodeWithTag("editor_checklist_inline_add_input").performClick()
    composeTestRule.waitForIdle()

    val focusedNode = composeTestRule.onNode(androidx.compose.ui.test.isFocused())
    focusedNode.assertIsDisplayed()
    focusedNode.performTextInput("Pharmacy")
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("single_note_back_button").performClick()
    composeTestRule.waitForIdle()

    val saved = repo.loadNotes().first { it.id == "chk-inline-add" }
    assertEquals(listOf("Post office", "Pharmacy"), saved.uncheckedItems.map { it.text })
    assertEquals(listOf("Hardware store"), saved.checkedItems.map { it.text })
  }

  @Test
  fun singleNoteEditor_checkedItemsPullUpViewAndIconButtonsWork() {
    val repo = InMemoryNotesRepository(
      initialNotes = listOf(
        NoteItem(
          id = "chk-pullup",
          title = "Groceries",
          isChecklist = true,
          checklistItems = listOf(
            NoteChecklistItem(id = "u1", text = "Bread", isChecked = false),
            NoteChecklistItem(id = "c1", text = "Milk", isChecked = true),
            NoteChecklistItem(id = "c2", text = "Eggs", isChecked = true),
          ),
        ),
      ),
    )

    composeTestRule.setContent {
      ToolboxTheme {
        NotesScreen(repository = repo)
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("note_card_chk-pullup").performClick()
    composeTestRule.waitForIdle()

    // Checked items start collapsed in the pull-up sheet, and the grab handle sits between
    // the floating list item input and the bottom color/label bar
    composeTestRule.onNodeWithTag("editor_checked_items_sheet").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_checked_items_panel_toggle").assertIsDisplayed()
    composeTestRule.onNodeWithTag("editor_checked_items_drag_handle").assertIsDisplayed()

    val inputBarBounds = composeTestRule.onNodeWithTag("single_note_bottom_checklist_input_bar").fetchSemanticsNode().boundsInRoot
    val handleBounds = composeTestRule.onNodeWithTag("editor_checked_items_panel_toggle").fetchSemanticsNode().boundsInRoot
    val bottomBarBounds = composeTestRule.onNodeWithTag("single_note_bottom_color_bar").fetchSemanticsNode().boundsInRoot
    assertTrue(
      "Grab handle should sit below the floating list item input",
      handleBounds.top >= inputBarBounds.bottom - 1f,
    )
    assertTrue(
      "Grab handle should sit above the bottom color/label bar",
      handleBounds.bottom <= bottomBarBounds.top + 1f,
    )

    // Tapping the grab handle expands the checked items pull-up view with icon buttons
    composeTestRule.onNodeWithTag("editor_checked_items_panel_toggle").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("editor_checked_items_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithText("Milk").assertIsDisplayed()
    composeTestRule.onNodeWithText("Eggs").assertIsDisplayed()
    composeTestRule.onNodeWithTag("editor_uncheck_all_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("editor_delete_checked_button").assertIsDisplayed()
    composeTestRule.onNodeWithText("Uncheck all").assertDoesNotExist()
    composeTestRule.onNodeWithText("Delete checked").assertDoesNotExist()

    // Tapping Uncheck all icon button unchecks all items and hides the pull-up sheet
    composeTestRule.onNodeWithTag("editor_uncheck_all_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("editor_checked_items_sheet").assertDoesNotExist()
    composeTestRule.onNodeWithTag("editor_checked_items_panel_toggle").assertDoesNotExist()
    composeTestRule.onNodeWithText("Milk").assertIsDisplayed()
    composeTestRule.onNodeWithText("Eggs").assertIsDisplayed()
  }
}
