package com.example.toolbox.ui.tools

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.toolbox.R
import com.example.toolbox.ui.main.AppPermission
import com.example.toolbox.ui.main.NavigationPreferencesBridge
import com.example.toolbox.ui.main.Tool
import com.example.toolbox.ui.main.createStandaloneToolIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Snapshot of an active long-running background task tracked by [BackgroundProcessManager].
 */
data class BackgroundTaskState(
  val id: String,
  val tool: Tool,
  val title: String,
  val detail: String = "",
  val progress: Int = 0,
  val maxProgress: Int = 0,
  val startedAtMs: Long = System.currentTimeMillis(),
  val cancellable: Boolean = false,
) {
  val isDeterminate: Boolean
    get() = maxProgress > 0

  val progressPercent: Int?
    get() = if (maxProgress > 0) {
      ((progress.coerceIn(0, maxProgress) * 100L) / maxProgress).toInt().coerceIn(0, 100)
    } else {
      null
    }
}

/**
 * Formatted notification representation derived from the list of currently active
 * [BackgroundTaskState] items. Kept pure-Kotlin for straightforward unit testing.
 */
data class BackgroundNotificationSummary(
  val title: String,
  val contentText: String,
  val detailLines: List<String>,
  val primaryTool: Tool,
  val progress: Int,
  val maxProgress: Int,
  val indeterminate: Boolean,
  val hasCancellableTasks: Boolean,
  val taskCount: Int,
)

/**
 * Handle passed to [BackgroundProcessManager.runTask] blocks for reporting live progress updates.
 */
class BackgroundTaskHandle internal constructor(
  private val context: Context?,
  private val taskId: String,
) {
  fun update(
    detail: String? = null,
    progress: Int? = null,
    maxProgress: Int? = null,
    title: String? = null,
  ) {
    BackgroundProcessManager.updateTask(
      context = context,
      taskId = taskId,
      title = title,
      detail = detail,
      progress = progress,
      maxProgress = maxProgress,
    )
  }
}

/**
 * Coordinates all heavy, long-running background processes across Toolbox (Gallery smart indexing,
 * Music library & lyrics indexing, Whisper transcription, File Converter, Video/Audio export, and
 * Archive compression/extraction).
 *
 * When notification permission is granted, keeps [BackgroundProcessForegroundService] active with
 * an ongoing progress notification (`FOREGROUND_SERVICE_TYPE_DATA_SYNC`) so Android does not freeze
 * or kill the process while the app is in the background. When notification permission is not
 * granted, tasks still execute normally without starting the foreground service.
 */
object BackgroundProcessManager {
  const val CHANNEL_ID = "toolbox_background_processing_channel"
  const val NOTIFICATION_ID = 7430
  private const val PROGRESS_UPDATE_THROTTLE_MS = 400L

  private val lock = Any()
  private val tasks = LinkedHashMap<String, BackgroundTaskState>()
  private val cancelCallbacks = LinkedHashMap<String, () -> Unit>()
  private val _activeTasks = MutableStateFlow<List<BackgroundTaskState>>(emptyList())
  val activeTasks: StateFlow<List<BackgroundTaskState>> = _activeTasks.asStateFlow()

  @Volatile
  internal var isServiceRunning: Boolean = false

  @Volatile
  private var lastNotificationPostMs: Long = 0L

  @Volatile
  private var lastNotificationTitle: String? = null

