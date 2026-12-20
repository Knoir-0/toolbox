package dev.knoir.toolbox.ui.tools

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import dev.knoir.toolbox.R
import dev.knoir.toolbox.ui.main.AppPermission
import dev.knoir.toolbox.ui.main.NavigationPreferencesBridge
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.createStandaloneToolIntent
import dev.knoir.toolbox.ui.main.createTodoQuickActionIntent
import dev.knoir.toolbox.ui.main.createToolShortcutBitmap
import dev.knoir.toolbox.ui.main.resolveShortcutBackgroundColor
import dev.knoir.toolbox.ui.main.resolveShortcutForegroundColor
import java.util.Collections

/**
 * Helper for scheduling exact/window alarms and posting system heads-up notifications
 * when a scheduled [TodoItem] reaches its scheduled date/time.
 */
object TodoNotificationHelper {

  const val CHANNEL_ID = "todo_schedule_channel"
  const val CHANNEL_NAME = "Scheduled To-Do Notes"
  const val TODO_NOTIFICATION_SHORTCUT_ID = "shortcut_notification_todo_list"
  const val ACTION_TODO_SCHEDULE_ALARM = "dev.knoir.toolbox.ACTION_TODO_SCHEDULE_ALARM"
  const val ACTION_TODO_NOTIFICATION_COMPLETE = "dev.knoir.toolbox.ACTION_TODO_NOTIFICATION_COMPLETE"
  const val ACTION_TODO_NOTIFICATION_DISMISS = "dev.knoir.toolbox.ACTION_TODO_NOTIFICATION_DISMISS"
  const val EXTRA_TASK_ID = "extra_todo_task_id"
  const val EXTRA_TASK_TITLE = "extra_todo_task_title"
  const val EXTRA_TASK_CONTENT = "extra_todo_task_content"
  const val EXTRA_SCHEDULED_AT = "extra_todo_scheduled_at"
  const val EXTRA_NOTIFICATION_ID = "extra_todo_notification_id"
  const val ACTION_LABEL_MARK_COMPLETED = "Mark completed"
  const val ACTION_LABEL_RESCHEDULE = "Reschedule"
  const val MAX_SCHEDULED_TASK_ALARMS = 100

  private val scheduledAlarmTaskIds: MutableSet<String> =
    Collections.synchronizedSet(mutableSetOf())

  fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return
      val existing = manager.getNotificationChannel(CHANNEL_ID)
      if (existing == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          CHANNEL_NAME,
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "Notifications for scheduled To-Do tasks and notes"
          enableVibration(true)
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    if (!NavigationPreferencesBridge.isPermissionGranted(AppPermission.POST_NOTIFICATIONS)) {
      return false
    }
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  /**
   * Displays a high-priority heads-up notification with the note's title, contents,
   * and quick "Mark completed" and "Reschedule" action shortcuts.
   */
  fun showTaskNotification(
    context: Context,
    task: TodoItem,
    silentUpdate: Boolean = false,
  ) {
    val contentBody = task.buildNotificationContent()
    val scheduleSummary = task.scheduledAtMillis?.let {
      TodoListEngine.formatScheduleLabel(it, task.scheduledEndMillis)
    }
    showNotification(
      context = context,
      notificationId = task.id.hashCode(),
      title = task.title,
      content = contentBody,
      summaryText = scheduleSummary,
      taskId = task.id,
      scheduledAtMillis = task.scheduledAtMillis,
      silentUpdate = silentUpdate,
    )
  }

  fun dismissTaskNotification(context: Context, taskId: String) {
    try {
      NotificationManagerCompat.from(context).cancel(taskId.hashCode())
    } catch (_: Throwable) {}
  }

  fun createMarkCompletedBroadcastIntent(
    context: Context,
    taskId: String,
    notificationId: Int = taskId.hashCode(),
  ): Intent {
    return Intent(context, TodoAlarmReceiver::class.java).apply {
      action = ACTION_TODO_NOTIFICATION_COMPLETE
      putExtra(EXTRA_TASK_ID, taskId)
      putExtra(EXTRA_NOTIFICATION_ID, notificationId)
    }
  }

  fun createDismissNotificationBroadcastIntent(
    context: Context,
    taskId: String,
    scheduledAtMillis: Long? = null,
    notificationId: Int = taskId.hashCode(),
  ): Intent {
    return Intent(context, TodoAlarmReceiver::class.java).apply {
      action = ACTION_TODO_NOTIFICATION_DISMISS
      putExtra(EXTRA_TASK_ID, taskId)
      putExtra(EXTRA_NOTIFICATION_ID, notificationId)
      if (scheduledAtMillis != null) {
        putExtra(EXTRA_SCHEDULED_AT, scheduledAtMillis)
      }
    }
  }

  fun createRescheduleActivityIntent(
    context: Context,
    taskId: String,
    notificationId: Int = taskId.hashCode(),
  ): Intent {
    return createTodoQuickActionIntent(
      context = context,
      openSchedule = true,
      rescheduleTaskId = taskId,
      dismissNotificationId = notificationId,
    )
  }

  fun handleCompleteFromNotification(
    context: Context?,
    repository: TodoListRepository? = context?.let { SharedPreferencesTodoListRepository(it) },
    taskId: String?,
    notificationId: Int = taskId?.hashCode() ?: 0,
    nowMillis: Long = System.currentTimeMillis(),
  ): TodoHistorySnapshot? {
    if (context != null) {
      runCatching { NotificationManagerCompat.from(context).cancel(notificationId) }
    }
    val cleanTaskId = taskId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return TodoListWidgets.completeTaskFromWidget(
      context = context,
      taskId = cleanTaskId,
      repository = repository,
      nowMillis = nowMillis,
    )
  }

  fun handleDismissFromNotification(
    context: Context?,
    repository: TodoListRepository? = context?.let { SharedPreferencesTodoListRepository(it) },
    taskId: String?,
    scheduledAtMillis: Long? = null,
    notificationId: Int = taskId?.hashCode() ?: 0,
  ): Boolean {
    if (context != null) {
      runCatching { NotificationManagerCompat.from(context).cancel(notificationId) }
    }
    val cleanTaskId = taskId?.trim()?.takeIf { it.isNotEmpty() } ?: return false
    val repo = repository ?: return false
    val currentTasks = repo.loadTasks()
    val updated = TodoListEngine.dismissTaskNotification(
      tasks = currentTasks,
      taskId = cleanTaskId,
      scheduledAtMillis = scheduledAtMillis,
    )
    if (updated == currentTasks) return false
    repo.saveTasks(updated)
    TodoListEngine.notifyExternalRepositoryChanged()
    return true
  }

  fun showNotification(
    context: Context,
    notificationId: Int,
    title: String,
    content: String,
    summaryText: String? = null,
    taskId: String? = null,
    scheduledAtMillis: Long? = null,
    silentUpdate: Boolean = false,
  ) {
    ensureNotificationChannel(context)
    if (!hasNotificationPermission(context)) return

    val launchIntent = createStandaloneToolIntent(context, Tool.TODO_LIST)
    val pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    val contentPendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      launchIntent,
      pendingIntentFlags,
    )

    val backgroundColor = resolveShortcutBackgroundColor(context = context)
    val foregroundColor = resolveShortcutForegroundColor(backgroundColor)
    val todoIconBitmap = try {
      createToolShortcutBitmap(
        imageVector = Tool.TODO_LIST.icon,
        backgroundColor = backgroundColor,
        foregroundColor = foregroundColor,
      )
    } catch (_: Exception) {
      null
    }

    val bigTextStyle = NotificationCompat.BigTextStyle()
      .setBigContentTitle(title)
      .bigText(content)
    if (!summaryText.isNullOrBlank()) {
      bigTextStyle.setSummaryText(summaryText)
    }

    val builder = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_todo_list)
      .setColor(backgroundColor.toArgb())
      .setContentTitle(title)
      .setContentText(content)
      .setStyle(bigTextStyle)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setOnlyAlertOnce(true)
      .setAutoCancel(true)
      .setContentIntent(contentPendingIntent)

