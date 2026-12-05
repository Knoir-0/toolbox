package dev.knoir.toolbox.ui.tools

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.ui.theme.ToolboxTheme
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class CalculatorScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Before
  fun setup() {
    composeTestRule.setContent {
      ToolboxTheme {
        CalculatorScreen(bottomPadding = 80.dp)
      }
    }
  }

  @Test
  fun testInitialState_displaysZeroAndKeypad() {
    composeTestRule.onNodeWithTag("calculator_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_display_expression").assertTextEquals("0")
    composeTestRule.onNodeWithTag("calculator_key_7").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_key_=").assertIsDisplayed()
  }

  @Test
  fun testSimpleArithmeticOperation() {
    // 7 + 8 = 15
    composeTestRule.onNodeWithTag("calculator_key_7").performClick()
    composeTestRule.onNodeWithTag("calculator_key_+").performClick()
    composeTestRule.onNodeWithTag("calculator_key_8").performClick()
    composeTestRule.waitForIdle()

    // Live preview shows = 15
    composeTestRule.onNodeWithTag("calculator_display_preview").assertTextEquals("= 15")

    // Press equals
    composeTestRule.onNodeWithTag("calculator_key_=").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("calculator_display_expression").assertTextEquals("15")
  }

  @Test
  fun testClearAndBackspace() {
    composeTestRule.onNodeWithTag("calculator_key_9").performClick()
    composeTestRule.onNodeWithTag("calculator_key_5").performClick()
    composeTestRule.onNodeWithTag("calculator_display_expression").assertTextEquals("95")

    composeTestRule.onNodeWithTag("calculator_key_⌫").performClick()
    composeTestRule.onNodeWithTag("calculator_display_expression").assertTextEquals("9")

    composeTestRule.onNodeWithTag("calculator_key_C").performClick()
    composeTestRule.onNodeWithTag("calculator_display_expression").assertTextEquals("0")
  }

  @Test
  fun testScientificDrawerExpansionAndTrig() {
    composeTestRule.onNodeWithTag("calculator_scientific_keypad").assertDoesNotExist()

    // Expand scientific keypad
    composeTestRule.onNodeWithTag("calculator_scientific_toggle_chip").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("calculator_scientific_keypad").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_key_sin").assertIsDisplayed()

    // sin(90) in DEG mode
    composeTestRule.onNodeWithTag("calculator_key_sin").performClick()
    composeTestRule.onNodeWithTag("calculator_key_9").performClick()
    composeTestRule.onNodeWithTag("calculator_key_0").performClick()
    composeTestRule.onNodeWithTag("calculator_key_=").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("calculator_display_expression").assertTextEquals("1")
  }

  @Test
  fun testSmartParenthesis() {
    // Initial state: empty expression (displays 0)
    // Press ( ) -> opens paren "("
    composeTestRule.onNodeWithTag("calculator_key_( )").performClick()
    composeTestRule.onNodeWithTag("calculator_display_expression").assertTextEquals("(")

    // Press 5 -> "(5"
    composeTestRule.onNodeWithTag("calculator_key_5").performClick()
    composeTestRule.onNodeWithTag("calculator_display_expression").assertTextEquals("(5")

    // Press ( ) -> automatically closes paren because unclosed > 0 and ends with digit -> "(5)"
    composeTestRule.onNodeWithTag("calculator_key_( )").performClick()
    composeTestRule.onNodeWithTag("calculator_display_expression").assertTextEquals("(5)")

    // Press + 3 -> "(5)+3"
    composeTestRule.onNodeWithTag("calculator_key_+").performClick()
    composeTestRule.onNodeWithTag("calculator_key_3").performClick()
    composeTestRule.onNodeWithTag("calculator_display_expression").assertTextEquals("(5)+3")

    // Evaluate
    composeTestRule.onNodeWithTag("calculator_key_=").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("calculator_display_expression").assertTextEquals("8")
  }

  @Test
  fun testFunctionsKeypadPercentAndNoParens() {
    // Expand scientific keypad
    composeTestRule.onNodeWithTag("calculator_scientific_toggle_chip").performClick()
    composeTestRule.waitForIdle()

    // Percent key is present in functions
    composeTestRule.onNodeWithTag("calculator_key_%").assertIsDisplayed()

    // Separate parenthesis keys are removed from functions
    composeTestRule.onNodeWithTag("calculator_key_(").assertDoesNotExist()
    composeTestRule.onNodeWithTag("calculator_key_)").assertDoesNotExist()

    // Test percent calculation: 50% = 0.5
    composeTestRule.onNodeWithTag("calculator_key_5").performClick()
    composeTestRule.onNodeWithTag("calculator_key_0").performClick()
    composeTestRule.onNodeWithTag("calculator_key_%").performClick()
    composeTestRule.onNodeWithTag("calculator_key_=").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("calculator_display_expression").assertTextEquals("0.5")
  }

  @Test
  fun testHistorySheetOpenAndClose() {
    // Perform calculation 4 * 5 = 20
    composeTestRule.onNodeWithTag("calculator_key_4").performClick()
    composeTestRule.onNodeWithTag("calculator_key_×").performClick()
    composeTestRule.onNodeWithTag("calculator_key_5").performClick()
    composeTestRule.onNodeWithTag("calculator_key_=").performClick()
    composeTestRule.waitForIdle()

    // Open history via bottom pull-up panel toggle
    composeTestRule.onNodeWithTag("calculator_history_panel_toggle").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("calculator_history_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_clear_history_button").assertIsDisplayed()

    // Close history
    composeTestRule.onNodeWithContentDescription("Close history").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("calculator_history_sheet").assertDoesNotExist()
  }

  @Test
  fun testHistoryPullUpPanel_dragHandleKeepsDisplayCardLive() {
    // Perform calculation 6 + 7 = 13
    composeTestRule.onNodeWithTag("calculator_key_6").performClick()
    composeTestRule.onNodeWithTag("calculator_key_+").performClick()
    composeTestRule.onNodeWithTag("calculator_key_7").performClick()
    composeTestRule.onNodeWithTag("calculator_key_=").performClick()
    composeTestRule.waitForIdle()

    // Collapsed grab handle bar displays preview at the bottom
    val toggleBar = composeTestRule.onNodeWithTag("calculator_history_panel_toggle")
    toggleBar.assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_history_drag_handle", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithText("Last: = 13", useUnmergedTree = true).assertIsDisplayed()

    val collapsedBarTop = toggleBar.getUnclippedBoundsInRoot().top

    // Drag up on the grab handle bar to expand calculation history
    toggleBar.performTouchInput {
      swipeUp(startY = centerY, endY = centerY - 600f)
    }
    composeTestRule.waitForIdle()

    // History panel expands below the risen grab handle while keeping the Display Card visible above it
    composeTestRule.onNodeWithTag("calculator_history_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_display_card").assertIsDisplayed()
    val expandedBarTop = toggleBar.getUnclippedBoundsInRoot().top
    val displayBottom = composeTestRule.onNodeWithTag("calculator_display_card").getUnclippedBoundsInRoot().bottom
    assertTrue("Grab handle should rise up when expanded", expandedBarTop < collapsedBarTop)
    assertTrue("Grab handle should sit below the live display card", expandedBarTop >= displayBottom - 4.dp)

    // Drag down on the grab handle bar to collapse history and restore keypad
    toggleBar.performTouchInput {
      swipeDown(startY = centerY, endY = centerY + 600f)
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("calculator_history_sheet").assertDoesNotExist()
    composeTestRule.onNodeWithTag("calculator_main_keypad").assertIsDisplayed()
  }

  @Test
  fun testToolbarAndPillNavigationBarAndUnitConverterLink() {
    // Toolbar and pill navigation bar are displayed at the top
    composeTestRule.onNodeWithTag("calculator_toolbar_title").assertTextEquals("Calculate")
    composeTestRule.onNodeWithTag("calculator_pill_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_angle_mode_chip").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_scientific_toggle_chip").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_unit_converter_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_copy_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_history_button").assertDoesNotExist()

    // Enter an expression: 25 + 17 (live preview = 42)
    composeTestRule.onNodeWithTag("calculator_key_2").performClick()
    composeTestRule.onNodeWithTag("calculator_key_5").performClick()
    composeTestRule.onNodeWithTag("calculator_key_+").performClick()
    composeTestRule.onNodeWithTag("calculator_key_1").performClick()
    composeTestRule.onNodeWithTag("calculator_key_7").performClick()
    composeTestRule.waitForIdle()

    // Click the Unit Converter link button on the pill navigation bar
    composeTestRule.onNodeWithTag("calculator_unit_converter_button").performClick()
    composeTestRule.waitForIdle()

    // Unit Converter opens with its toolbar, pill navigation bar, and the prefilled parseable value ("42")
    composeTestRule.onNodeWithTag("unit_converter_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("unit_converter_toolbar_title").assertTextEquals("Units")
    composeTestRule.onNodeWithTag("unit_converter_pill_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("unit_converter_category_chip_LENGTH").assertIsDisplayed()
    composeTestRule.onNodeWithTag("unit_converter_category_chip_WEIGHT").assertIsDisplayed()
    composeTestRule.onNodeWithTag("unit_converter_input").assertTextEquals("42")
  }

  @Test
  fun testGraphModeToggleAndAnalysisTabs() {
    composeTestRule.onNodeWithTag("calculator_graph_toggle_chip").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_graph_view").assertDoesNotExist()

    // Switch to Graph mode
    composeTestRule.onNodeWithTag("calculator_graph_toggle_chip").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("calculator_graph_view").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_graph_canvas").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_graph_readout_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_graph_fn_chip_0").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_graph_fn_chip_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_graph_trace_slider").assertIsDisplayed()

    // Switch analysis tabs: Table & Integral
    composeTestRule.onNodeWithTag("calculator_graph_analysis_tab_table").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("calculator_graph_table_list").assertIsDisplayed()

    composeTestRule.onNodeWithTag("calculator_graph_analysis_tab_integral").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("calculator_graph_integral_result").assertIsDisplayed()

    // Open Add Function dialog
    composeTestRule.onNodeWithTag("calculator_graph_add_fn_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("calculator_graph_fn_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("calculator_graph_fn_cancel").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("calculator_graph_fn_dialog").assertDoesNotExist()
  }
}
