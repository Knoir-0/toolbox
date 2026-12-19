package dev.knoir.toolbox.ui.tools

import java.util.Locale

/**
 * Snapshot of text content and cursor selection stored in [TextEditorHistory].
 */
data class TextEditorSnapshot(
  val text: String,
  val selectionStart: Int = text.length,
  val selectionEnd: Int = selectionStart,
) {
  fun coerced(): TextEditorSnapshot {
    val maxIdx = text.length
    val s = selectionStart.coerceIn(0, maxIdx)
    val e = selectionEnd.coerceIn(0, maxIdx)
    return if (s == selectionStart && e == selectionEnd) this else copy(selectionStart = s, selectionEnd = e)
  }
}

/**
 * Bounded undo/redo stack for [TextEditorScreen].
 */
class TextEditorHistory(
  private val maxEntries: Int = DEFAULT_MAX_HISTORY,
) {
  private val undoStack = ArrayDeque<TextEditorSnapshot>()
  private val redoStack = ArrayDeque<TextEditorSnapshot>()

  val canUndo: Boolean
    get() = undoStack.isNotEmpty()

  val canRedo: Boolean
    get() = redoStack.isNotEmpty()

  val undoCount: Int
    get() = undoStack.size

  val redoCount: Int
    get() = redoStack.size

  fun push(snapshot: TextEditorSnapshot) {
    val clean = snapshot.coerced()
    if (undoStack.lastOrNull()?.text == clean.text) return
    undoStack.addLast(clean)
    while (undoStack.size > maxEntries) {
      undoStack.removeFirst()
    }
    redoStack.clear()
  }

  fun undo(current: TextEditorSnapshot): TextEditorSnapshot? {
    if (undoStack.isEmpty()) return null
    val previous = undoStack.removeLast()
    redoStack.addLast(current.coerced())
    return previous
  }

  fun redo(current: TextEditorSnapshot): TextEditorSnapshot? {
    if (redoStack.isEmpty()) return null
    val next = redoStack.removeLast()
    undoStack.addLast(current.coerced())
    return next
  }

  fun clear() {
    undoStack.clear()
    redoStack.clear()
  }

  companion object {
    const val DEFAULT_MAX_HISTORY = 100
  }
}

/**
 * Character range `[start, endExclusive)` of a Find match within a text document.
 */
data class TextSearchMatch(
  val start: Int,
  val endExclusive: Int,
)

/**
 * Pure text-editing engine supporting undo/redo coalescing and Find & Replace operations.
 */
object TextEditorEngine {

  const val UNDO_COALESCE_WINDOW_MS = 700L

  /**
   * Decides whether a user edit from [previousText] to [newText] should open a new undo snapshot
   * (rather than coalescing into the current typing burst).
   */
  fun shouldPushNewUndoSnapshot(
    previousText: String,
    newText: String,
    lastPushTimestampMs: Long,
    nowMs: Long,
    hasPendingHistory: Boolean,
  ): Boolean {
    if (previousText == newText) return false
    if (!hasPendingHistory) return true
    if (nowMs - lastPushTimestampMs >= UNDO_COALESCE_WINDOW_MS) return true

    val delta = kotlin.math.abs(newText.length - previousText.length)
    // Paste, bulk delete, or replacement
    if (delta > 1) return true

    // Word or line boundary (space, tab, newline)
    if (newText.length == previousText.length + 1) {
      val inserted = findSingleInsertedChar(previousText, newText)
      if (inserted == '\n' || inserted == ' ' || inserted == '\t') return true
    } else if (previousText.length == newText.length + 1) {
      val deleted = findSingleInsertedChar(newText, previousText)
      if (deleted == '\n') return true
    }
    return false
  }

  private fun findSingleInsertedChar(shorter: String, longer: String): Char? {
    if (longer.length != shorter.length + 1) return null
    var i = 0
    while (i < shorter.length && shorter[i] == longer[i]) {
      i++
    }
    return longer.getOrNull(i)
  }

  /**
   * Finds all non-overlapping occurrences of [query] in [text].
   */
  fun findMatches(
    text: String,
    query: String,
    matchCase: Boolean = false,
  ): List<TextSearchMatch> {
    if (query.isEmpty() || text.isEmpty()) return emptyList()
    val haystack = if (matchCase) text else text.lowercase(Locale.ROOT)
    val needle = if (matchCase) query else query.lowercase(Locale.ROOT)
    if (needle.isEmpty()) return emptyList()

    val results = mutableListOf<TextSearchMatch>()
    var index = haystack.indexOf(needle, startIndex = 0)
    while (index >= 0) {
      val end = (index + needle.length).coerceAtMost(text.length)
      results.add(TextSearchMatch(start = index, endExclusive = end))
      index = haystack.indexOf(needle, startIndex = end)
    }
    return results
  }

  /**
   * Returns the index of the first match starting at or after [cursorOffset], wrapping to `0`
   * if none exist after the cursor, or `-1` if [matches] is empty.
   */
  fun nearestMatchIndexAtOrAfter(
    matches: List<TextSearchMatch>,
    cursorOffset: Int,
  ): Int {
    if (matches.isEmpty()) return -1
    val found = matches.indexOfFirst { it.start >= cursorOffset }
    return if (found >= 0) found else 0
  }

  /**
   * Advances to the next match with wrap-around, or `-1` if [matches] is empty.
   */
  fun nextMatchIndex(
    matches: List<TextSearchMatch>,
    currentIndex: Int,
  ): Int {
    if (matches.isEmpty()) return -1
    if (currentIndex !in matches.indices) return 0
    return (currentIndex + 1) % matches.size
  }

  /**
   * Moves to the previous match with wrap-around, or `-1` if [matches] is empty.
   */
  fun previousMatchIndex(
    matches: List<TextSearchMatch>,
    currentIndex: Int,
  ): Int {
    if (matches.isEmpty()) return -1
    if (currentIndex !in matches.indices) return matches.lastIndex
    return (currentIndex - 1 + matches.size) % matches.size
  }

  /**
   * Replaces a single [match] in [text] with [replacement], returning `(updatedText, newCursorOffset)`.
   */
  fun replaceMatch(
    text: String,
    match: TextSearchMatch,
    replacement: String,
  ): Pair<String, Int> {
    val safeStart = match.start.coerceIn(0, text.length)
    val safeEnd = match.endExclusive.coerceIn(safeStart, text.length)
    val updated = buildString(text.length - (safeEnd - safeStart) + replacement.length) {
      append(text, 0, safeStart)
      append(replacement)
      append(text, safeEnd, text.length)
    }
    return updated to (safeStart + replacement.length)
  }

  /**
   * Replaces all non-overlapping occurrences of [query] in [text] with [replacement],
   * returning `(updatedText, replacementCount)`.
   */
  fun replaceAll(
    text: String,
    query: String,
    replacement: String,
    matchCase: Boolean = false,
  ): Pair<String, Int> {
    val matches = findMatches(text = text, query = query, matchCase = matchCase)
    if (matches.isEmpty()) return text to 0

    val sb = StringBuilder(text.length)
    var cursor = 0
    for (match in matches) {
      sb.append(text, cursor, match.start)
      sb.append(replacement)
      cursor = match.endExclusive
    }
    sb.append(text, cursor, text.length)
    return sb.toString() to matches.size
  }
}