  /**
   * Returns `true` when Toolbox is allowed to post notifications (both the in-app
   * [AppPermission.POST_NOTIFICATIONS] privacy toggle and Android 13+ runtime permission).
   */
  fun hasNotificationPermission(context: Context?): Boolean {
    if (context == null) return false
    if (!NavigationPreferencesBridge.isPermissionGranted(AppPermission.POST_NOTIFICATIONS)) {
      return false
    }
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
          context,
          Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    }.getOrDefault(false)
  }

  /**
   * Ensures the low-importance ongoing notification channel exists on Android 8+.
   */
  fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    runCatching {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "Background Processing",
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = "Ongoing progress for gallery indexing, music indexing, media exports, and conversions"
          setShowBadge(false)
          enableVibration(false)
          setSound(null, null)
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  /**
   * Registers or replaces an active background task and promotes the process via
   * [BackgroundProcessForegroundService] when notification permission is granted.
   */
  fun startTask(
    context: Context?,
    taskId: String,
    tool: Tool,
    title: String,
    detail: String = "",
    progress: Int = 0,
    maxProgress: Int = 0,
    onCancel: (() -> Unit)? = null,
  ) {
    val snapshot: List<BackgroundTaskState>
    val wasEmpty: Boolean
    synchronized(lock) {
      wasEmpty = tasks.isEmpty()
      tasks[taskId] = BackgroundTaskState(
        id = taskId,
        tool = tool,
        title = title,
        detail = detail,
        progress = progress,
        maxProgress = maxProgress,
        startedAtMs = tasks[taskId]?.startedAtMs ?: System.currentTimeMillis(),
        cancellable = onCancel != null,
      )
      if (onCancel != null) {
        cancelCallbacks[taskId] = onCancel
      } else {
        cancelCallbacks.remove(taskId)
      }
      snapshot = tasks.values.toList()
    }
    _activeTasks.value = snapshot

    val appCtx = context?.applicationContext ?: context
    if (appCtx != null && hasNotificationPermission(appCtx)) {
      ensureNotificationChannel(appCtx)
      runCatching {
        NavigationPreferencesBridge.activeRepository?.recordPermissionUsage(
          AppPermission.POST_NOTIFICATIONS,
          tool,
        )
      }
      syncForegroundService(appCtx, snapshot, forceImmediate = wasEmpty || !isServiceRunning)
    }
  }

  /**
   * Updates an active background task's progress or status text, throttling notification redraws
   * to avoid Android's per-app notification rate limits.
   */
  fun updateTask(
    context: Context?,
    taskId: String,
    title: String? = null,
    detail: String? = null,
    progress: Int? = null,
    maxProgress: Int? = null,
  ) {
    val snapshot: List<BackgroundTaskState>
    val titleChanged: Boolean
    synchronized(lock) {
      val current = tasks[taskId] ?: return
      val updatedTitle = title ?: current.title
      titleChanged = updatedTitle != current.title
      tasks[taskId] = current.copy(
        title = updatedTitle,
        detail = detail ?: current.detail,
        progress = progress ?: current.progress,
        maxProgress = maxProgress ?: current.maxProgress,
      )
      snapshot = tasks.values.toList()
    }
    _activeTasks.value = snapshot

    val appCtx = context?.applicationContext ?: context
    if (appCtx != null && hasNotificationPermission(appCtx)) {
      syncForegroundService(appCtx, snapshot, forceImmediate = titleChanged || !isServiceRunning)
    }
  }

  /**
   * Marks [taskId] as finished and removes it. Stops [BackgroundProcessForegroundService]
   * once no active tasks remain.
   */
  fun finishTask(context: Context?, taskId: String) {
    val snapshot: List<BackgroundTaskState>
    synchronized(lock) {
      if (tasks.remove(taskId) == null) return
      cancelCallbacks.remove(taskId)
      snapshot = tasks.values.toList()
    }
    _activeTasks.value = snapshot

    val appCtx = context?.applicationContext ?: context ?: return
    if (snapshot.isEmpty()) {
      stopForegroundService(appCtx)
    } else if (hasNotificationPermission(appCtx)) {
      syncForegroundService(appCtx, snapshot, forceImmediate = true)
    }
  }

  /**
   * Cancels a specific task by invoking its registered cancellation callback.
   */
  fun cancelTask(taskId: String): Boolean {
    val callback = synchronized(lock) { cancelCallbacks[taskId] } ?: return false
    runCatching { callback() }
    return true
  }

  /**
   * Invokes cancellation callbacks for all currently active tasks, immediately clears the tracked
   * task list, and stops the foreground service / dismisses the notification when [context] is
   * provided so the user always gets instant cancellation feedback.
   */
  fun cancelAllTasks(context: Context? = null): Int {
    val callbacks: List<() -> Unit>
    val cancelledCount: Int
    synchronized(lock) {
      cancelledCount = tasks.size
      callbacks = cancelCallbacks.values.toList()
      tasks.clear()
      cancelCallbacks.clear()
    }
    _activeTasks.value = emptyList()
    callbacks.forEach { cb -> runCatching { cb() } }
    val appCtx = context?.applicationContext ?: context
    if (appCtx != null) {
      stopForegroundService(appCtx)
    }
    return cancelledCount
  }

  /**
   * Invokes cancellation callbacks for all currently active cancellable tasks.
   */
  fun cancelAllCancellableTasks(): Int {
    val callbacks = synchronized(lock) { cancelCallbacks.values.toList() }
    callbacks.forEach { cb -> runCatching { cb() } }
    return callbacks.size
  }

  /**
   * Convenience wrapper that tracks [block] as an active background task, provides a
   * [BackgroundTaskHandle] for live progress updates, and guarantees [finishTask] runs in `finally`.
   */
  suspend fun <T> runTask(
    context: Context?,
    taskId: String,
    tool: Tool,
    title: String,
    detail: String = "",
    progress: Int = 0,
    maxProgress: Int = 0,
    onCancel: (() -> Unit)? = null,
    block: suspend (BackgroundTaskHandle) -> T,
  ): T {
    startTask(
      context = context,
      taskId = taskId,
      tool = tool,
      title = title,
      detail = detail,
      progress = progress,
      maxProgress = maxProgress,
      onCancel = onCancel,
    )
    val handle = BackgroundTaskHandle(context = context, taskId = taskId)
    return try {
      block(handle)
    } finally {
      finishTask(context = context, taskId = taskId)
    }
  }

  /**
   * Builds a human-readable notification summary from [activeList].
   */
  fun buildNotificationSummary(activeList: List<BackgroundTaskState>): BackgroundNotificationSummary? {
    if (activeList.isEmpty()) return null
    if (activeList.size == 1) {
      val task = activeList.first()
      val pct = task.progressPercent
      val contentText = when {
        task.detail.isNotBlank() && pct != null && !task.detail.contains("%") ->
          "${task.detail} ($pct%)"
        task.detail.isNotBlank() -> task.detail
        pct != null -> "$pct% complete"
        else -> "Processing in background..."
      }
      return BackgroundNotificationSummary(
        title = task.title,
        contentText = contentText,
        detailLines = listOf(contentText),
        primaryTool = task.tool,
        progress = if (task.isDeterminate) task.progress.coerceIn(0, task.maxProgress) else 0,
        maxProgress = if (task.isDeterminate) task.maxProgress else 0,
        indeterminate = !task.isDeterminate,
        hasCancellableTasks = task.cancellable,
        taskCount = 1,
      )
    }

    val lines = activeList.map { task ->
      val pct = task.progressPercent
      when {
        task.detail.isNotBlank() && pct != null && !task.detail.contains("%") ->
          "${task.title}: ${task.detail} ($pct%)"
        task.detail.isNotBlank() -> "${task.title}: ${task.detail}"
        pct != null -> "${task.title} ($pct%)"
        else -> task.title
      }
    }
    val determinatePercents = activeList.mapNotNull { it.progressPercent }
    val allDeterminate = determinatePercents.size == activeList.size
    val avgPercent = if (allDeterminate && determinatePercents.isNotEmpty()) {
      determinatePercents.sum() / determinatePercents.size
    } else {
      0
    }
    val summaryText = activeList.joinToString(" • ") { it.title }
    return BackgroundNotificationSummary(
      title = "${activeList.size} background tasks running",
      contentText = summaryText,
      detailLines = lines,
      primaryTool = activeList.first().tool,
      progress = if (allDeterminate) avgPercent else 0,
      maxProgress = if (allDeterminate) 100 else 0,
      indeterminate = !allDeterminate,
      hasCancellableTasks = activeList.any { it.cancellable },
      taskCount = activeList.size,
    )
  }

  /**
   * Builds the ongoing [Notification] representing current [activeList] (or a brief fallback
   * notification if [activeList] already emptied before `onStartCommand` executed).
   */
  internal fun buildNotification(
    context: Context,
    activeList: List<BackgroundTaskState> = _activeTasks.value,
  ): Notification {
    ensureNotificationChannel(context)
    val summary = buildNotificationSummary(activeList)
    val primaryTool = summary?.primaryTool ?: Tool.GALLERY

    val openIntent = createStandaloneToolIntent(context, primaryTool)
    val openPendingIntent = PendingIntent.getActivity(
      context,
      REQUEST_CODE_OPEN,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val builder = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_monochrome)
      .setContentTitle(summary?.title ?: "Toolbox Background Processing")
      .setContentText(summary?.contentText ?: "Finishing background work...")
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setCategory(NotificationCompat.CATEGORY_PROGRESS)
      .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
      .setContentIntent(openPendingIntent)

    if (summary != null) {
      if (summary.indeterminate) {
        builder.setProgress(0, 0, true)
      } else {
        builder.setProgress(summary.maxProgress, summary.progress, false)
      }
      if (summary.taskCount > 1) {
        val inbox = NotificationCompat.InboxStyle()
          .setBigContentTitle(summary.title)
        summary.detailLines.take(5).forEach { line -> inbox.addLine(line) }
        builder.setStyle(inbox)
      }
      val cancelIntent = Intent(context, BackgroundProcessForegroundService::class.java).apply {
        action = BackgroundProcessForegroundService.ACTION_CANCEL_TASKS
      }
      val cancelPendingIntent = PendingIntent.getService(
        context,
        REQUEST_CODE_CANCEL,
        cancelIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      builder.addAction(
        0,
        if (summary.taskCount > 1) "Cancel All" else "Cancel",
        cancelPendingIntent,
      )
    } else {
      builder.setProgress(0, 0, true)
    }

    return builder.build()
  }

  private fun syncForegroundService(
    context: Context,
    snapshot: List<BackgroundTaskState>,
    forceImmediate: Boolean,
  ) {
    if (snapshot.isEmpty()) {
      stopForegroundService(context)
      return
    }
    val now = System.currentTimeMillis()
    val currentTitle = buildNotificationSummary(snapshot)?.title
    if (!forceImmediate &&
      isServiceRunning &&
      currentTitle == lastNotificationTitle &&
      (now - lastNotificationPostMs) < PROGRESS_UPDATE_THROTTLE_MS
    ) {
      return
    }
    lastNotificationPostMs = now
    lastNotificationTitle = currentTitle

    if (isServiceRunning) {
      runCatching {
        NotificationManagerCompat.from(context).notify(
          NOTIFICATION_ID,
          buildNotification(context, snapshot),
        )
      }
    } else {
      startForegroundService(context)
    }
  }

  private fun startForegroundService(context: Context) {
    val intent = Intent(context, BackgroundProcessForegroundService::class.java).apply {
      action = BackgroundProcessForegroundService.ACTION_SYNC_NOTIFICATION
    }
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }
  }

  private fun stopForegroundService(context: Context) {
    lastNotificationPostMs = 0L
    lastNotificationTitle = null
    runCatching {
      context.stopService(Intent(context, BackgroundProcessForegroundService::class.java))
    }
    runCatching {
      NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
  }

  /**
   * Clears all in-memory state. Intended for unit tests.
   */
  internal fun resetForTesting() {
    synchronized(lock) {
      tasks.clear()
      cancelCallbacks.clear()
    }
    isServiceRunning = false
    lastNotificationPostMs = 0L
    lastNotificationTitle = null
    _activeTasks.value = emptyList()
  }

  private const val REQUEST_CODE_OPEN = 7431
  private const val REQUEST_CODE_CANCEL = 7432
}

/**
 * Foreground service (`foregroundServiceType="dataSync"`) that keeps Toolbox's process alive in
 * the background with an ongoing progress notification while heavy tasks (gallery indexing, music
 * library/lyrics indexing, file conversions, media exports, archive operations) are running.
 */
class BackgroundProcessForegroundService : Service() {

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_CANCEL_TASKS) {
      BackgroundProcessManager.cancelAllTasks(this)
      stopForegroundCompat()
      BackgroundProcessManager.isServiceRunning = false
      stopSelf()
      return START_NOT_STICKY
    }

    val active = BackgroundProcessManager.activeTasks.value
    val notification = BackgroundProcessManager.buildNotification(this, active)
    val promoted = runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        startForeground(
          BackgroundProcessManager.NOTIFICATION_ID,
          notification,
          ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
      } else {
        startForeground(BackgroundProcessManager.NOTIFICATION_ID, notification)
      }
      true
    }.getOrDefault(false)

    if (!promoted || active.isEmpty()) {
      stopForegroundCompat()
      BackgroundProcessManager.isServiceRunning = false
      stopSelf()
      return START_NOT_STICKY
    }

    BackgroundProcessManager.isServiceRunning = true
    return START_NOT_STICKY
  }

  override fun onTimeout(startId: Int, fgsType: Int) {
    // Android 15+ (API 35+) dataSync foreground service timeout callback — stop cleanly
    // so the system does not throw RemoteServiceException.
    stopForegroundCompat()
    BackgroundProcessManager.isServiceRunning = false
    stopSelf()
  }

  override fun onDestroy() {
    BackgroundProcessManager.isServiceRunning = false
    super.onDestroy()
  }

  private fun stopForegroundCompat() {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        stopForeground(STOP_FOREGROUND_REMOVE)
      } else {
        @Suppress("DEPRECATION")
        stopForeground(true)
      }
    }
  }

  companion object {
    const val ACTION_SYNC_NOTIFICATION = "com.example.toolbox.background.ACTION_SYNC_NOTIFICATION"
    const val ACTION_CANCEL_TASKS = "com.example.toolbox.background.ACTION_CANCEL_TASKS"
  }
}