    if (silentUpdate) {
      builder.setSilent(true)
    } else {
      builder.setDefaults(NotificationCompat.DEFAULT_ALL)
    }

    if (!summaryText.isNullOrBlank()) {
      builder.setSubText(summaryText)
    }

    if (!taskId.isNullOrBlank()) {
      val completeIntent = createMarkCompletedBroadcastIntent(
        context = context,
        taskId = taskId,
        notificationId = notificationId,
      )
      val completePendingIntent = PendingIntent.getBroadcast(
        context,
        (notificationId * 31) xor 1,
        completeIntent,
        pendingIntentFlags,
      )
      builder.addAction(
        NotificationCompat.Action.Builder(
          R.drawable.ic_todo_widget_circle_checked,
          ACTION_LABEL_MARK_COMPLETED,
          completePendingIntent,
        ).build()
      )

      val rescheduleIntent = createRescheduleActivityIntent(
        context = context,
        taskId = taskId,
        notificationId = notificationId,
      )
      val reschedulePendingIntent = PendingIntent.getActivity(
        context,
        (notificationId * 31) xor 2,
        rescheduleIntent,
        pendingIntentFlags,
      )
      builder.addAction(
        NotificationCompat.Action.Builder(
          R.drawable.ic_todo_widget_schedule,
          ACTION_LABEL_RESCHEDULE,
          reschedulePendingIntent,
        ).build()
      )

      val dismissIntent = createDismissNotificationBroadcastIntent(
        context = context,
        taskId = taskId,
        scheduledAtMillis = scheduledAtMillis,
        notificationId = notificationId,
      )
      val dismissPendingIntent = PendingIntent.getBroadcast(
        context,
        (notificationId * 31) xor 3,
        dismissIntent,
        pendingIntentFlags,
      )
      builder.setDeleteIntent(dismissPendingIntent)
    }

    if (todoIconBitmap != null) {
      builder.setLargeIcon(todoIconBitmap)
      try {
        val todoIconCompat = IconCompat.createWithAdaptiveBitmap(todoIconBitmap)
        val senderPerson = Person.Builder()
          .setName(title)
          .setKey("todo_task_$notificationId")
          .setIcon(todoIconCompat)
          .build()
        val shortcutInfo = ShortcutInfoCompat.Builder(context, TODO_NOTIFICATION_SHORTCUT_ID)
          .setShortLabel(Tool.TODO_LIST.title)
          .setLongLabel(Tool.TODO_LIST.title)
          .setIcon(todoIconCompat)
          .setIntent(launchIntent)
          .setPerson(senderPerson)
          .setLongLived(true)
          .build()
        ShortcutManagerCompat.pushDynamicShortcut(context, shortcutInfo)
        val messagingStyle = NotificationCompat.MessagingStyle(senderPerson)
          .setGroupConversation(false)
          .addMessage(content, System.currentTimeMillis(), senderPerson)
        builder
          .setStyle(messagingStyle)
          .setShortcutInfo(shortcutInfo)
      } catch (_: Exception) {
        // Fallback to BigTextStyle + LargeIcon if ShortcutManager is unavailable
      }
    }

    val notification = builder.build()

