package dev.knoir.toolbox.ui.tools

import android.util.Log
import dev.knoir.toolbox.ui.main.ErrorLogManager
import kotlinx.coroutines.CancellationException

/**
 * Lightweight observability helper that routes warnings/errors to Android [Log] (safely falling
 * back in local JVM unit tests where `android.util.Log` is unmocked), optionally records
 * non-trivial failures in [ErrorLogManager], and guarantees [CancellationException] is never
 * swallowed.
 */
object ToolboxLogger {

  fun w(tag: String, message: String, throwable: Throwable? = null) {
    if (throwable is CancellationException) throw throwable
    try {
      if (throwable != null) {
        Log.w(tag, message, throwable)
      } else {
        Log.w(tag, message)
      }
    } catch (_: Throwable) {
      // android.util.Log is unavailable in local JVM unit tests
    }
  }

  fun e(
    tag: String,
    message: String,
    throwable: Throwable? = null,
    recordInErrorLog: Boolean = false,
  ) {
    if (throwable is CancellationException) throw throwable
    try {
      if (throwable != null) {
        Log.e(tag, message, throwable)
      } else {
        Log.e(tag, message)
      }
    } catch (_: Throwable) {
      // android.util.Log is unavailable in local JVM unit tests
    }
    if (recordInErrorLog) {
      val detail = throwable?.let { "${it::class.java.simpleName}: ${it.message ?: "no message"}" }
      val fullMessage = if (detail != null) "$message ($detail)" else message
      ErrorLogManager.logError(message = fullMessage, source = tag)
    }
  }

  /**
   * Executes [block], rethrowing [CancellationException] immediately and logging any other
   * [Throwable] via [ToolboxLogger.w] (or [ToolboxLogger.e] when [recordInErrorLog] is `true`).
   */
  inline fun <T> runCatchingNonCancellation(
    tag: String,
    operation: String,
    recordInErrorLog: Boolean = false,
    block: () -> T,
  ): Result<T> {
    return try {
      Result.success(block())
    } catch (ce: CancellationException) {
      throw ce
    } catch (t: Throwable) {
      if (recordInErrorLog) {
        e(tag, "$operation failed", t, recordInErrorLog = true)
      } else {
        w(tag, "$operation failed", t)
      }
      Result.failure(t)
    }
  }
}
