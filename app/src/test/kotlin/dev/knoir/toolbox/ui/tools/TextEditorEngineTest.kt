package dev.knoir.toolbox.ui.tools

import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.ToolCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextEditorEngineTest {

  @Test
  fun toolEnum_includesTextEditorInFilesCategory() {
    assertEquals("Text Editor", Tool.TEXT_EDITOR.title)
    assertEquals(ToolCategory.FILES, Tool.TEXT_EDITOR.category)
    assertTrue(Tool.entries.indexOf(Tool.TEXT_EDITOR) < Tool.entries.indexOf(Tool.SETTINGS))
  }

  @Test
  fun history_supportsUndoRedoAndClearsRedoOnNewPush() {
    val history = TextEditorHistory()
    assertFalse(history.canUndo)
    assertFalse(history.canRedo)

    history.push(TextEditorSnapshot("hello", 5, 5))
    history.push(TextEditorSnapshot("hello world", 11, 11))
    assertTrue(history.canUndo)
    assertFalse(history.canRedo)

    val undone1 = history.undo(TextEditorSnapshot("hello world!", 12, 12))
    assertEquals(TextEditorSnapshot("hello world", 11, 11), undone1)
    assertTrue(history.canUndo)
    assertTrue(history.canRedo)

    val undone2 = history.undo(undone1!!)
    assertEquals(TextEditorSnapshot("hello", 5, 5), undone2)
    assertFalse(history.canUndo)
    assertTrue(history.canRedo)
    assertNull(history.undo(undone2!!))

    val redone1 = history.redo(undone2)
    assertEquals(TextEditorSnapshot("hello world", 11, 11), redone1)
    assertTrue(history.canUndo)
    assertTrue(history.canRedo)

    // Pushing a new edit clears the redo stack
    history.push(TextEditorSnapshot("hello world", 11, 11))
    assertFalse(history.canRedo)
  }

  @Test
  fun history_boundsMaxEntries() {
    val history = TextEditorHistory(maxEntries = 3)
    history.push(TextEditorSnapshot("a"))
    history.push(TextEditorSnapshot("b"))
    history.push(TextEditorSnapshot("c"))
    history.push(TextEditorSnapshot("d"))

    assertEquals(3, history.undoCount)
    assertEquals("d", history.undo(TextEditorSnapshot("e"))?.text)
    assertEquals("c", history.undo(TextEditorSnapshot("d"))?.text)
    assertEquals("b", history.undo(TextEditorSnapshot("c"))?.text)
    assertNull(history.undo(TextEditorSnapshot("b")))
  }

  @Test
  fun shouldPushNewUndoSnapshot_coalescesFastTypingAndSplitsOnBoundaries() {
    // First edit always pushes
    assertTrue(
      TextEditorEngine.shouldPushNewUndoSnapshot(
        previousText = "",
        newText = "a",
        lastPushTimestampMs = 0L,
        nowMs = 100L,
        hasPendingHistory = false,
      ),
    )

    // Rapid single-char typing within window coalesces
    assertFalse(
      TextEditorEngine.shouldPushNewUndoSnapshot(
        previousText = "a",
        newText = "ab",
        lastPushTimestampMs = 100L,
        nowMs = 300L,
        hasPendingHistory = true,
      ),
    )

    // Space / newline / paste / timeout opens a new snapshot
    assertTrue(
      TextEditorEngine.shouldPushNewUndoSnapshot(
        previousText = "ab",
        newText = "ab ",
        lastPushTimestampMs = 100L,
        nowMs = 300L,
        hasPendingHistory = true,
      ),
    )
    assertTrue(
      TextEditorEngine.shouldPushNewUndoSnapshot(
        previousText = "ab",
        newText = "ab\n",
        lastPushTimestampMs = 100L,
        nowMs = 300L,
        hasPendingHistory = true,
      ),
    )
    assertTrue(
      TextEditorEngine.shouldPushNewUndoSnapshot(
        previousText = "ab",
        newText = "ab pasted",
        lastPushTimestampMs = 100L,
        nowMs = 300L,
        hasPendingHistory = true,
      ),
    )
    assertTrue(
      TextEditorEngine.shouldPushNewUndoSnapshot(
        previousText = "ab",
        newText = "abc",
        lastPushTimestampMs = 100L,
        nowMs = 1000L,
        hasPendingHistory = true,
      ),
    )
  }

  @Test
  fun findMatches_handlesCaseInsensitiveAndCaseSensitiveSearch() {
    val text = "Hello world, hello WORLD, HeLLo"

    val insensitive = TextEditorEngine.findMatches(text, "hello", matchCase = false)
    assertEquals(
      listOf(
        TextSearchMatch(0, 5),
        TextSearchMatch(13, 18),
        TextSearchMatch(26, 31),
      ),
      insensitive,
    )

    val sensitive = TextEditorEngine.findMatches(text, "hello", matchCase = true)
    assertEquals(listOf(TextSearchMatch(13, 18)), sensitive)

    assertTrue(TextEditorEngine.findMatches(text, "", matchCase = false).isEmpty())
    assertTrue(TextEditorEngine.findMatches(text, "missing", matchCase = false).isEmpty())
  }

  @Test
  fun matchNavigation_wrapsAroundForwardAndBackward() {
    val matches = listOf(
      TextSearchMatch(0, 3),
      TextSearchMatch(10, 13),
      TextSearchMatch(20, 23),
    )

    assertEquals(1, TextEditorEngine.nearestMatchIndexAtOrAfter(matches, 5))
    assertEquals(0, TextEditorEngine.nearestMatchIndexAtOrAfter(matches, 25))

    assertEquals(1, TextEditorEngine.nextMatchIndex(matches, 0))
    assertEquals(2, TextEditorEngine.nextMatchIndex(matches, 1))
    assertEquals(0, TextEditorEngine.nextMatchIndex(matches, 2))

    assertEquals(2, TextEditorEngine.previousMatchIndex(matches, 0))
    assertEquals(0, TextEditorEngine.previousMatchIndex(matches, 1))
    assertEquals(1, TextEditorEngine.previousMatchIndex(matches, 2))
  }

  @Test
  fun replaceMatchAndReplaceAll_updateTextAccurately() {
    val text = "foo bar foo baz FOO"
    val matches = TextEditorEngine.findMatches(text, "foo", matchCase = false)
    assertEquals(3, matches.size)

    val (singleUpdated, cursor) = TextEditorEngine.replaceMatch(text, matches[1], "qux")
    assertEquals("foo bar qux baz FOO", singleUpdated)
    assertEquals(11, cursor)

    val (allUpdated, count) = TextEditorEngine.replaceAll(text, "foo", "qux", matchCase = false)
    assertEquals("qux bar qux baz qux", allUpdated)
    assertEquals(3, count)

    val (caseUpdated, caseCount) = TextEditorEngine.replaceAll(text, "foo", "qux", matchCase = true)
    assertEquals("qux bar qux baz FOO", caseUpdated)
    assertEquals(2, caseCount)
  }
}
