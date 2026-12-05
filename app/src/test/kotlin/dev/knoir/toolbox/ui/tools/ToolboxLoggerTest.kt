package dev.knoir.toolbox.ui.tools

import dev.knoir.toolbox.ui.main.ErrorLogManager
import dev.knoir.toolbox.ui.main.InMemoryNavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.NavigationPreferencesBridge
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolboxLoggerTest {

  @Test(expected = CancellationException::class)
  fun runCatchingNonCancellation_rethrowsCancellationException() {
    ToolboxLogger.runCatchingNonCancellation(tag = "TestTag", operation = "cancelTest") {
      throw CancellationException("cancelled")
    }
  }

  @Test
  fun runCatchingNonCancellation_capturesAndRecordsErrors() {
    val repo = InMemoryNavigationPreferencesRepository()
    val previousRepo = NavigationPreferencesBridge.activeRepository
    try {
      NavigationPreferencesBridge.activeRepository = repo
      ErrorLogManager.clearErrorLogs()

      val result = ToolboxLogger.runCatchingNonCancellation(
        tag = "LoggerTest",
        operation = "failingOp",
        recordInErrorLog = true,
      ) {
        throw IllegalStateException("boom")
      }

      assertTrue(result.isFailure)
      val logs = repo.getErrorLogs()
      assertEquals(1, logs.size)
      assertEquals("LoggerTest", logs.first().source)
      assertTrue(logs.first().message.contains("failingOp failed"))
      assertTrue(logs.first().message.contains("boom"))
    } finally {
      NavigationPreferencesBridge.activeRepository = previousRepo
    }
  }
}