    try {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
      NavigationPreferencesBridge.activeRepository?.recordPermissionUsage(
        AppPermission.POST_NOTIFICATIONS,
        Tool.TODO_LIST,
      )
    } catch (_: SecurityException) {
      // Permission might have been revoked
    }
  }

  /**
   * Schedules an alarm via [AlarmManager] for a single scheduled [TodoItem].
   */
  fun scheduleTaskAlarm(context: Context, task: TodoItem) {
    val scheduledAt = task.scheduledAtMillis ?: return
    if (task.notifiedAtScheduleMillis == scheduledAt) return

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, TodoAlarmReceiver::class.java).apply {
      action = ACTION_TODO_SCHEDULE_ALARM
      putExtra(EXTRA_TASK_ID, task.id)
      putExtra(EXTRA_TASK_TITLE, task.title)
      putExtra(EXTRA_TASK_CONTENT, task.buildNotificationContent())
      putExtra(EXTRA_SCHEDULED_AT, scheduledAt)
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      task.id.hashCode(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val triggerAt = maxOf(System.currentTimeMillis() + 500L, scheduledAt)
    val scheduledOk = try {
      val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        alarmManager.canScheduleExactAlarms()
      } else {
        true
      }
      if (canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
      } else {
        alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
      }
      true
    } catch (_: SecurityException) {
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
          alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
          alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
        true
      } catch (_: Throwable) {
        false
      }
    } catch (_: Throwable) {
      false
    }
    if (scheduledOk) {
      scheduledAlarmTaskIds.add(task.id)
    }
  }

  /**
   * Cancels any scheduled alarm for [taskId] and optionally dismisses any active status-bar notification.
   */
  fun cancelTaskAlarm(context: Context, taskId: String, dismissActiveNotification: Boolean = true) {
    scheduledAlarmTaskIds.remove(taskId)
    if (dismissActiveNotification) {
      try {
        NotificationManagerCompat.from(context).cancel(taskId.hashCode())
      } catch (_: Throwable) {}
    }
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, TodoAlarmReceiver::class.java).apply {
      action = ACTION_TODO_SCHEDULE_ALARM
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      taskId.hashCode(),
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pendingIntent != null) {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  /**
   * Synchronizes alarms for the current active task list (capped to the soonest [MAX_SCHEDULED_TASK_ALARMS]
   * upcoming tasks to stay well below Android's 500-alarm per-UID limit), cancelling alarms for any tasks
   * that were deleted, completed, unscheduled, deferred, or already notified.
   */
  fun syncTaskAlarms(context: Context, tasks: List<TodoItem>) {
    ensureNotificationChannel(context)
    val activeTaskIds = tasks.map { it.id }.toSet()
    val removedTaskIds = synchronized(scheduledAlarmTaskIds) {
      scheduledAlarmTaskIds.toSet() - activeTaskIds
    }
    removedTaskIds.forEach { taskId ->
      cancelTaskAlarm(context, taskId, dismissActiveNotification = true)
    }
    val soonestEligible = tasks
      .filter {
        it.scheduledAtMillis != null &&
          it.notifiedAtScheduleMillis != it.scheduledAtMillis &&
          it.dismissedNotificationAtScheduleMillis != it.scheduledAtMillis
      }
      .sortedBy { it.scheduledAtMillis }
      .take(MAX_SCHEDULED_TASK_ALARMS)
    val soonestIds = soonestEligible.map { it.id }.toSet()
    val currentlyTrackedIds = synchronized(scheduledAlarmTaskIds) { scheduledAlarmTaskIds.toSet() }
    tasks.forEach { task ->
      if (
        task.id !in soonestIds && (
          task.id in currentlyTrackedIds ||
            task.scheduledAtMillis == null ||
            task.notifiedAtScheduleMillis == task.scheduledAtMillis ||
            task.dismissedNotificationAtScheduleMillis == task.scheduledAtMillis
          )
      ) {
        cancelTaskAlarm(context, task.id, dismissActiveNotification = false)
      }
    }
    soonestEligible.forEach { task ->
      scheduleTaskAlarm(context, task)
    }
  }

  /**
   * Reconciles both pending alarms and active status-bar notifications when the task list
   * transitions from [previousTasks] to [currentTasks]:
   * - Cancels pending alarms without disturbing unrelated active notifications.
   * - Dismisses active notifications only for tasks that were completed, deleted, unscheduled,
   *   rescheduled/recurred to a different timestamp, explicitly dismissed, or reverted.
   * - Silently refreshes active notifications whose title/notes/subtasks were edited or restored.
   * - Schedules upcoming alarms for eligible tasks.
   */
  fun syncTaskNotificationsAndAlarms(
    context: Context,
    previousTasks: List<TodoItem>,
    currentTasks: List<TodoItem>,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    TodoListEngine.getTaskIdsToCancelAlarms(previousTasks, currentTasks).forEach { id ->
      cancelTaskAlarm(context, id, dismissActiveNotification = false)
    }
    TodoListEngine.getTaskIdsToDismissNotifications(previousTasks, currentTasks, nowMillis).forEach { id ->
      dismissTaskNotification(context, id)
    }
    TodoListEngine.getTasksToRefreshNotifications(previousTasks, currentTasks, nowMillis).forEach { task ->
      showTaskNotification(context, task, silentUpdate = true)
    }
    syncTaskAlarms(context, currentTasks)
  }
}

