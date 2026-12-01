package com.example.toolbox.ui.tools

import com.example.toolbox.ui.main.AppPermission
import com.example.toolbox.ui.main.Tool
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BackgroundProcessEngineTest {

  @Before
  fun setUp() {
    BackgroundProcessManager.resetForTesting()
  }

  @After
  fun tearDown() {
    BackgroundProcessManager.resetForTesting()
  }

  @Test
  fun hasNotificationPermissionReturnsFalseForNullContext() {
    assertFalse(BackgroundProcessManager.hasNotificationPermission(null))
  }

  @Test
  fun startUpdateAndFinishSingleTaskTracksStateCorrectly() {
    BackgroundProcessManager.startTask(
      context = null,
      taskId = "gallery_photo_indexing",
      tool = Tool.GALLERY,
      title = "Indexing gallery photos",
      detail = "0 / 10 photos",
      progress = 0,
      maxProgress = 10,
    )

    val active = BackgroundProcessManager.activeTasks.value
    assertEquals(1, active.size)
    assertEquals("gallery_photo_indexing", active.first().id)
    assertEquals(0, active.first().progressPercent)
    assertTrue(active.first().isDeterminate)

    BackgroundProcessManager.updateTask(
      context = null,
      taskId = "gallery_photo_indexing",
      detail = "5 / 10 photos",
      progress = 5,
      maxProgress = 10,
    )

    val updated = BackgroundProcessManager.activeTasks.value.first()
    assertEquals("5 / 10 photos", updated.detail)
    assertEquals(50, updated.progressPercent)

    BackgroundProcessManager.finishTask(context = null, taskId = "gallery_photo_indexing")
    assertTrue(BackgroundProcessManager.activeTasks.value.isEmpty())
  }

  @Test
  fun runTaskCleansUpOnSuccessAndException() = runTest {
    val result = BackgroundProcessManager.runTask(
      context = null,
      taskId = "music_library_indexing",
      tool = Tool.MUSIC,
      title = "Indexing music library",
      detail = "Scanning...",
    ) { handle ->
      assertEquals(1, BackgroundProcessManager.activeTasks.value.size)
      handle.update(detail = "Caching album artwork (4 / 8)", progress = 4, maxProgress = 8)
      assertEquals(50, BackgroundProcessManager.activeTasks.value.first().progressPercent)
      "done"
    }
    assertEquals("done", result)
    assertTrue(BackgroundProcessManager.activeTasks.value.isEmpty())

    var threw = false
    try {
      BackgroundProcessManager.runTask(
        context = null,
        taskId = "failing_task",
        tool = Tool.VIDEO_EDITOR,
        title = "Exporting video",
      ) {
        assertEquals(1, BackgroundProcessManager.activeTasks.value.size)
        throw IllegalStateException("boom")
      }
    } catch (_: IllegalStateException) {
      threw = true
    }
    assertTrue(threw)
    assertTrue(BackgroundProcessManager.activeTasks.value.isEmpty())
  }

  @Test
  fun buildNotificationSummaryFormatsSingleAndMultipleTasks() {
    assertNull(BackgroundProcessManager.buildNotificationSummary(emptyList()))

    val single = BackgroundTaskState(
      id = "gallery",
      tool = Tool.GALLERY,
      title = "Indexing gallery photos",
      detail = "12 / 24 photos",
      progress = 12,
      maxProgress = 24,
      cancellable = true,
    )
    val singleSummary = BackgroundProcessManager.buildNotificationSummary(listOf(single))
    assertNotNull(singleSummary)
    assertEquals("Indexing gallery photos", singleSummary!!.title)
    assertEquals("12 / 24 photos (50%)", singleSummary.contentText)
    assertEquals(12, singleSummary.progress)
    assertEquals(24, singleSummary.maxProgress)
    assertFalse(singleSummary.indeterminate)
    assertTrue(singleSummary.hasCancellableTasks)
    assertEquals(Tool.GALLERY, singleSummary.primaryTool)

    val second = BackgroundTaskState(
      id = "music",
      tool = Tool.MUSIC,
      title = "Indexing music library",
      detail = "Caching album artwork (3 / 3)",
      progress = 3,
      maxProgress = 3,
      cancellable = false,
    )
    val multiSummary = BackgroundProcessManager.buildNotificationSummary(listOf(single, second))
    assertNotNull(multiSummary)
    assertEquals("2 background tasks running", multiSummary!!.title)
    assertEquals(75, multiSummary.progress)
    assertEquals(100, multiSummary.maxProgress)
    assertFalse(multiSummary.indeterminate)
    assertTrue(multiSummary.hasCancellableTasks)
    assertEquals(2, multiSummary.detailLines.size)
  }

  @Test
  fun cancelCallbacksInvokeRegisteredHandlers() {
    var galleryCancelled = false
    var musicCancelled = false

    BackgroundProcessManager.startTask(
      context = null,
      taskId = "gallery",
      tool = Tool.GALLERY,
      title = "Indexing gallery photos",
      onCancel = { galleryCancelled = true },
    )
    BackgroundProcessManager.startTask(
      context = null,
      taskId = "music",
      tool = Tool.MUSIC,
      title = "Indexing music library",
      onCancel = { musicCancelled = true },
    )

    assertTrue(BackgroundProcessManager.cancelTask("gallery"))
    assertTrue(galleryCancelled)
    assertFalse(musicCancelled)

    val count = BackgroundProcessManager.cancelAllCancellableTasks()
    assertEquals(2, count)
    assertTrue(musicCancelled)
  }

  @Test
  fun cancelAllTasksInvokesCallbacksAndImmediatelyClearsActiveTasks() {
    var cancelled = false
    BackgroundProcessManager.startTask(
      context = null,
      taskId = "gallery",
      tool = Tool.GALLERY,
      title = "Indexing gallery photos",
      onCancel = { cancelled = true },
    )
    BackgroundProcessManager.startTask(
      context = null,
      taskId = "archive",
      tool = Tool.ARCHIVE,
      title = "Creating archive",
      onCancel = null,
    )

    val cleared = BackgroundProcessManager.cancelAllTasks(context = null)
    assertEquals(2, cleared)
    assertTrue(cancelled)
    assertTrue(BackgroundProcessManager.activeTasks.value.isEmpty())
  }

  @Test
  fun postNotificationsPermissionIncludesHeavyBackgroundTools() {
    val tools = AppPermission.POST_NOTIFICATIONS.toolsUsingPermission
    assertTrue(Tool.GALLERY in tools)
    assertTrue(Tool.MUSIC in tools)
    assertTrue(Tool.FILE_CONVERTER in tools)
    assertTrue(Tool.VIDEO_EDITOR in tools)
    assertTrue(Tool.AUDIO_EDITOR in tools)
    assertTrue(Tool.ARCHIVE in tools)
  }
}
