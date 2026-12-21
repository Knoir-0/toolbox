package dev.knoir.toolbox.ui.tools

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TodoListTest {

  @Test
  fun todoItem_serializesAndDeserializesCorrectly() {
    val item = TodoItem(
      id = "test-uuid-1234",
      title = "Buy fresh strings",
      subtasks = listOf(
        TodoSubTask(id = "sub-1", title = "Check gauge 10-46", isCompleted = true),
        TodoSubTask(id = "sub-2", title = "Get spare high E", isCompleted = false),
      ),
      createdAt = 1699900000000L,
    )

    val json = item.toJson()
    val restored = TodoItem.fromJson(json)

    assertEquals("test-uuid-1234", restored.id)
    assertEquals("Buy fresh strings", restored.title)
    assertEquals(1699900000000L, restored.createdAt)
    assertEquals(2, restored.subtasks.size)
    assertEquals("sub-1", restored.subtasks[0].id)
    assertEquals("Check gauge 10-46", restored.subtasks[0].title)
    assertTrue(restored.subtasks[0].isCompleted)
    assertEquals("sub-2", restored.subtasks[1].id)
    assertFalse(restored.subtasks[1].isCompleted)
  }

  @Test
  fun todoItem_fromJson_handlesMissingOptionalFields() {
    val json = JSONObject().apply {
      put("title", "Minimal task")
    }
    val item = TodoItem.fromJson(json)

    assertEquals("Minimal task", item.title)
    assertNotNull(item.id)
    assertTrue(item.subtasks.isEmpty())
  }

  @Test
  fun inMemoryRepository_loadsAndSavesTasks() {
    val repo = InMemoryTodoListRepository()
    assertTrue(repo.loadTasks().isEmpty())

    val tasks = listOf(
      TodoItem(title = "Task 1"),
      TodoItem(title = "Task 2"),
    )
    repo.saveTasks(tasks)

    val loaded = repo.loadTasks()
    assertEquals(2, loaded.size)
    assertEquals("Task 1", loaded[0].title)
    assertEquals("Task 2", loaded[1].title)

    // Completed tasks
    assertTrue(repo.loadCompletedTasks().isEmpty())
    val completed = listOf(
      TodoItem(title = "Finished Task", subtasks = listOf(TodoSubTask(title = "Sub 1", isCompleted = true))),
    )
    repo.saveCompletedTasks(completed)
    val loadedCompleted = repo.loadCompletedTasks()
    assertEquals(1, loadedCompleted.size)
    assertEquals("Finished Task", loadedCompleted[0].title)
    assertEquals(1, loadedCompleted[0].subtasks.size)

    // Saved tasks
    assertTrue(repo.loadSavedTasks().isEmpty())
    val templates = listOf(
      TodoItem(title = "Template 1", subtasks = listOf(TodoSubTask(title = "Sub A"))),
    )
    repo.saveSavedTasks(templates)
    val loadedSaved = repo.loadSavedTasks()
    assertEquals(1, loadedSaved.size)
    assertEquals("Template 1", loadedSaved[0].title)
    assertEquals("Sub A", loadedSaved[0].subtasks[0].title)
  }

  @Test
  fun engine_managesSubtasksCorrectly() {
    val task = TodoItem(id = "t1", title = "Parent Task")
    val list = listOf(task)

    // Add subtask 1
    val withSub1 = TodoListEngine.addSubTask(list, taskId = "t1", subtaskTitle = "Step 1")
    assertEquals(1, withSub1[0].subtasks.size)
    assertEquals("Step 1", withSub1[0].subtasks[0].title)
    assertFalse(withSub1[0].subtasks[0].isCompleted)

    // Add subtask 2
    val withSub2 = TodoListEngine.addSubTask(withSub1, taskId = "t1", subtaskTitle = "Step 2")
    assertEquals(2, withSub2[0].subtasks.size)
    val sub1Id = withSub2[0].subtasks[0].id
    val sub2Id = withSub2[0].subtasks[1].id

    // Toggle subtask 1
    val toggled = TodoListEngine.toggleSubTask(withSub2, taskId = "t1", subtaskId = sub1Id)
    assertTrue(toggled[0].subtasks.first { it.id == sub1Id }.isCompleted)
    assertFalse(toggled[0].subtasks.first { it.id == sub2Id }.isCompleted)

    // Toggle subtask 1 back
    val untoggled = TodoListEngine.toggleSubTask(toggled, taskId = "t1", subtaskId = sub1Id)
    assertFalse(untoggled[0].subtasks.first { it.id == sub1Id }.isCompleted)

    // Delete subtask 2
    val afterDelete = TodoListEngine.deleteSubTask(untoggled, taskId = "t1", subtaskId = sub2Id)
    assertEquals(1, afterDelete[0].subtasks.size)
    assertEquals(sub1Id, afterDelete[0].subtasks[0].id)

    // Update subtask 1 title inline
    val afterUpdate = TodoListEngine.updateSubTaskTitle(afterDelete, taskId = "t1", subtaskId = sub1Id, newTitle = "Updated step 1")
    assertEquals("Updated step 1", afterUpdate[0].subtasks[0].title)

    // Reorder subtasks
    val taskWithThree = TodoListEngine.addSubTask(
      TodoListEngine.addSubTask(afterUpdate, taskId = "t1", subtaskTitle = "Step 2"),
      taskId = "t1",
      subtaskTitle = "Step 3",
    )
    assertEquals(3, taskWithThree[0].subtasks.size)
    assertEquals("Updated step 1", taskWithThree[0].subtasks[0].title)
    assertEquals("Step 2", taskWithThree[0].subtasks[1].title)
    assertEquals("Step 3", taskWithThree[0].subtasks[2].title)

    // Move Step 3 from index 2 to index 0
    val reordered = TodoListEngine.reorderSubTasks(taskWithThree, taskId = "t1", fromIndex = 2, toIndex = 0)
    assertEquals("Step 3", reordered[0].subtasks[0].title)
    assertEquals("Updated step 1", reordered[0].subtasks[1].title)
    assertEquals("Step 2", reordered[0].subtasks[2].title)

    // Subtasks open by default
    assertFalse(reordered[0].isSubtasksCollapsed)

    // Toggle collapse
    val collapsed = TodoListEngine.toggleSubtasksCollapsed(reordered, taskId = "t1")
    assertTrue(collapsed[0].isSubtasksCollapsed)

    // Toggle expand
    val expanded = TodoListEngine.toggleSubtasksCollapsed(collapsed, taskId = "t1")
    assertFalse(expanded[0].isSubtasksCollapsed)
  }

  @Test
  fun historyManager_supportsUndoAndRedo() {
    val initial = listOf(TodoItem(title = "Task 1"))
    val history = TodoHistoryManager(initial)

    assertFalse(history.canUndo)
    assertFalse(history.canRedo)

    // Add a new task (Action 1)
    val state2 = listOf(TodoItem(title = "Task 2"), TodoItem(title = "Task 1"))
    history.applyAction(state2)

    assertTrue(history.canUndo)
    assertFalse(history.canRedo)
    assertEquals(state2, history.currentTasks)

    // Add another task (Action 2)
    val state3 = listOf(TodoItem(title = "Task 3"), TodoItem(title = "Task 2"), TodoItem(title = "Task 1"))
    history.applyAction(state3)

    assertTrue(history.canUndo)
    assertFalse(history.canRedo)
    assertEquals(state3, history.currentTasks)

    // Undo -> restores state2
    val undone = history.undo()
    assertEquals(state2, undone?.tasks)
    assertEquals(state2, history.currentTasks)
    assertTrue(history.canUndo)
    assertTrue(history.canRedo)

    // Undo again -> restores initial
    val undone2 = history.undo()
    assertEquals(initial, undone2?.tasks)
    assertEquals(initial, history.currentTasks)
    assertFalse(history.canUndo)
    assertTrue(history.canRedo)

    // Redo -> restores state2
    val redone = history.redo()
    assertEquals(state2, redone?.tasks)
    assertEquals(state2, history.currentTasks)
    assertTrue(history.canUndo)
    assertTrue(history.canRedo)

    // New action invalidates redo stack
    val state4 = listOf(TodoItem(title = "Task 4"))
    history.applyAction(state4)
    assertTrue(history.canUndo)
    assertFalse(history.canRedo)
  }

  @Test
  fun engine_reordersTasksCorrectly() {
    val t1 = TodoItem(title = "A")
    val t2 = TodoItem(title = "B")
    val t3 = TodoItem(title = "C")
    val list = listOf(t1, t2, t3)

    // Move A to index 2: [B, C, A]
    val reordered = TodoListEngine.reorderTasks(list, fromIndex = 0, toIndex = 2)
    assertEquals(listOf("B", "C", "A"), reordered.map { it.title })

    // Move A back to index 1: [B, A, C]
    val reorderedBack = TodoListEngine.reorderTasks(reordered, fromIndex = 2, toIndex = 1)
    assertEquals(listOf("B", "A", "C"), reorderedBack.map { it.title })

    // Invalid index does nothing
    val noOp = TodoListEngine.reorderTasks(list, fromIndex = -1, toIndex = 2)
    assertEquals(list, noOp)
  }

  @Test
  fun repository_completedToday_incrementsAndResetsAtMidnight() {
    val repo = InMemoryTodoListRepository()
    val day1 = "2026-11-09"
    val day2 = "2026-11-10" // After midnight

    // Initially 0
    assertEquals(0, repo.getCompletedTodayCount(day1))

    // Set/increment count on day 1
    repo.setCompletedTodayCount(5, day1)
    assertEquals(5, repo.getCompletedTodayCount(day1))

    // Once midnight passes (day 2), count automatically resets to 0!
    assertEquals(0, repo.getCompletedTodayCount(day2))

    // Setting count on day 2 stores count for day 2
    repo.setCompletedTodayCount(1, day2)
    assertEquals(1, repo.getCompletedTodayCount(day2))
  }

  @Test
  fun historyManager_tracksCompletedTodayAcrossUndoRedo() {
    val initial = listOf(TodoItem(title = "Task 1"))
    val history = TodoHistoryManager(initialTasks = initial, initialCompletedToday = 0)

    assertEquals(0, history.currentCompletedToday)

    // Complete task -> 0 active tasks, 1 completed today
    history.applyAction(emptyList(), newCompletedToday = 1)
    assertEquals(1, history.currentCompletedToday)
    assertEquals(0, history.currentTasks.size)

    // Undo -> restores task and reverts completed today counter back to 0!
    val undone = history.undo()
    assertNotNull(undone)
    assertEquals(0, history.currentCompletedToday)
    assertEquals(1, history.currentTasks.size)

    // Redo -> restores 1 completed today
    val redone = history.redo()
    assertNotNull(redone)
    assertEquals(1, history.currentCompletedToday)
    assertEquals(0, history.currentTasks.size)
  }

  @Test
  fun engine_calculateDragReorder_handlesVariableHeightsAndHysteresis() {
    val t1 = TodoItem(id = "t1", title = "Tall task with subtasks")
    val t2 = TodoItem(id = "t2", title = "Compact task 1")
    val t3 = TodoItem(id = "t3", title = "Compact task 2")
    val initial = listOf(t1, t2, t3)

    // t1 is 450px tall, while t2 and t3 are 140px tall; spacing is 10px
    val heights = mapOf(
      "t1" to 450f,
      "t2" to 140f,
      "t3" to 140f,
    )

    // Dragging compact t2 down toward compact t3 should use t3's step (140 + 10 = 150px),
    // NOT t1's height (450px). Threshold = 150 * 0.55 = 82.5px.
    val beforeThreshold = TodoListEngine.calculateDragReorder(
      items = initial,
      draggedId = "t2",
      idSelector = { it.id },
      currentOffsetY = 80f,
      itemHeightsPx = heights,
      defaultItemHeightPx = 140f,
      itemSpacingPx = 10f,
    )
    assertFalse(beforeThreshold.moved)
    assertEquals(listOf("t1", "t2", "t3"), beforeThreshold.items.map { it.id })
    assertEquals(80f, beforeThreshold.remainingOffsetY, 0.01f)

    // Dragging past 82.5px swaps t2 and t3 and subtracts 150px from offset
    val swappedDown = TodoListEngine.calculateDragReorder(
      items = initial,
      draggedId = "t2",
      idSelector = { it.id },
      currentOffsetY = 90f,
      itemHeightsPx = heights,
      defaultItemHeightPx = 140f,
      itemSpacingPx = 10f,
    )
    assertTrue(swappedDown.moved)
    assertEquals(1, swappedDown.fromIndex)
    assertEquals(2, swappedDown.toIndex)
    assertEquals(listOf("t1", "t3", "t2"), swappedDown.items.map { it.id })
    assertEquals(-60f, swappedDown.remainingOffsetY, 0.01f)

    // Immediately holding steady or nudging slightly (-60f) does NOT oscillate back
    val steadyAfterSwap = TodoListEngine.calculateDragReorder(
      items = swappedDown.items,
      draggedId = "t2",
      idSelector = { it.id },
      currentOffsetY = swappedDown.remainingOffsetY,
      itemHeightsPx = heights,
      defaultItemHeightPx = 140f,
      itemSpacingPx = 10f,
    )
    assertFalse(steadyAfterSwap.moved)
    assertEquals(listOf("t1", "t3", "t2"), steadyAfterSwap.items.map { it.id })
  }

  @Test
  fun engine_calculateDragReorder_supportsMultiItemFastDragAndBoundaryClamping() {
    val s1 = TodoSubTask(id = "s1", title = "Step 1")
    val s2 = TodoSubTask(id = "s2", title = "Step 2")
    val s3 = TodoSubTask(id = "s3", title = "Step 3")
    val subtasks = listOf(s1, s2, s3)
    val heights = mapOf("s1" to 40f, "s2" to 40f, "s3" to 40f)

    // Each step is 40 + 6 = 46px. Dragging s1 down by +120px crosses both s2 and s3 in one step.
    val fastMove = TodoListEngine.calculateDragReorder(
      items = subtasks,
      draggedId = "s1",
      idSelector = { it.id },
      currentOffsetY = 120f,
      itemHeightsPx = heights,
      defaultItemHeightPx = 40f,
      itemSpacingPx = 6f,
      maxOverscrollPx = 4f,
    )
    assertTrue(fastMove.moved)
    assertEquals(0, fastMove.fromIndex)
    assertEquals(2, fastMove.toIndex)
    assertEquals(listOf("s2", "s3", "s1"), fastMove.items.map { it.id })
    // 120 - 46 - 46 = 28, then clamped to maxOverscrollPx (4f) because s1 is now at lastIndex
    assertEquals(4f, fastMove.remainingOffsetY, 0.01f)

    // Dragging above index 0 clamps to -maxOverscrollPx
    val topClamp = TodoListEngine.calculateDragReorder(
      items = subtasks,
      draggedId = "s1",
      idSelector = { it.id },
      currentOffsetY = -100f,
      itemHeightsPx = heights,
      defaultItemHeightPx = 40f,
      itemSpacingPx = 6f,
      maxOverscrollPx = 4f,
    )
    assertFalse(topClamp.moved)
    assertEquals(-4f, topClamp.remainingOffsetY, 0.01f)
  }

  @Test
  fun engine_removeCompletedTask_removesMatchingTask() {
    val c1 = TodoItem(id = "c1", title = "Completed 1")
    val c2 = TodoItem(id = "c2", title = "Completed 2")
    val completed = listOf(c1, c2)

    val afterRemove = TodoListEngine.removeCompletedTask(completed, "c1")
    assertEquals(1, afterRemove.size)
    assertEquals("c2", afterRemove[0].id)
  }

  @Test
  fun historyManager_tracksCompleteDeleteAndUncompleteTasksAcrossUndoRedo() {
    val t1 = TodoItem(id = "t1", title = "Task 1")
    val t2 = TodoItem(id = "t2", title = "Task 2")
    val history = TodoHistoryManager(
      initialTasks = listOf(t1, t2),
      initialCompletedToday = 0,
      initialCompletedTasks = emptyList(),
    )

    assertFalse(history.canUndo)
    assertFalse(history.canRedo)

    // 1. Complete Task 1
    history.completeTask("t1")
    assertTrue(history.canUndo)
    assertFalse(history.canRedo)
    assertEquals(listOf("t2"), history.currentTasks.map { it.id })
    assertEquals(1, history.currentCompletedToday)
    assertEquals(listOf("t1"), history.currentCompletedTasks.map { it.id })

    // 2. Delete active Task 2
    history.deleteTask("t2")
    assertTrue(history.canUndo)
    assertFalse(history.canRedo)
    assertTrue(history.currentTasks.isEmpty())
    assertEquals(1, history.currentCompletedToday)
    assertEquals(listOf("t1"), history.currentCompletedTasks.map { it.id })

    // 3. Undo delete Task 2 -> Task 2 returns, Task 1 stays completed
    val afterUndoDelete = history.undo()
    assertNotNull(afterUndoDelete)
    assertEquals(listOf("t2"), history.currentTasks.map { it.id })
    assertEquals(1, history.currentCompletedToday)
    assertEquals(listOf("t1"), history.currentCompletedTasks.map { it.id })
    assertTrue(history.canUndo)
    assertTrue(history.canRedo)

    // 4. Redo delete Task 2 -> Task 2 deleted again
    val afterRedoDelete = history.redo()
    assertNotNull(afterRedoDelete)
    assertTrue(history.currentTasks.isEmpty())
    assertEquals(1, history.currentCompletedToday)
    assertEquals(listOf("t1"), history.currentCompletedTasks.map { it.id })
    assertTrue(history.canUndo)
    assertFalse(history.canRedo)

    // 5. Uncomplete Task 1 from completed tasks -> moves back to active tasks & decrements completedToday
    history.uncompleteTask("t1")
    assertEquals(listOf("t1"), history.currentTasks.map { it.id })
    assertEquals(0, history.currentCompletedToday)
    assertTrue(history.currentCompletedTasks.isEmpty())
    assertTrue(history.canUndo)
    assertFalse(history.canRedo)

    // 6. Undo uncomplete Task 1 -> moves back to completedTasks & restores completedToday = 1
    history.undo()
    assertTrue(history.currentTasks.isEmpty())
    assertEquals(1, history.currentCompletedToday)
    assertEquals(listOf("t1"), history.currentCompletedTasks.map { it.id })
    assertTrue(history.canRedo)

    // 7. Redo uncomplete Task 1 -> back in active tasks
    history.redo()
    assertEquals(listOf("t1"), history.currentTasks.map { it.id })
    assertEquals(0, history.currentCompletedToday)
    assertTrue(history.currentCompletedTasks.isEmpty())
    assertFalse(history.canRedo)

    // 8. Complete Task 1 again, then delete it from completedTasks, then undo & redo
    history.completeTask("t1")
    assertEquals(listOf("t1"), history.currentCompletedTasks.map { it.id })
    history.deleteCompletedTask("t1")
    assertTrue(history.currentCompletedTasks.isEmpty())
    assertEquals(0, history.currentCompletedToday)

    history.undo()
    assertEquals(listOf("t1"), history.currentCompletedTasks.map { it.id })
    assertEquals(1, history.currentCompletedToday)
    assertTrue(history.canRedo)

    history.redo()
    assertTrue(history.currentCompletedTasks.isEmpty())
    assertEquals(0, history.currentCompletedToday)
    assertFalse(history.canRedo)
  }

  @Test
  fun engine_saveTaskAsTemplate_savesTaskWithResetSubtasksAndDeduplicatesByTitle() {
    val taskWithSubtasks = TodoItem(
      id = "task-1",
      title = "  Morning Routine  ",
      subtasks = listOf(
        TodoSubTask(id = "sub-1", title = "Make coffee", isCompleted = true),
        TodoSubTask(id = "sub-2", title = "Review schedule", isCompleted = false),
      ),
      isSubtasksCollapsed = true,
    )

    val saved1 = TodoListEngine.saveTaskAsTemplate(emptyList(), taskWithSubtasks)
    assertEquals(1, saved1.size)
    assertEquals("Morning Routine", saved1[0].title)
    assertFalse(saved1[0].isSubtasksCollapsed)
    assertEquals(2, saved1[0].subtasks.size)
    assertFalse(saved1[0].subtasks[0].isCompleted)
    assertFalse(saved1[0].subtasks[1].isCompleted)

    // Saving another task with the same trimmed title replaces the existing template at the top
    val updatedTask = taskWithSubtasks.copy(
      subtasks = listOf(TodoSubTask(title = "Make espresso", isCompleted = true)),
    )
    val saved2 = TodoListEngine.saveTaskAsTemplate(saved1, updatedTask)
    assertEquals(1, saved2.size)
    assertEquals("Morning Routine", saved2[0].title)
    assertEquals(1, saved2[0].subtasks.size)
    assertEquals("Make espresso", saved2[0].subtasks[0].title)
    assertFalse(saved2[0].subtasks[0].isCompleted)
  }

  @Test
  fun engine_getSavedTaskSuggestions_prioritizesPrefixMatchesAndMatchesSubtasksAndNotes() {
    val saved1 = TodoItem(
      id = "saved-1",
      title = "Morning Routine",
      subtasks = listOf(
        TodoSubTask(id = "s1", title = "Brew coffee"),
        TodoSubTask(id = "s2", title = "Review daily goals"),
      ),
    )
    val saved2 = TodoItem(
      id = "saved-2",
      title = "Late Morning Stretch",
      notes = "10 minutes yoga mat",
    )
    val saved3 = TodoItem(
      id = "saved-3",
      title = "Weekly Grocery Run",
      subtasks = listOf(
        TodoSubTask(id = "s3", title = "Buy morning oats"),
      ),
    )
    val savedTasks = listOf(saved2, saved3, saved1)

    // Empty or blank query returns no suggestions
    assertTrue(TodoListEngine.getSavedTaskSuggestions(savedTasks, "").isEmpty())
    assertTrue(TodoListEngine.getSavedTaskSuggestions(savedTasks, "   ").isEmpty())

    // Query "morn" matches all three, prioritizing prefix ("Morning Routine") over title substring ("Late Morning Stretch") and subtask match ("Weekly Grocery Run")
    val mornSuggestions = TodoListEngine.getSavedTaskSuggestions(savedTasks, "morn")
    assertEquals(
      listOf("Morning Routine", "Late Morning Stretch", "Weekly Grocery Run"),
      mornSuggestions.map { it.title },
    )

    // Query matching subtask ("coffee") surfaces parent saved task
    val subtaskSuggestions = TodoListEngine.getSavedTaskSuggestions(savedTasks, "coffee")
    assertEquals(listOf("Morning Routine"), subtaskSuggestions.map { it.title })

    // Query matching notes ("yoga") surfaces saved task
    val noteSuggestions = TodoListEngine.getSavedTaskSuggestions(savedTasks, "yoga")
    assertEquals(listOf("Late Morning Stretch"), noteSuggestions.map { it.title })

    // Instantiating a saved task creates a fresh task with reset subtask completion
    val instantiated = TodoListEngine.instantiateSavedTask(saved1)
    assertEquals("Morning Routine", instantiated.title)
    assertEquals(2, instantiated.subtasks.size)
    assertFalse(instantiated.subtasks.any { it.isCompleted })
  }

  @Test
  fun engine_schedulesReschedulesAndDetectsDueNotifications() {
    val baseTime = 1_760_000_000_000L
    val initial = listOf(
      TodoItem(
        id = "t1",
        title = "Check lab oscillator",
        subtasks = listOf(
          TodoSubTask(title = "Verify 1kHz sine wave", isCompleted = false),
          TodoSubTask(title = "Measure peak-to-peak voltage", isCompleted = true),
        ),
      ),
    )

    // Schedule for +30m to +90m with note contents
    val start1 = baseTime + 30 * 60_000L
    val end1 = baseTime + 90 * 60_000L
    val scheduled = TodoListEngine.scheduleTask(
      tasks = initial,
      taskId = "t1",
      scheduledAtMillis = start1,
      scheduledEndMillis = end1,
      notes = "Bring BNC probe adapters",
    )

    assertTrue(scheduled[0].isScheduled)
    assertEquals(start1, scheduled[0].scheduledAtMillis)
    assertEquals(end1, scheduled[0].scheduledEndMillis)
    assertEquals("Bring BNC probe adapters", scheduled[0].notes)
    assertFalse(scheduled[0].isDue(baseTime + 10 * 60_000L))
    assertTrue(TodoListEngine.getDueUnnotifiedTasks(scheduled, baseTime + 10 * 60_000L).isEmpty())

    // JSON round-trip preserves schedule range and notes
    val restored = TodoItem.fromJson(scheduled[0].toJson())
    assertEquals(start1, restored.scheduledAtMillis)
    assertEquals(end1, restored.scheduledEndMillis)
    assertEquals("Bring BNC probe adapters", restored.notes)

    // When scheduled time is reached, task is due and triggers notification with title & contents
    val dueNow = TodoListEngine.getDueUnnotifiedTasks(scheduled, start1)
    assertEquals(1, dueNow.size)
    assertEquals("Check lab oscillator", dueNow[0].title)
    val content = dueNow[0].buildNotificationContent()
    assertTrue(content.contains("Bring BNC probe adapters"))
    assertTrue(content.contains("• Verify 1kHz sine wave"))
    assertTrue(content.contains("✓ Measure peak-to-peak voltage"))

    // Marking task notified prevents duplicate firing for the same schedule
    val markedNotified = TodoListEngine.markTaskNotified(scheduled, "t1", start1)
    assertTrue(TodoListEngine.getDueUnnotifiedTasks(markedNotified, start1 + 5_000L).isEmpty())

    // Rescheduling to a new variable date/time range resets notifiedAtScheduleMillis so it will fire again
    val start2 = baseTime + 3 * 3_600_000L
    val end2 = baseTime + 5 * 3_600_000L
    val rescheduled = TodoListEngine.scheduleTask(
      tasks = markedNotified,
      taskId = "t1",
      scheduledAtMillis = start2,
      scheduledEndMillis = end2,
    )
    assertEquals(start2, rescheduled[0].scheduledAtMillis)
    assertEquals(end2, rescheduled[0].scheduledEndMillis)
    assertTrue(TodoListEngine.getDueUnnotifiedTasks(rescheduled, start1 + 60_000L).isEmpty())
    assertEquals(1, TodoListEngine.getDueUnnotifiedTasks(rescheduled, start2).size)

    // Unscheduling clears schedule fields
    val unscheduled = TodoListEngine.unscheduleTask(rescheduled, "t1")
    assertFalse(unscheduled[0].isScheduled)
  }

  @Test
  fun engine_deletingOrCompletingScheduledTask_cancelsAlarmAndSuppressesNotification() {
    val baseTime = 1_760_000_000_000L
    val scheduledTime = baseTime + 30 * 60_000L
    val task1 = TodoItem(
      id = "scheduled-to-delete",
      title = "Delete me before alarm",
      scheduledAtMillis = scheduledTime,
    )
    val task2 = TodoItem(
      id = "scheduled-to-keep",
      title = "Keep me scheduled",
      scheduledAtMillis = scheduledTime,
    )
    val repo = InMemoryTodoListRepository(initialTasks = listOf(task1, task2))

    // Delete task1 before scheduledTime is reached
    val initialSnapshot = TodoHistorySnapshot(tasks = repo.loadTasks(), completedToday = 0)
    val afterDeleteSnapshot = TodoListEngine.deleteTask(initialSnapshot, "scheduled-to-delete")
    val cancelledIds = TodoListEngine.getTaskIdsToCancelAlarms(initialSnapshot.tasks, afterDeleteSnapshot.tasks)
    assertEquals(setOf("scheduled-to-delete"), cancelledIds)

    repo.saveTasks(afterDeleteSnapshot.tasks)

    // When scheduledTime is reached, deleted task must NOT trigger in-app due notification or alarm receiver notification
    val dueTasks = TodoListEngine.getDueUnnotifiedTasks(repo.loadTasks(), scheduledTime)
    assertEquals(listOf("scheduled-to-keep"), dueTasks.map { it.id })

    val deletedAlarmResult = TodoListEngine.consumeScheduledAlarm(
      repository = repo,
      taskId = "scheduled-to-delete",
      scheduledAtMillis = scheduledTime,
    )
    assertNull(deletedAlarmResult)

    // Active scheduled task DOES trigger once and is marked notified
    val activeAlarmResult = TodoListEngine.consumeScheduledAlarm(
      repository = repo,
      taskId = "scheduled-to-keep",
      scheduledAtMillis = scheduledTime,
    )
    assertNotNull(activeAlarmResult)
    assertEquals("Keep me scheduled", activeAlarmResult?.title)

    // Duplicate alarm for the same schedule does not re-trigger
    assertNull(
      TodoListEngine.consumeScheduledAlarm(
        repository = repo,
        taskId = "scheduled-to-keep",
        scheduledAtMillis = scheduledTime,
      ),
    )
  }

  @Test
  fun engine_filterTasks_matchesTitleNotesSubtasksAndScheduleLabel() {
    val tasks = listOf(
      TodoItem(
        id = "t1",
        title = "Buy soldering flux",
        notes = "Rosin core for PCB work",
        subtasks = listOf(TodoSubTask(title = "Check 63/37 alloy")),
      ),
      TodoItem(
        id = "t2",
        title = "Water tomatoes",
        notes = "Garden bed B",
        scheduledAtMillis = System.currentTimeMillis(),
      ),
    )

    assertEquals(2, TodoListEngine.filterTasks(tasks, "   ").size)
    assertEquals(listOf("t1"), TodoListEngine.filterTasks(tasks, "flux").map { it.id })
    assertEquals(listOf("t1"), TodoListEngine.filterTasks(tasks, "pcb").map { it.id })
    assertEquals(listOf("t1"), TodoListEngine.filterTasks(tasks, "63/37").map { it.id })
    assertEquals(listOf("t2"), TodoListEngine.filterTasks(tasks, "today").map { it.id })
    assertTrue(TodoListEngine.filterTasks(tasks, "nonexistent").isEmpty())
  }

  @Test
  fun engine_bulkActions_completeUncompleteScheduleAndDeleteMultipleTasks() {
    val t1 = TodoItem(id = "t1", title = "Task 1", subtasks = listOf(TodoSubTask(title = "Sub 1")))
    val t2 = TodoItem(id = "t2", title = "Task 2")
    val t3 = TodoItem(id = "t3", title = "Task 3")
    val initial = TodoHistorySnapshot(tasks = listOf(t1, t2, t3), completedToday = 0)

    // Bulk schedule t1 & t2
    val scheduledList = TodoListEngine.scheduleTasks(initial.tasks, setOf("t1", "t2"), 1_800_000_000_000L)
    assertTrue(scheduledList.first { it.id == "t1" }.isScheduled)
    assertTrue(scheduledList.first { it.id == "t2" }.isScheduled)
    assertFalse(scheduledList.first { it.id == "t3" }.isScheduled)

    // Bulk unschedule t1 & t2
    val unscheduledList = TodoListEngine.unscheduleTasks(scheduledList, setOf("t1", "t2"))
    assertFalse(unscheduledList.first { it.id == "t1" }.isScheduled)
    assertFalse(unscheduledList.first { it.id == "t2" }.isScheduled)

    // Bulk complete t1 & t2
    val afterBulkComplete = TodoListEngine.completeTasks(initial, setOf("t1", "t2"))
    assertEquals(listOf("t3"), afterBulkComplete.tasks.map { it.id })
    assertEquals(2, afterBulkComplete.completedToday)
    assertEquals(listOf("t1", "t2"), afterBulkComplete.completedTasks.map { it.id })
    assertTrue(afterBulkComplete.completedTasks.first().subtasks.first().isCompleted)

    // Bulk uncomplete t1
    val afterBulkUncomplete = TodoListEngine.uncompleteTasks(afterBulkComplete, setOf("t1"))
    assertEquals(listOf("t1", "t3"), afterBulkUncomplete.tasks.map { it.id })
    assertEquals(1, afterBulkUncomplete.completedToday)
    assertEquals(listOf("t2"), afterBulkUncomplete.completedTasks.map { it.id })

    // Bulk delete active t1 & t3
    val afterBulkDeleteActive = TodoListEngine.deleteTasks(afterBulkUncomplete, setOf("t1", "t3"))
    assertTrue(afterBulkDeleteActive.tasks.isEmpty())

    // Bulk delete completed t2
    val afterBulkDeleteCompleted = TodoListEngine.deleteCompletedTasks(afterBulkDeleteActive, setOf("t2"))
    assertTrue(afterBulkDeleteCompleted.completedTasks.isEmpty())
    assertEquals(0, afterBulkDeleteCompleted.completedToday)
  }

  @Test
  fun engine_getMainViewTasks_hidesScheduledTasksUnlessDue() {
    val now = 1_700_000_000_000L
    val unscheduled = TodoItem(id = "unsched", title = "Unscheduled task")
    val overdue = TodoItem(id = "overdue", title = "Overdue task", scheduledAtMillis = now - 3_600_000L)
    val dueNow = TodoItem(
      id = "due_now",
      title = "Due right now",
      scheduledAtMillis = now,
    )
    val dueIn1Ms = TodoItem(
      id = "due_in_1ms",
      title = "In 1 ms",
      scheduledAtMillis = now + 1L,
    )
    val within24h = TodoItem(
      id = "within_24h",
      title = "In 12 hours",
      scheduledAtMillis = now + 12L * 3_600_000L,
    )
    val nextWeek = TodoItem(
      id = "next_week",
      title = "Next week",
      scheduledAtMillis = now + 7L * 24L * 3_600_000L,
    )

    val allTasks = listOf(unscheduled, overdue, dueNow, dueIn1Ms, within24h, nextWeek)

    // Main tasks view only includes unscheduled tasks and scheduled tasks that are due
    val mainTasks = TodoListEngine.getMainViewTasks(allTasks, nowMillis = now)
    assertEquals(
      listOf("unsched", "overdue", "due_now"),
      mainTasks.map { it.id },
    )

    assertTrue(unscheduled.isVisibleInMainTasksView(now))
    assertTrue(overdue.isVisibleInMainTasksView(now))
    assertTrue(dueNow.isVisibleInMainTasksView(now))
    assertFalse(dueIn1Ms.isVisibleInMainTasksView(now))
    assertFalse(within24h.isVisibleInMainTasksView(now))
    assertFalse(nextWeek.isVisibleInMainTasksView(now))

    // Once time advances so dueIn1Ms becomes due, it appears in the main tasks view
    val mainTasksLater = TodoListEngine.getMainViewTasks(allTasks, nowMillis = now + 1_000L)
    assertEquals(
      listOf("unsched", "overdue", "due_now", "due_in_1ms"),
      mainTasksLater.map { it.id },
    )
  }

  @Test
  fun recurringTask_deletingReschedulesForNextRecurrenceWithoutCompleting() {
    val now = 1_700_000_000_000L
    val dailyRule = TodoRecurrenceRule.DAILY
    val recurringTask = TodoItem(
      id = "rec-del-1",
      title = "Take vitamins",
      subtasks = listOf(TodoSubTask(id = "sub-1", title = "Vitamin D", isCompleted = true)),
      scheduledAtMillis = now - 60_000L,
      scheduledEndMillis = now + 29 * 60_000L,
      notifiedAtScheduleMillis = now - 60_000L,
      recurrenceRule = dailyRule,
    )
    val finiteRecurringTask = TodoItem(
      id = "rec-del-2",
      title = "Final occurrence",
      scheduledAtMillis = now - 60_000L,
      recurrenceRule = TodoRecurrenceRule(
        interval = 1,
        unit = TodoRecurrenceUnit.DAY,
        endMode = RecurrenceEndMode.AFTER_OCCURRENCES,
        maxOccurrences = 1,
        completedOccurrences = 0,
      ),
    )
    val nonRecurringTask = TodoItem(id = "normal-del", title = "One-off chore")

    val initialSnapshot = TodoHistorySnapshot(
      tasks = listOf(recurringTask, finiteRecurringTask, nonRecurringTask),
      completedToday = 2,
    )

    // Deleting a recurring task reschedules it to its next occurrence without completing it
    val afterSingleDelete = TodoListEngine.deleteTask(initialSnapshot, "rec-del-1", nowMillis = now)
    assertEquals(3, afterSingleDelete.tasks.size)
    val rescheduled = afterSingleDelete.tasks.first { it.id == "rec-del-1" }
    val expectedNext = dailyRule.nextOccurrenceForTaskCompletion(recurringTask, now)
    assertEquals(expectedNext, rescheduled.scheduledAtMillis)
    assertEquals(expectedNext + 30 * 60_000L, rescheduled.scheduledEndMillis)
    assertNull(rescheduled.notifiedAtScheduleMillis)
    assertEquals(1, rescheduled.recurrenceRule?.completedOccurrences)
    assertFalse(rescheduled.subtasks.first().isCompleted)
    assertEquals(2, afterSingleDelete.completedToday)
    assertTrue(afterSingleDelete.completedTasks.isEmpty())
    // Because the next occurrence is in the future, it is hidden from main tasks view until due
    assertFalse(rescheduled.isVisibleInMainTasksView(now))

    // Bulk deleting reschedules continuing recurring tasks and removes finished/non-recurring ones
    val afterBulkDelete = TodoListEngine.deleteTasks(
      afterSingleDelete,
      setOf("rec-del-1", "rec-del-2", "normal-del"),
      nowMillis = now,
    )
    assertEquals(listOf("rec-del-1"), afterBulkDelete.tasks.map { it.id })
    assertEquals(2, afterBulkDelete.tasks.first().recurrenceRule?.completedOccurrences)
    assertEquals(2, afterBulkDelete.completedToday)
    assertTrue(afterBulkDelete.completedTasks.isEmpty())
  }

  @Test
  fun recurringTask_serializesAndReschedulesToPresetUponCompletion() {
    val now = 1_700_000_000_000L
    val threeDaysRule = TodoRecurrenceRule.fromPreset("3 days", Calendar.DAY_OF_YEAR, 3)
    val recurringTask = TodoItem(
      id = "rec-1",
      title = "Water studio plants",
      subtasks = listOf(TodoSubTask(id = "sub-1", title = "Check soil", isCompleted = true)),
      scheduledAtMillis = now - 60_000L,
      notifiedAtScheduleMillis = now - 60_000L,
      recurrenceRule = threeDaysRule,
    )

    // Verify JSON round-trip preserves recurrenceRule
    val restored = TodoItem.fromJson(recurringTask.toJson())
    assertEquals(threeDaysRule, restored.recurrenceRule)
    assertTrue(restored.isRecurring)

    val initialSnapshot = TodoHistorySnapshot(tasks = listOf(recurringTask), completedToday = 0)
    val afterComplete = TodoListEngine.completeTask(initialSnapshot, "rec-1", nowMillis = now)

    // Recurring task stays in active tasks, rescheduled for 3 days from completion time
    assertEquals(1, afterComplete.tasks.size)
    val rescheduled = afterComplete.tasks.first()
    assertEquals("rec-1", rescheduled.id)
    assertEquals(threeDaysRule.nextScheduledAtMillis(now), rescheduled.scheduledAtMillis)
    assertEquals(null, rescheduled.notifiedAtScheduleMillis)
    assertFalse(rescheduled.subtasks.first().isCompleted)

    // Completed occurrence is logged in completedTasks and increments completedToday
    assertEquals(1, afterComplete.completedToday)
    assertEquals(1, afterComplete.completedTasks.size)
    assertTrue(afterComplete.completedTasks.first().subtasks.first().isCompleted)

    // Because 3 days > 24 hours, it is hidden from main tasks view and only in scheduled view
    assertTrue(TodoListEngine.getMainViewTasks(afterComplete.tasks, nowMillis = now).isEmpty())
    assertTrue(rescheduled.isScheduled)
  }

  @Test
  fun promoteSubTaskToMainTask_movesSubtaskIntoMainList_andSupportsUndoRedo() {
    val sub1 = TodoSubTask(id = "sub-1", title = "Replace soldering tip")
    val sub2 = TodoSubTask(id = "sub-2", title = "Clean flux residue")
    val parent = TodoItem(
      id = "task-1",
      title = "Workbench cleanup",
      subtasks = listOf(sub1, sub2),
    )
    val secondTask = TodoItem(id = "task-2", title = "Order heatshrink")
    val history = TodoHistoryManager(initialTasks = listOf(parent, secondTask))

    // Promote sub1 to main task list
    val afterPromote = history.promoteSubTaskToMainTask("task-1", "sub-1")
    assertEquals(listOf("task-1", "sub-1", "task-2"), afterPromote.tasks.map { it.id })
    assertEquals("Replace soldering tip", afterPromote.tasks[1].title)
    assertEquals(listOf("sub-2"), afterPromote.tasks[0].subtasks.map { it.id })
    assertTrue(history.canUndo)

    // Undo restores sub1 back into parent's subtasks and removes it from main task list
    val afterUndo = history.undo()
    assertNotNull(afterUndo)
    assertEquals(listOf("task-1", "task-2"), afterUndo!!.tasks.map { it.id })
    assertEquals(listOf("sub-1", "sub-2"), afterUndo.tasks[0].subtasks.map { it.id })
    assertTrue(history.canRedo)

    // Redo re-promotes sub1 back into the main task list
    val afterRedo = history.redo()
    assertNotNull(afterRedo)
    assertEquals(listOf("task-1", "sub-1", "task-2"), afterRedo!!.tasks.map { it.id })
    assertEquals(listOf("sub-2"), afterRedo.tasks[0].subtasks.map { it.id })
  }

  @Test
  fun todoListWidgets_resolvesStateCompletesTasksWithUndoToastAndOpensTodoQuickActions() {
    assertEquals(16f, TodoListWidgets.WIDGET_CORNER_RADIUS_DP, 0.001f)
    assertEquals(16f, MusicPlayerWidgets.MINI_BAR_CORNER_RADIUS_DP, 0.001f)
    assertEquals(72f, MusicPlayerWidgets.MINI_BAR_HEIGHT_DP, 0.001f)
    assertEquals(16f, MusicPlayerWidgets.MEDIUM_WIDGET_CORNER_RADIUS_DP, 0.001f)
    assertEquals(112f, MusicPlayerWidgets.MEDIUM_WIDGET_HEIGHT_DP, 0.001f)
    assertEquals(16f, MusicPlayerWidgets.SPLIT_DECK_WIDGET_CORNER_RADIUS_DP, 0.001f)
    assertEquals(210f, MusicPlayerWidgets.SPLIT_DECK_WIDGET_HEIGHT_DP, 0.001f)
    assertEquals(16f, MusicPlayerWidgets.ALBUM_WIDGET_CORNER_RADIUS_DP, 0.001f)
    assertEquals(
      MusicWidgetViewStyle.MINI_BAR,
      MusicPlayerWidgets.resolveWidgetViewStyleForSize(280f, 72f),
    )
    assertEquals(
      MusicWidgetViewStyle.MEDIUM,
      MusicPlayerWidgets.resolveWidgetViewStyleForSize(280f, 112f),
    )
    assertEquals(
      MusicWidgetViewStyle.SPLIT_DECK,
      MusicPlayerWidgets.resolveWidgetViewStyleForSize(280f, 220f),
    )
    assertEquals(
      MusicWidgetViewStyle.SPLIT_DECK,
      MusicPlayerWidgets.resolveWidgetViewStyleForSize(400f, 290f),
    )
    assertEquals(
      MusicWidgetViewStyle.ALBUM_ART,
      MusicPlayerWidgets.resolveWidgetViewStyleForSize(280f, 290f),
    )
    assertTrue(MusicPlayerWidgets.resolveSplitDeckAlbumArtSizeDp(320f, 210f) in 120f..160f)

    // Verify external system media left custom action replaces the star button in widget state
    val externalWithLeftAction = SystemMediaPlayingInfo(
      sourcePackage = "com.spotify.music",
      sourceAppName = "Spotify",
      title = "Starlight Drive",
      artist = "Nova Pulse",
      album = "Horizons",
      isExternalApp = true,
      isPlaying = true,
      durationMs = 210_000L,
      positionMs = 45_000L,
      positionUpdateElapsedRealtimeMs = 0L,
      playbackSpeed = 1f,
      artworkBitmap = null,
      palette = MusicPlayerEngine.resolveTrackPalette(null),
      customActions = listOf(
        SystemMediaCustomAction(
          action = "com.spotify.mobile.android.ui.widget.ACTION_TOGGLE_SHUFFLE_ON",
          label = "Shuffle On",
          iconResId = 0,
        ),
      ),
    )
    val externalStateWithLeft = MusicPlayerWidgets.resolveWidgetState(
      context = null,
      session = null,
      externalMedia = externalWithLeftAction,
      decodeArtwork = false,
    )
    assertTrue(externalStateWithLeft.isExternalMedia)
    assertTrue(externalStateWithLeft.isLeftControlVisible)
    assertTrue(externalStateWithLeft.isShuffleHighlighted)
    assertEquals("Shuffle On", externalStateWithLeft.shuffleContentDescription)

    val externalWithoutLeftAction = externalWithLeftAction.copy(customActions = emptyList())
    val externalStateWithoutLeft = MusicPlayerWidgets.resolveWidgetState(
      context = null,
      session = null,
      externalMedia = externalWithoutLeftAction,
      decodeArtwork = false,
    )
    assertTrue(externalStateWithoutLeft.isExternalMedia)
    assertFalse(externalStateWithoutLeft.isLeftControlVisible)
    TodoListWidgets.clearUndoRecord()
    val now = 1_760_000_000_000L
    val todayKey = getTodayDateKey(now)
    val task1 = TodoItem(
      id = "w-task-1",
      title = "Order bench power supply leads",
      notes = "Banana plug to alligator clip",
      subtasks = listOf(
        TodoSubTask(id = "sub-1", title = "Red 1m", isCompleted = true),
        TodoSubTask(id = "sub-2", title = "Black 1m", isCompleted = false),
      ),
    )
    val taskDue = TodoItem(
      id = "w-task-due",
      title = "Check thermal camera calibration",
      scheduledAtMillis = now - 60_000L,
    )
    val task2 = TodoItem(
      id = "w-task-2",
      title = "Calibrate oscilloscope probe",
      scheduledAtMillis = now + 2 * 3_600_000L,
    )
    val taskFuture = TodoItem(
      id = "w-task-future",
      title = "Annual lab audit",
      scheduledAtMillis = now + 5 * 24L * 3_600_000L,
    )
    val repo = InMemoryTodoListRepository(
      initialTasks = listOf(task1, taskDue, task2, taskFuture),
      completedDate = todayKey,
      completedCount = 1,
    )

    // 1. Default (Tasks) widget state matches main To-Do Tasks view filtering (unscheduled + due scheduled), formats subtitles & subtask badges, and disables top-right Undo/Redo buttons
    val initialState = TodoListWidgets.resolveWidgetState(
      context = null,
      repository = repo,
      nowMillis = now,
    )
    assertEquals(TodoWidgetFilterMode.TASKS, initialState.config.filterMode)
    assertEquals("To Do", initialState.headerTitle)
    assertEquals(listOf("w-task-1", "w-task-due"), initialState.visibleTasks.map { it.id })
    assertEquals(2, initialState.totalVisibleCount)
    assertEquals(1, initialState.completedTodayCount)
    assertEquals("2 tasks • 1 completed today", initialState.headerSubtitle)
    assertFalse(initialState.canUndo)
    assertFalse(initialState.canRedo)
    assertTrue(initialState.undoStack.isEmpty())
    assertTrue(initialState.redoStack.isEmpty())
    assertEquals("1/2", TodoListWidgets.formatSubtaskBadgeText(task1))
    assertNull(TodoListWidgets.formatSubtaskBadgeText(task2))
    assertTrue(TodoListWidgets.buildTaskItemSubtitle(task1, now).contains("Banana plug to alligator clip"))

    // 1b. Per-widget filter configuration: Tasks, Scheduled, Unscheduled (and legacy "all" migration)
    assertEquals(
      listOf(TodoWidgetFilterMode.TASKS, TodoWidgetFilterMode.SCHEDULED, TodoWidgetFilterMode.UNSCHEDULED),
      TodoWidgetFilterMode.entries,
    )
    assertEquals(TodoWidgetFilterMode.TASKS, TodoWidgetFilterMode.fromStorageValue("all"))

    val scheduledState = TodoListWidgets.resolveWidgetState(
      context = null,
      config = TodoWidgetConfig(TodoWidgetFilterMode.SCHEDULED),
      repository = repo,
      nowMillis = now,
    )
    assertEquals("Scheduled", scheduledState.headerTitle)
    assertEquals(listOf("w-task-due", "w-task-2", "w-task-future"), scheduledState.visibleTasks.map { it.id })
    assertEquals("3 tasks • 1 completed today", scheduledState.headerSubtitle)

    val unscheduledState = TodoListWidgets.resolveWidgetState(
      context = null,
      config = TodoWidgetConfig(TodoWidgetFilterMode.UNSCHEDULED),
      repository = repo,
      nowMillis = now,
    )
    assertEquals("Unscheduled", unscheduledState.headerTitle)
    assertEquals(listOf("w-task-1"), unscheduledState.visibleTasks.map { it.id })
    assertEquals("1 task • 1 completed today", unscheduledState.headerSubtitle)

    // Config persistence & JSON round-trip
    val testWidgetId = 4242
    val savedCfg = TodoWidgetConfig(TodoWidgetFilterMode.SCHEDULED)
    assertEquals(savedCfg, TodoWidgetConfig.fromJson(savedCfg.toJson()))
    TodoListWidgets.saveWidgetConfig(context = null, appWidgetId = testWidgetId, config = savedCfg)
    assertEquals(savedCfg, TodoListWidgets.loadWidgetConfig(context = null, appWidgetId = testWidgetId))
    val byIdState = TodoListWidgets.resolveWidgetState(
      context = null,
      appWidgetId = testWidgetId,
      repository = repo,
      nowMillis = now,
    )
    assertEquals(listOf("w-task-due", "w-task-2", "w-task-future"), byIdState.visibleTasks.map { it.id })
    TodoListWidgets.deleteWidgetConfig(context = null, appWidgetId = testWidgetId)
    assertEquals(TodoWidgetFilterMode.TASKS, TodoListWidgets.loadWidgetConfig(context = null, appWidgetId = testWidgetId).filterMode)

    // 2. Completing a task via check circle moves it to completed, increments today count, and enables top-right Undo button
    val afterComplete = TodoListWidgets.completeTaskFromWidget(
      context = null,
      taskId = "w-task-1",
      repository = repo,
      nowMillis = now,
    )
    assertNotNull(afterComplete)
    val stateAfterComplete = TodoListWidgets.resolveWidgetState(
      context = null,
      repository = repo,
      nowMillis = now + 1_000L,
    )
    assertEquals(listOf("w-task-due"), stateAfterComplete.visibleTasks.map { it.id })
    assertEquals(2, stateAfterComplete.completedTodayCount)
    assertEquals("1 task • 2 completed today", stateAfterComplete.headerSubtitle)
    assertTrue(stateAfterComplete.canUndo)
    assertFalse(stateAfterComplete.canRedo)
    assertEquals(1, stateAfterComplete.undoStack.size)

    // Verify TodoHistorySnapshot JSON round-trip
    val snapshotJson = TodoListWidgets.snapshotToJson(stateAfterComplete.undoStack.first())
    val restoredSnapshot = TodoListWidgets.snapshotFromJson(snapshotJson)
    assertNotNull(restoredSnapshot)
    assertEquals(4, restoredSnapshot!!.tasks.size)

    // 3. Undoing task completion from the widget's top-right Undo button restores the task, reverts the daily counter, and enables Redo
    val afterUndo = TodoListWidgets.undoFromWidget(
      context = null,
      repository = repo,
      nowMillis = now + 2_000L,
    )
    assertNotNull(afterUndo)
    val stateAfterUndo = TodoListWidgets.resolveWidgetState(
      context = null,
      repository = repo,
      nowMillis = now + 2_500L,
    )
    assertEquals(listOf("w-task-1", "w-task-due"), stateAfterUndo.visibleTasks.map { it.id })
    assertEquals(1, stateAfterUndo.completedTodayCount)
    assertFalse(stateAfterUndo.canUndo)
    assertTrue(stateAfterUndo.canRedo)
    assertEquals(1, stateAfterUndo.redoStack.size)

    // 4. Redoing from the widget's top-right Redo button re-applies the completion and re-enables Undo
    val afterRedo = TodoListWidgets.redoFromWidget(
      context = null,
      repository = repo,
      nowMillis = now + 3_000L,
    )
    assertNotNull(afterRedo)
    val stateAfterRedo = TodoListWidgets.resolveWidgetState(
      context = null,
      repository = repo,
      nowMillis = now + 3_500L,
    )
    assertEquals(listOf("w-task-due"), stateAfterRedo.visibleTasks.map { it.id })
    assertEquals(2, stateAfterRedo.completedTodayCount)
    assertTrue(stateAfterRedo.canUndo)
    assertFalse(stateAfterRedo.canRedo)

    // 5. Plus (+) and Schedule FAB actions request opening To-Do tool with Add a task focused or Schedule view opened
    TodoListEngine.consumePendingQuickActionRequest()
    assertNull(TodoListEngine.pendingQuickActionRequest)

    TodoListEngine.requestQuickAction(openSchedule = false)
    val addTaskRequest = TodoListEngine.consumePendingQuickActionRequest()
    assertNotNull(addTaskRequest)
    assertFalse(addTaskRequest!!.openSchedule)
    assertNull(TodoListEngine.pendingQuickActionRequest)

    TodoListEngine.requestQuickAction(openSchedule = true)
    val scheduleRequest = TodoListEngine.consumePendingQuickActionRequest()
    assertNotNull(scheduleRequest)
    assertTrue(scheduleRequest!!.openSchedule)
    assertNull(TodoListEngine.pendingQuickActionRequest)
  }

  @Test
  fun todoList_savesAndLoadsTextFormat_withYamlNestedSubtaskLists() {
    assertEquals("to-do.text", TODO_LIST_TEXT_FILE_NAME)
    assertEquals("ToDo", TODO_ROOT_FOLDER_NAME)
    assertEquals("/ToDo", DEFAULT_TODO_SCOPED_FOLDER.displayPath)
    assertTrue(TodoListEngine.isTodoFolderAccessGranted(setOf("/ToDo")))
    assertFalse(TodoListEngine.isTodoFolderAccessGranted(emptySet()))

    val activeTask1 = TodoItem(
      id = "t1",
      title = "Prepare electronics kit",
      subtasks = listOf(
        TodoSubTask(id = "s1", title = "Pack multimeter", isCompleted = true),
        TodoSubTask(
          id = "s2",
          title = "Charge soldering iron",
          isCompleted = false,
          subtasks = listOf(
            TodoSubTask(id = "s2-1", title = "Find USB-C PD cable", isCompleted = false),
            TodoSubTask(id = "s2-2", title = "Inspect chisel tip", isCompleted = true),
          ),
        ),
      ),
    )
    val activeTask2 = TodoItem(
      id = "t2",
      title = "Order replacement fuses",
    )
    val completedTask = TodoItem(
      id = "c1",
      title = "Clean workbench",
      subtasks = listOf(
        TodoSubTask(id = "cs1", title = "Wipe ESD mat", isCompleted = true),
      ),
    )

    // 1. Single task .text serialization uses tab indentation ('\t') for nested lists with '-' and '+'
    val expectedTask1Text = listOf(
      "- Prepare electronics kit",
      "\t+ Pack multimeter",
      "\t- Charge soldering iron",
      "\t\t- Find USB-C PD cable",
      "\t\t+ Inspect chisel tip",
    ).joinToString("\n")
    assertEquals(expectedTask1Text, activeTask1.toText())

    // 2. Full To Do list .text document includes '# To Do', active '-' tasks, completed '+' tasks, and tab-nested lists
    val expectedFullText = listOf(
      "# To Do",
      "",
      "- Prepare electronics kit",
      "\t+ Pack multimeter",
      "\t- Charge soldering iron",
      "\t\t- Find USB-C PD cable",
      "\t\t+ Inspect chisel tip",
      "- Order replacement fuses",
      "+ Clean workbench",
      "\t+ Wipe ESD mat",
    ).joinToString("\n")
    assertEquals(
      expectedFullText,
      TodoListEngine.formatTodoListToText(
        tasks = listOf(activeTask1, activeTask2),
        completedTasks = listOf(completedTask),
      ),
    )

    // 3. Repository saves and loads single to-do.text file in /ToDo directory on disk, preserving multi-level tab list nesting
    val tempRootDir = java.nio.file.Files.createTempDirectory("todo_text_test").toFile()
    val todoDir = TodoListEngine.getDefaultTodoDirectory(userRoot = tempRootDir)
    val todoTextFile = TodoListEngine.getDefaultTodoTextFile(userRoot = tempRootDir)
    try {
      assertEquals(java.io.File(tempRootDir, "ToDo"), todoDir)
      assertEquals(java.io.File(todoDir, "to-do.text"), todoTextFile)

      val repo = InMemoryTodoListRepository(
        initialTasks = listOf(activeTask1, activeTask2),
        initialCompletedTasks = listOf(completedTask),
        completedCount = 1,
        todoDirectory = todoDir,
      )
      assertTrue(todoTextFile.exists())
      assertEquals(expectedFullText, todoTextFile.readText())
      assertEquals(expectedFullText, repo.toText())
      assertEquals(todoDir, repo.getTodoDirectory())
      assertEquals(todoTextFile, repo.getTodoTextFile())

      // Toggle deeply nested subtask 's2-1' ("Find USB-C PD cable") -> '-' becomes '+' at indent level 2 (2 tabs)
      val afterNestedToggle = TodoListEngine.toggleSubTask(repo.loadTasks(), taskId = "t1", subtaskId = "s2-1")
      repo.saveTasks(afterNestedToggle)

      val expectedAfterToggle = listOf(
        "# To Do",
        "",
        "- Prepare electronics kit",
        "\t+ Pack multimeter",
        "\t- Charge soldering iron",
        "\t\t+ Find USB-C PD cable",
        "\t\t+ Inspect chisel tip",
        "- Order replacement fuses",
        "+ Clean workbench",
        "\t+ Wipe ESD mat",
      ).joinToString("\n")
      assertEquals(expectedAfterToggle, todoTextFile.readText())

      // Load into a fresh repository from the /ToDo/to-do.text file on disk
      val freshRepo = InMemoryTodoListRepository(todoDirectory = todoDir)
      val loadedActive = freshRepo.loadTasks()
      val loadedCompleted = freshRepo.loadCompletedTasks()

      assertEquals(2, loadedActive.size)
      assertEquals("Prepare electronics kit", loadedActive[0].title)
      assertEquals(2, loadedActive[0].subtasks.size)
      assertTrue(loadedActive[0].subtasks[0].isCompleted)
      assertEquals("Pack multimeter", loadedActive[0].subtasks[0].title)
      assertFalse(loadedActive[0].subtasks[1].isCompleted)
      assertEquals("Charge soldering iron", loadedActive[0].subtasks[1].title)
      assertEquals(2, loadedActive[0].subtasks[1].subtasks.size)
      assertTrue(loadedActive[0].subtasks[1].subtasks[0].isCompleted)
      assertEquals("Find USB-C PD cable", loadedActive[0].subtasks[1].subtasks[0].title)
      assertTrue(loadedActive[0].subtasks[1].subtasks[1].isCompleted)
      assertEquals("Inspect chisel tip", loadedActive[0].subtasks[1].subtasks[1].title)

      assertEquals(1, loadedCompleted.size)
      assertEquals("Clean workbench", loadedCompleted[0].title)
      assertEquals(1, loadedCompleted[0].subtasks.size)
      assertTrue(loadedCompleted[0].subtasks[0].isCompleted)
      assertEquals("Wipe ESD mat", loadedCompleted[0].subtasks[0].title)
    } finally {
      tempRootDir.deleteRecursively()
    }
  }

  @Test
  fun engine_calculateDragAutoScrollSpeed_scrollsNearVisibleEdgesAndHonorsBoundaries() {
    val viewportTop = 100f
    val viewportBottom = 700f
    val threshold = 60f
    val maxStep = 15f

    // 1. Pointer in middle of viewport -> 0f speed
    val centerSpeed = TodoListEngine.calculateDragAutoScrollSpeed(
      pointerY = 400f,
      viewportTop = viewportTop,
      viewportBottom = viewportBottom,
      edgeThresholdPx = threshold,
      maxScrollStepPx = maxStep,
      canScrollBackward = true,
      canScrollForward = true,
    )
    assertEquals(0f, centerSpeed, 0.001f)

    // 2. Pointer halfway into bottom edge zone (700 - 30 = 670) -> +0.5 * maxStep
    val bottomHalfSpeed = TodoListEngine.calculateDragAutoScrollSpeed(
      pointerY = 670f,
      viewportTop = viewportTop,
      viewportBottom = viewportBottom,
      edgeThresholdPx = threshold,
      maxScrollStepPx = maxStep,
      canScrollBackward = true,
      canScrollForward = true,
    )
    assertEquals(7.5f, bottomHalfSpeed, 0.001f)

    // 3. Pointer at or past bottom edge (710) -> clamped to +maxStep
    val bottomMaxSpeed = TodoListEngine.calculateDragAutoScrollSpeed(
      pointerY = 710f,
      viewportTop = viewportTop,
      viewportBottom = viewportBottom,
      edgeThresholdPx = threshold,
      maxScrollStepPx = maxStep,
      canScrollBackward = true,
      canScrollForward = true,
    )
    assertEquals(15f, bottomMaxSpeed, 0.001f)

    // 4. Pointer halfway into top edge zone (100 + 30 = 130) -> -0.5 * maxStep
    val topHalfSpeed = TodoListEngine.calculateDragAutoScrollSpeed(
      pointerY = 130f,
      viewportTop = viewportTop,
      viewportBottom = viewportBottom,
      edgeThresholdPx = threshold,
      maxScrollStepPx = maxStep,
      canScrollBackward = true,
      canScrollForward = true,
    )
    assertEquals(-7.5f, topHalfSpeed, 0.001f)

    // 5. No auto-scroll when container cannot scroll in that direction or item is already at end of section
    assertEquals(
      0f,
      TodoListEngine.calculateDragAutoScrollSpeed(
        pointerY = 685f,
        viewportTop = viewportTop,
        viewportBottom = viewportBottom,
        edgeThresholdPx = threshold,
        maxScrollStepPx = maxStep,
        canScrollBackward = true,
        canScrollForward = false,
      ),
      0.001f,
    )
    assertEquals(
      0f,
      TodoListEngine.calculateDragAutoScrollSpeed(
        pointerY = 685f,
        viewportTop = viewportTop,
        viewportBottom = viewportBottom,
        edgeThresholdPx = threshold,
        maxScrollStepPx = maxStep,
        canScrollBackward = true,
        canScrollForward = true,
        canMoveItemForward = false,
      ),
      0.001f,
    )
    assertEquals(
      0f,
      TodoListEngine.calculateDragAutoScrollSpeed(
        pointerY = 115f,
        viewportTop = viewportTop,
        viewportBottom = viewportBottom,
        edgeThresholdPx = threshold,
        maxScrollStepPx = maxStep,
        canScrollBackward = true,
        canScrollForward = true,
        canMoveItemBackward = false,
      ),
      0.001f,
    )

    // 6. Starting inside top edge zone (topEdgeTriggerY = 120) and dragging down to 135 does NOT scroll up,
    //    while dragging up to 110 DOES scroll up
    assertEquals(
      0f,
      TodoListEngine.calculateDragAutoScrollSpeed(
        pointerY = 135f,
        viewportTop = viewportTop,
        viewportBottom = viewportBottom,
        edgeThresholdPx = threshold,
        maxScrollStepPx = maxStep,
        canScrollBackward = true,
        canScrollForward = true,
        topEdgeTriggerY = 120f,
      ),
      0.001f,
    )
    assertEquals(
      -7.5f,
      TodoListEngine.calculateDragAutoScrollSpeed(
        pointerY = 110f,
        viewportTop = viewportTop,
        viewportBottom = viewportBottom,
        edgeThresholdPx = threshold,
        maxScrollStepPx = maxStep,
        canScrollBackward = true,
        canScrollForward = true,
        topEdgeTriggerY = 120f,
      ),
      0.001f,
    )
  }

  @Test
  fun resolveWidgetPalette_synchronizesWithThemeAccentMusicAndStarSignColors() {
    val repo = dev.knoir.toolbox.ui.main.InMemoryNavigationPreferencesRepository()
    try {
      // 1. Light vs Dark theme mode updates widget palette immediately
      repo.setMusicPlayerThemeEnabled(false)
      repo.setThemeMode(dev.knoir.toolbox.ui.main.ThemeMode.LIGHT)
      repo.setThemeColor("#2E7D32")
      repo.setAccentColor("#E65100")

      val lightGreenPalette = TodoListWidgets.resolveWidgetPalette()
      assertFalse(lightGreenPalette.isDarkTheme)

      repo.setThemeMode(dev.knoir.toolbox.ui.main.ThemeMode.DARK)
      val darkGreenPalette = TodoListWidgets.resolveWidgetPalette()
      assertTrue(darkGreenPalette.isDarkTheme)
      org.junit.Assert.assertNotEquals(lightGreenPalette.surfaceArgb, darkGreenPalette.surfaceArgb)

      // 2. Changing Theme Color updates primary & container tokens across widgets
      repo.setThemeColor("#C62828")
      val darkRedPalette = TodoListWidgets.resolveWidgetPalette()
      org.junit.Assert.assertNotEquals(darkGreenPalette.primaryArgb, darkRedPalette.primaryArgb)
      org.junit.Assert.assertNotEquals(darkGreenPalette.primaryContainerArgb, darkRedPalette.primaryContainerArgb)

      // 3. Changing Accent Color updates tertiary tokens across widgets
      repo.setAccentColor("#00ACC1")
      val cyanAccentPalette = TodoListWidgets.resolveWidgetPalette()
      org.junit.Assert.assertNotEquals(darkRedPalette.tertiaryArgb, cyanAccentPalette.tertiaryArgb)
      org.junit.Assert.assertNotEquals(darkRedPalette.tertiaryContainerArgb, cyanAccentPalette.tertiaryContainerArgb)

      // 4. Enabling Music Player theme while music is playing synchronizes widget colors with active track palette
      repo.setMusicPlayerThemeEnabled(true)
      repo.setMusicPlayerColorOption(dev.knoir.toolbox.ui.main.THEME_COLOR_MUSIC_PLAYER)
      val track1 = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS[0]
      val track2 = MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS[2]
      MusicPlayerEngine.updateActiveTrackPalette(track1, MusicPlayerEngine.resolveTrackPalette(track1))
      MusicPlayerEngine.setMusicPlayingForTest(true)

      val musicTrack1Palette = TodoListWidgets.resolveWidgetPalette()
      org.junit.Assert.assertNotEquals(cyanAccentPalette.primaryArgb, musicTrack1Palette.primaryArgb)

      // Switching track palette updates widget palette
      MusicPlayerEngine.updateActiveTrackPalette(track2, MusicPlayerEngine.resolveTrackPalette(track2))
      val musicTrack2Palette = TodoListWidgets.resolveWidgetPalette()
      org.junit.Assert.assertNotEquals(musicTrack1Palette.primaryArgb, musicTrack2Palette.primaryArgb)

      // Pausing music falls back to user's selected theme color (#C62828)
      MusicPlayerEngine.setMusicPlayingForTest(false)
      val pausedFallbackPalette = TodoListWidgets.resolveWidgetPalette()
      assertEquals(cyanAccentPalette.primaryArgb, pausedFallbackPalette.primaryArgb)

      // 5. Star Sign theme color synchronizes widget palette with active sign's power color
      repo.setThemeColor(dev.knoir.toolbox.ui.main.THEME_COLOR_STARS_SIGN)
      val starsPalette = TodoListWidgets.resolveWidgetPalette()
      org.junit.Assert.assertNotEquals(cyanAccentPalette.primaryArgb, starsPalette.primaryArgb)
    } finally {
      MusicPlayerEngine.resetPlaybackSession()
      dev.knoir.toolbox.ui.main.resetAllSettingsToDefaults(repo)
    }
  }

  @Test
  fun customRecurrenceTask_stepsAcrossSelectedWeekdaysAndStopsAtMaxOccurrencesOrEndDate() {
    // 1. Repeats every 2 weeks on Mon & Thu, ending after 3 occurrences
    val monNov23 = CalendarDay(2026, 11, 23) // Monday
    val customRule = TodoRecurrenceRule.fromCustomRecurrenceRule(
      CustomRecurrenceRule(
        interval = 2,
        frequency = CustomRecurrenceFrequency.WEEK,
        daysOfWeek = setOf(Calendar.MONDAY, Calendar.THURSDAY),
        endMode = RecurrenceEndMode.AFTER_OCCURRENCES,
        maxOccurrences = 3,
      )
    )
    val task = TodoItem(
      id = "todo_custom_wk",
      title = "Calibrate bench power supply",
      scheduledAtMillis = monNov23.withTime(9, 30),
      recurrenceRule = customRule,
    )

    // Verify JSON round-trip and Calendar projection
    val restored = TodoItem.fromJson(task.toJson())
    assertEquals(customRule, restored.recurrenceRule)
    val projectedEvents = CalendarEngine.projectTodoTasksToCalendarEvents(listOf(task))
    assertEquals(1, projectedEvents.size)
    assertNotNull(CalendarEngine.occurrenceForDay(projectedEvents.first(), CalendarDay(2026, 11, 23))) // #1 Mon
    assertNotNull(CalendarEngine.occurrenceForDay(projectedEvents.first(), CalendarDay(2026, 11, 26))) // #2 Thu
    assertNull(CalendarEngine.occurrenceForDay(projectedEvents.first(), CalendarDay(2026, 11, 30))) // Skipped week
    assertNotNull(CalendarEngine.occurrenceForDay(projectedEvents.first(), CalendarDay(2026, 12, 7))) // #3 Mon
    assertNull(CalendarEngine.occurrenceForDay(projectedEvents.first(), CalendarDay(2026, 12, 10))) // Past 3rd occurrence

    // Completion #1 on Monday Nov 23 -> reschedules to Thursday Nov 26 at 9:30 AM (same week!)
    var snap = TodoHistorySnapshot(tasks = listOf(task), completedToday = 0)
    snap = TodoListEngine.completeTask(snap, "todo_custom_wk", nowMillis = monNov23.withTime(10, 0))
    assertEquals(1, snap.tasks.size)
    assertEquals(CalendarDay(2026, 11, 26).withTime(9, 30), snap.tasks.first().scheduledAtMillis)
    assertEquals(1, snap.tasks.first().recurrenceRule?.completedOccurrences)

    // Completion #2 on Thursday Nov 26 -> jumps 2 weeks to Monday Dec 7 at 9:30 AM!
    snap = TodoListEngine.completeTask(
      snap,
      "todo_custom_wk",
      nowMillis = CalendarDay(2026, 11, 26).withTime(10, 0),
    )
    assertEquals(1, snap.tasks.size)
    assertEquals(CalendarDay(2026, 12, 7).withTime(9, 30), snap.tasks.first().scheduledAtMillis)
    assertEquals(2, snap.tasks.first().recurrenceRule?.completedOccurrences)

    // Completion #3 on Monday Dec 7 -> reaches maxOccurrences = 3, so recurrence finishes & task moves to completed!
    snap = TodoListEngine.completeTask(
      snap,
      "todo_custom_wk",
      nowMillis = CalendarDay(2026, 12, 7).withTime(10, 0),
    )
    assertTrue(snap.tasks.isEmpty())
    assertEquals(3, snap.completedToday)

    // 2. End On Date ("On Dec 28, 2026"): Weekly task stops rescheduling once next occurrence exceeds end date
    val satDec26 = CalendarDay(2026, 12, 26)
    val onDateRule = TodoRecurrenceRule.fromCustomRecurrenceRule(
      CustomRecurrenceRule(
        interval = 1,
        frequency = CustomRecurrenceFrequency.WEEK,
        daysOfWeek = setOf(Calendar.SATURDAY),
        endMode = RecurrenceEndMode.ON_DATE,
        endDateKey = "2026-12-28",
      )
    )
    val endDateTask = TodoItem(
      id = "todo_end_date",
      title = "Backup NAS snapshots",
      scheduledAtMillis = satDec26.withTime(18, 0),
      recurrenceRule = onDateRule,
    )
    // Next Saturday would be Jan 2, 2027 (> Dec 28, 2026), so completing Dec 26 finishes the series!
    val afterEndDateComplete = TodoListEngine.completeTask(
      TodoHistorySnapshot(tasks = listOf(endDateTask), completedToday = 0),
      "todo_end_date",
      nowMillis = satDec26.withTime(19, 0),
    )
    assertTrue(afterEndDateComplete.tasks.isEmpty())
    assertEquals(1, afterEndDateComplete.completedTasks.size)
  }

  @Test
  fun uncompleteTask_recursivelyUncompletesNestedSubtasks_andDailyRecurrencePreservesScheduledClockTime() {
    val nestedTask = TodoItem(
      id = "nested_1",
      title = "Release v2.0",
      subtasks = listOf(
        TodoSubTask(
          id = "s1",
          title = "QA Pass",
          isCompleted = false,
          subtasks = listOf(
            TodoSubTask(
              id = "s1_deep",
              title = "Verify widgets",
              isCompleted = false,
            ),
          ),
        ),
      ),
    )
    val completedSnap = TodoListEngine.completeTask(
      TodoHistorySnapshot(tasks = listOf(nestedTask), completedToday = 0),
      "nested_1",
    )
    assertTrue(completedSnap.completedTasks.single().subtasks.single().subtasks.single().isCompleted)

    val uncompletedSnap = TodoListEngine.uncompleteTask(completedSnap, "nested_1")
    val restoredDeep = uncompletedSnap.tasks.single().subtasks.single().subtasks.single()
    assertFalse("Depth >= 1 nested subtasks must be uncompleted when parent is restored", restoredDeep.isCompleted)

    // Daily calendar preset completed at 2:45 PM must preserve its 9:00 AM scheduled reminder time
    val day1 = CalendarDay(2026, 11, 28)
    val dailyTask = TodoItem(
      id = "daily_9am",
      title = "Morning standup",
      scheduledAtMillis = day1.withTime(9, 0),
      recurrenceRule = TodoRecurrenceRule.DAILY,
    )
    val afterDailyComplete = TodoListEngine.completeTask(
      TodoHistorySnapshot(tasks = listOf(dailyTask), completedToday = 0),
      "daily_9am",
      nowMillis = day1.withTime(14, 45),
    )
    assertEquals(
      CalendarDay(2026, 11, 29).withTime(9, 0),
      afterDailyComplete.tasks.single().scheduledAtMillis,
    )
  }

  @Test
  fun scheduleAndRepeatQuickPresets_matchGroupedPillSpec() {
    assertEquals(3, TODO_SCHEDULE_PRESET_GROUPS.size)

    val minHrGroup = TODO_SCHEDULE_PRESET_GROUPS[0]
    assertEquals("Minutes / Hours", minHrGroup.title)
    assertEquals(
      listOf("15 min", "20 min", "30 min", "1 hr", "2 hr", "4 hr"),
      minHrGroup.presets.map { it.label },
    )

    val dayWkGroup = TODO_SCHEDULE_PRESET_GROUPS[1]
    assertEquals("Days / Weeks", dayWkGroup.title)
    assertEquals(
      listOf("1 day", "3 days", "5 days", "1 wk", "2 wks", "3 wks"),
      dayWkGroup.presets.map { it.label },
    )

    val monthGroup = TODO_SCHEDULE_PRESET_GROUPS[2]
    assertEquals("Months", monthGroup.title)
    assertEquals(
      listOf("1 mo", "2 mo", "3 mo", "4 mo", "6 mo"),
      monthGroup.presets.map { it.label },
    )

    assertEquals(
      listOf("Does not repeat", "Daily", "Weekly", "Monthly", "Custom"),
      TodoRepeatQuickPreset.entries.map { it.label },
    )

    assertEquals(TodoRepeatQuickPreset.DOES_NOT_REPEAT, TodoRepeatQuickPreset.activePresetFor(null))
    assertEquals(TodoRepeatQuickPreset.DAILY, TodoRepeatQuickPreset.activePresetFor(TodoRecurrenceRule.DAILY))
    assertEquals(TodoRepeatQuickPreset.WEEKLY, TodoRepeatQuickPreset.activePresetFor(TodoRecurrenceRule.WEEKLY))
    assertEquals(TodoRepeatQuickPreset.MONTHLY, TodoRepeatQuickPreset.activePresetFor(TodoRecurrenceRule.MONTHLY))

    val explicitCustomDaily = TodoRecurrenceRule.fromCustomRecurrenceRule(
      CustomRecurrenceRule(interval = 1, frequency = CustomRecurrenceFrequency.DAY),
    )
    assertEquals(TodoRepeatQuickPreset.CUSTOM, TodoRepeatQuickPreset.activePresetFor(explicitCustomDaily))
    assertEquals(TodoRepeatQuickPreset.CUSTOM, TodoRepeatQuickPreset.activePresetFor(TodoRecurrenceRule.YEARLY))
  }

  @Test
  fun notificationShortcuts_completeTaskAndRequestTargetedReschedule() {
    val now = 1_760_000_000_000L
    val oneShotTask = TodoItem(
      id = "due-one-shot",
      title = "Replace multimeter battery",
      scheduledAtMillis = now - 60_000L,
      notifiedAtScheduleMillis = now - 60_000L,
    )
    val recurringTask = TodoItem(
      id = "due-recurring",
      title = "Back up workshop notes",
      scheduledAtMillis = now - 60_000L,
      notifiedAtScheduleMillis = now - 60_000L,
      recurrenceRule = TodoRecurrenceRule.DAILY,
    )
    val repo = InMemoryTodoListRepository(initialTasks = listOf(oneShotTask, recurringTask))

    val versionBefore = TodoListEngine.externalMutationVersion
    val afterOneShot = TodoNotificationHelper.handleCompleteFromNotification(
      context = null,
      repository = repo,
      taskId = "due-one-shot",
      nowMillis = now,
    )
    assertNotNull(afterOneShot)
    assertEquals(versionBefore + 1, TodoListEngine.externalMutationVersion)
    assertEquals(listOf("due-recurring"), repo.loadTasks().map { it.id })
    assertEquals(1, repo.getCompletedTodayCount(getTodayDateKey(now)))
    assertEquals(listOf("due-one-shot"), repo.loadCompletedTasks(getTodayDateKey(now)).map { it.id })

    // Completing a recurring task from notification advances it to its next scheduled occurrence
    val afterRecurring = TodoNotificationHelper.handleCompleteFromNotification(
      context = null,
      repository = repo,
      taskId = "due-recurring",
      nowMillis = now,
    )
    assertNotNull(afterRecurring)
    assertEquals(2, repo.getCompletedTodayCount(getTodayDateKey(now)))
    val rescheduled = repo.loadTasks().single()
    assertEquals("due-recurring", rescheduled.id)
    assertTrue((rescheduled.scheduledAtMillis ?: 0L) > now)
    assertNull(rescheduled.notifiedAtScheduleMillis)

    // Reschedule notification action targets the exact task ID in PendingQuickActionRequest
    TodoListEngine.requestQuickAction(openSchedule = true, rescheduleTaskId = "due-recurring")
    val pending = TodoListEngine.consumePendingQuickActionRequest()
    assertNotNull(pending)
    assertTrue(pending!!.openSchedule)
    assertEquals("due-recurring", pending.rescheduleTaskId)
    assertNull(TodoListEngine.consumePendingQuickActionRequest())
  }

  @Test
  fun inlineEditHelpers_resolveTappedCursorFallbacksAndSingleParagraphNewlines() {
    assertEquals(
      0,
      resolveTappedCursorOffset(
        text = "",
        textLayoutResult = null,
        tapOffsetInContainer = Offset(24f, 12f),
      ),
    )
    assertEquals(
      12,
      resolveTappedCursorOffset(
        text = "Buy oat milk",
        textLayoutResult = null,
        tapOffsetInContainer = Offset(24f, 12f),
      ),
    )

    // Normal typing without line breaks passes through unchanged
    val normalEdit = evaluateSingleParagraphEdit(
      previousText = "Buy milk",
      updatedValue = TextFieldValue("Buy oat milk", selection = TextRange(8)),
    )
    assertEquals(SingleParagraphInputOutcome.NONE, normalEdit.first)
    assertEquals("Buy oat milk", normalEdit.second.text)
    assertEquals(TextRange(8), normalEdit.second.selection)

    // Soft-keyboard Enter inserting a newline without other text changes triggers submit
    val enterSubmit = evaluateSingleParagraphEdit(
      previousText = "Buy oat milk",
      updatedValue = TextFieldValue("Buy \noat milk", selection = TextRange(5)),
    )
    assertEquals(SingleParagraphInputOutcome.SUBMIT, enterSubmit.first)

    // Pasted multiline text replaces line breaks with spaces and preserves valid cursor range
    val multilinePaste = evaluateSingleParagraphEdit(
      previousText = "Buy",
      updatedValue = TextFieldValue("Buy milk\r\nand eggs", selection = TextRange(18)),
    )
    assertEquals(SingleParagraphInputOutcome.SANITIZED, multilinePaste.first)
    assertEquals("Buy milk and eggs", multilinePaste.second.text)
    assertEquals(TextRange(17), multilinePaste.second.selection)
  }

  @Test
  fun scheduledTaskSync_keepsNotificationInAppCardAndTaskListAligned() {
    val scheduledAt = 1_800_000_000_000L
    val nowDue = scheduledAt + 5_000L
    val nextHour = scheduledAt + 3_600_000L

    val recurringTask = TodoItem(
      id = "due-sync-1",
      title = "Take vitamins",
      notes = "With water",
      scheduledAtMillis = scheduledAt,
      recurrenceRule = TodoRecurrenceRule.DAILY,
    )
    val repo = InMemoryTodoListRepository(initialTasks = listOf(recurringTask))

    // 1. Background alarm fires -> task is marked notified and appears in active in-app due cards
    val consumed = TodoListEngine.consumeScheduledAlarm(
      repository = repo,
      taskId = recurringTask.id,
      scheduledAtMillis = scheduledAt,
    )
    assertNotNull(consumed)
    val afterAlarmTasks = repo.loadTasks()
    assertEquals(listOf("due-sync-1"), TodoListEngine.getActiveDueNotificationTasks(afterAlarmTasks, nowDue).map { it.id })

    // 2. Adding an unrelated task must NOT dismiss the due task's system notification
    val withUnrelated = listOf(TodoItem(id = "unrelated", title = "Buy coffee")) + afterAlarmTasks
    assertTrue(
      "Unrelated task mutation must not dismiss active due task notification",
      "due-sync-1" !in TodoListEngine.getTaskIdsToDismissNotifications(afterAlarmTasks, withUnrelated, nowDue),
    )

    // 3. Editing the due task's title/notes updates the live in-app card AND triggers silent notification refresh
    val editedTasks = TodoListEngine.updateTaskNotes(afterAlarmTasks, "due-sync-1", "With breakfast")
    val liveCardTask = TodoListEngine.getActiveDueNotificationTasks(editedTasks, nowDue).single()
    assertEquals("With breakfast", liveCardTask.notes)
    assertEquals(
      listOf("due-sync-1"),
      TodoListEngine.getTasksToRefreshNotifications(afterAlarmTasks, editedTasks, nowDue).map { it.id },
    )
    assertTrue(TodoListEngine.getTaskIdsToDismissNotifications(afterAlarmTasks, editedTasks, nowDue).isEmpty())

    // 4. Completing a recurring due task dismisses the old notification and removes the in-app card
    val completedRecurringSnapshot = TodoListEngine.completeTask(
      snapshot = TodoHistorySnapshot(tasks = editedTasks, completedToday = 0),
      taskId = "due-sync-1",
      nowMillis = nowDue,
    )
    assertEquals(
      setOf("due-sync-1"),
      TodoListEngine.getTaskIdsToDismissNotifications(editedTasks, completedRecurringSnapshot.tasks, nowDue),
    )
    assertTrue(TodoListEngine.getActiveDueNotificationTasks(completedRecurringSnapshot.tasks, nowDue).isEmpty())

    // 5. Rescheduling a due task to a future time dismisses the old notification and clears in-app card
    val rescheduledTasks = TodoListEngine.scheduleTask(
      tasks = editedTasks,
      taskId = "due-sync-1",
      scheduledAtMillis = nextHour,
      recurrenceRule = TodoRecurrenceRule.DAILY,
    )
    assertEquals(
      setOf("due-sync-1"),
      TodoListEngine.getTaskIdsToDismissNotifications(editedTasks, rescheduledTasks, nowDue),
    )
    assertTrue(TodoListEngine.getActiveDueNotificationTasks(rescheduledTasks, nowDue).isEmpty())

    // 6. Swiping away the system notification dismisses the in-app card and notifies external observers,
    //    while ignoring stale dismissals for older schedule timestamps
    val repo2 = InMemoryTodoListRepository(initialTasks = afterAlarmTasks)
    val versionBefore = TodoListEngine.externalMutationVersion
    assertFalse(
      TodoNotificationHelper.handleDismissFromNotification(
        context = null,
        repository = repo2,
        taskId = "due-sync-1",
        scheduledAtMillis = scheduledAt - 60_000L,
      ),
    )
    assertEquals(1, TodoListEngine.getActiveDueNotificationTasks(repo2.loadTasks(), nowDue).size)

    assertTrue(
      TodoNotificationHelper.handleDismissFromNotification(
        context = null,
        repository = repo2,
        taskId = "due-sync-1",
        scheduledAtMillis = scheduledAt,
      ),
    )
    assertTrue(TodoListEngine.externalMutationVersion > versionBefore)
    val afterDismissTasks = repo2.loadTasks()
    assertTrue(TodoListEngine.getActiveDueNotificationTasks(afterDismissTasks, nowDue).isEmpty())
    assertTrue(TodoListEngine.getDueUnnotifiedTasks(afterDismissTasks, nowDue).isEmpty())
    assertNull(
      TodoListEngine.consumeScheduledAlarm(
        repository = repo2,
        taskId = "due-sync-1",
        scheduledAtMillis = scheduledAt,
      ),
    )

    // JSON round-trip preserves dismissedNotificationAtScheduleMillis
    val restored = TodoItem.fromJson(afterDismissTasks.single().toJson())
    assertEquals(scheduledAt, restored.dismissedNotificationAtScheduleMillis)
    assertTrue(restored.isNotificationDismissedForCurrentSchedule())

    // Rescheduling after dismissal clears dismissedNotificationAtScheduleMillis so future schedule alerts again
    val rescheduledAfterDismiss = TodoListEngine.scheduleTask(
      tasks = afterDismissTasks,
      taskId = "due-sync-1",
      scheduledAtMillis = nextHour,
    )
    assertNull(rescheduledAfterDismiss.single().dismissedNotificationAtScheduleMillis)
    assertEquals(1, TodoListEngine.getDueUnnotifiedTasks(rescheduledAfterDismiss, nextHour).size)
  }

  @Test
  fun todoWidget_buildTaskItemSubtitleHidesCheckedSubtasksWithCheckedCountText() {
    val now = 1_760_000_000_000L

    // Only unchecked subtasks: shows unchecked items without checked count text
    val uncheckedOnly = TodoItem(
      id = "t-unchecked",
      title = "Pack kit",
      subtasks = listOf(
        TodoSubTask(id = "s1", title = "Multimeter", isCompleted = false),
        TodoSubTask(id = "s2", title = "Probes", isCompleted = false),
      ),
    )
    assertEquals(
      "○ Multimeter • ○ Probes",
      TodoListWidgets.buildTaskItemSubtitle(uncheckedOnly, now),
    )

    // Mixed with 1 checked subtask: hides checked item and appends "+ 1 checked item"
    val oneChecked = TodoItem(
      id = "t-one-checked",
      title = "Order leads",
      subtasks = listOf(
        TodoSubTask(id = "s1", title = "Red 1m", isCompleted = true),
        TodoSubTask(id = "s2", title = "Black 1m", isCompleted = false),
      ),
    )
    assertEquals(
      "○ Black 1m • + 1 checked item",
      TodoListWidgets.buildTaskItemSubtitle(oneChecked, now),
    )

    // Mixed with multiple checked subtasks (including nested): hides checked items and appends "+ 2 checked items"
    val multiChecked = TodoItem(
      id = "t-multi-checked",
      title = "Bench setup",
      subtasks = listOf(
        TodoSubTask(
          id = "s1",
          title = "Power rail",
          isCompleted = false,
          subtasks = listOf(
            TodoSubTask(id = "s1a", title = "Check 5V", isCompleted = true),
            TodoSubTask(id = "s1b", title = "Check 3.3V", isCompleted = false),
          ),
        ),
        TodoSubTask(id = "s2", title = "Ground strap", isCompleted = true),
      ),
    )
    assertEquals(
      "○ Power rail • ○ Check 3.3V • + 2 checked items",
      TodoListWidgets.buildTaskItemSubtitle(multiChecked, now),
    )

    // All subtasks checked (singular and plural)
    val allOneChecked = TodoItem(
      id = "t-all-one",
      title = "Single done",
      subtasks = listOf(TodoSubTask(id = "s1", title = "Done item", isCompleted = true)),
    )
    assertEquals(
      "+ 1 checked item",
      TodoListWidgets.buildTaskItemSubtitle(allOneChecked, now),
    )

    val allMultiChecked = TodoItem(
      id = "t-all-multi",
      title = "All done",
      subtasks = listOf(
        TodoSubTask(id = "s1", title = "First done", isCompleted = true),
        TodoSubTask(id = "s2", title = "Second done", isCompleted = true),
      ),
    )
    assertEquals(
      "+ 2 checked items",
      TodoListWidgets.buildTaskItemSubtitle(allMultiChecked, now),
    )
  }

  @Test
  fun scheduledView_ordersTasksChronologicallyWithNearestAtTop() {
    val now = 1_760_000_000_000L
    val unscheduled = TodoItem(id = "u1", title = "Unscheduled task")
    val farFuture = TodoItem(
      id = "s-far",
      title = "Next week",
      scheduledAtMillis = now + 7 * 24L * 3_600_000L,
    )
    val soonest = TodoItem(
      id = "s-soonest",
      title = "In 30 minutes",
      scheduledAtMillis = now + 30 * 60_000L,
    )
    val overdue = TodoItem(
      id = "s-overdue",
      title = "10 minutes ago",
      scheduledAtMillis = now - 10 * 60_000L,
    )
    val tomorrowFirst = TodoItem(
      id = "s-tomorrow-1",
      title = "Tomorrow A",
      scheduledAtMillis = now + 24L * 3_600_000L,
    )
    val tomorrowSecond = TodoItem(
      id = "s-tomorrow-2",
      title = "Tomorrow B",
      scheduledAtMillis = now + 24L * 3_600_000L,
    )

    // Deliberately unsorted input order
    val tasks = listOf(farFuture, unscheduled, tomorrowFirst, soonest, tomorrowSecond, overdue)

    val ordered = TodoListEngine.getScheduledViewTasks(tasks)
    assertEquals(
      listOf("s-overdue", "s-soonest", "s-tomorrow-1", "s-tomorrow-2", "s-far"),
      ordered.map { it.id },
    )

    // Scheduled To-Do widget uses the same chronological ordering
    val widgetOrdered = TodoWidgetConfig(TodoWidgetFilterMode.SCHEDULED).filterTasks(tasks, now)
    assertEquals(
      listOf("s-overdue", "s-soonest", "s-tomorrow-1", "s-tomorrow-2", "s-far"),
      widgetOrdered.map { it.id },
    )
  }
}