/**
 * BroadcastReceiver that fires when a scheduled [TodoItem] alarm reaches its date/time,
 * or reschedules pending alarms on device boot, time/timezone change, or app update.
 */
class TodoAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    val repo = SharedPreferencesTodoListRepository(context)

    if (
      action == Intent.ACTION_BOOT_COMPLETED ||
      action == Intent.ACTION_TIME_CHANGED ||
      action == Intent.ACTION_TIMEZONE_CHANGED ||
      action == Intent.ACTION_MY_PACKAGE_REPLACED
    ) {
      val tasks = repo.loadTasks()
      TodoNotificationHelper.syncTaskAlarms(context, tasks)
      TodoListWidgets.updateAllWidgets(context)
      CalendarWidgets.updateAllWidgets(context)
      if (action == Intent.ACTION_BOOT_COMPLETED) {
        NavigationPreferencesBridge.activeRepository?.recordPermissionUsage(
          AppPermission.RECEIVE_BOOT_COMPLETED,
          Tool.TODO_LIST,
        )
      }
      return
    }

    if (action == TodoNotificationHelper.ACTION_TODO_NOTIFICATION_COMPLETE) {
      val taskId = intent.getStringExtra(TodoNotificationHelper.EXTRA_TASK_ID)
      val notificationId = intent.getIntExtra(
        TodoNotificationHelper.EXTRA_NOTIFICATION_ID,
        taskId?.hashCode() ?: 0,
      )
      TodoNotificationHelper.handleCompleteFromNotification(
        context = context,
        repository = repo,
        taskId = taskId,
        notificationId = notificationId,
      )
      return
    }

    if (action == TodoNotificationHelper.ACTION_TODO_NOTIFICATION_DISMISS) {
      val taskId = intent.getStringExtra(TodoNotificationHelper.EXTRA_TASK_ID)
      val scheduledAt = intent.getLongExtra(TodoNotificationHelper.EXTRA_SCHEDULED_AT, -1L)
        .takeIf { it > 0L }
      val notificationId = intent.getIntExtra(
        TodoNotificationHelper.EXTRA_NOTIFICATION_ID,
        taskId?.hashCode() ?: 0,
      )
      TodoNotificationHelper.handleDismissFromNotification(
        context = context,
        repository = repo,
        taskId = taskId,
        scheduledAtMillis = scheduledAt,
        notificationId = notificationId,
      )
      return
    }

    if (action == TodoNotificationHelper.ACTION_TODO_SCHEDULE_ALARM) {
      val taskId = intent.getStringExtra(TodoNotificationHelper.EXTRA_TASK_ID)
      val intentScheduledAt = intent.getLongExtra(TodoNotificationHelper.EXTRA_SCHEDULED_AT, -1L)
        .takeIf { it > 0L }
      val taskToNotify = TodoListEngine.consumeScheduledAlarm(
        repository = repo,
        taskId = taskId,
        scheduledAtMillis = intentScheduledAt,
      )
      if (taskToNotify != null) {
        TodoNotificationHelper.showTaskNotification(context, taskToNotify)
        TodoNotificationHelper.syncTaskAlarms(context, repo.loadTasks())
        TodoListWidgets.updateAllWidgets(context)
        CalendarWidgets.updateAllWidgets(context)
        TodoListEngine.notifyExternalRepositoryChanged()
      }
    }
  }
}
