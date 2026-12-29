package dev.knoir.toolbox.ui.tools

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import dev.knoir.toolbox.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.R
import dev.knoir.toolbox.ui.main.BackgroundTexture
import dev.knoir.toolbox.ui.main.DEFAULT_ACCENT_COLOR_AUTO
import dev.knoir.toolbox.ui.main.DEFAULT_MUSIC_PLAYER_COLOR_OPTION
import dev.knoir.toolbox.ui.main.DEFAULT_MUSIC_PLAYER_THEME_ENABLED
import dev.knoir.toolbox.ui.main.DEFAULT_THEME_COLOR_SYSTEM
import dev.knoir.toolbox.ui.main.InMemoryNavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.NAVIGATION_PREFERENCES_NAME
import dev.knoir.toolbox.ui.main.NavigationPreferencesBridge
import dev.knoir.toolbox.ui.main.PREF_KEY_ACCENT_COLOR
import dev.knoir.toolbox.ui.main.PREF_KEY_MUSIC_PLAYER_COLOR_OPTION
import dev.knoir.toolbox.ui.main.PREF_KEY_MUSIC_PLAYER_THEME_ENABLED
import dev.knoir.toolbox.ui.main.PREF_KEY_THEME_COLOR
import dev.knoir.toolbox.ui.main.PREF_KEY_THEME_MODE
import dev.knoir.toolbox.ui.main.ThemeMode
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.createStandaloneToolIntent
import dev.knoir.toolbox.ui.main.createTodoQuickActionIntent
import dev.knoir.toolbox.ui.main.rememberNavigationPreferencesRepository
import dev.knoir.toolbox.ui.theme.Button
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.TextButton
import dev.knoir.toolbox.ui.theme.ToolboxTheme
import dev.knoir.toolbox.ui.theme.drawWidgetBackgroundTextureOverlay
import dev.knoir.toolbox.ui.theme.isMusicPlayerAccentColorSetting
import dev.knoir.toolbox.ui.theme.isMusicPlayerThemeColorSetting
import dev.knoir.toolbox.ui.theme.isStarsSignThemeColorSetting
import dev.knoir.toolbox.ui.theme.resolveToolboxColorScheme
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Filter option chosen when placing or reconfiguring a To-Do Home Screen AppWidget:
 * - [TASKS]: Display tasks matching the main To-Do Tasks view (unscheduled + due scheduled tasks)
 * - [SCHEDULED]: Display all scheduled tasks
 * - [UNSCHEDULED]: Display all unscheduled tasks
 */
enum class TodoWidgetFilterMode(
  val storageValue: String,
  val displayTitle: String,
) {
  TASKS("tasks", "Tasks"),
  SCHEDULED("scheduled", "Scheduled"),
  UNSCHEDULED("unscheduled", "Unscheduled"),
  ;

  companion object {
    fun fromStorageValue(raw: String?): TodoWidgetFilterMode {
      if (raw.isNullOrBlank()) return TASKS
      val normalized = raw.trim()
      if (normalized.equals("all", ignoreCase = true)) return TASKS
      return entries.firstOrNull { it.storageValue.equals(normalized, ignoreCase = true) }
        ?: entries.firstOrNull { it.name.equals(normalized, ignoreCase = true) }
        ?: TASKS
    }
  }
}

/**
 * Per-widget configuration persisted for a [TodoListWidgetProvider] instance.
 */
@Immutable
data class TodoWidgetConfig(
  val filterMode: TodoWidgetFilterMode = TodoWidgetFilterMode.TASKS,
) {
  val headerTitle: String
    get() = when (filterMode) {
      TodoWidgetFilterMode.TASKS -> "To Do"
      TodoWidgetFilterMode.SCHEDULED -> "Scheduled"
      TodoWidgetFilterMode.UNSCHEDULED -> "Unscheduled"
    }

  val emptyStateTitle: String
    get() = when (filterMode) {
      TodoWidgetFilterMode.TASKS -> "All caught up!"
      TodoWidgetFilterMode.SCHEDULED -> "No scheduled tasks"
      TodoWidgetFilterMode.UNSCHEDULED -> "No unscheduled tasks"
    }

  val emptyStateSubtitle: String
    get() = when (filterMode) {
      TodoWidgetFilterMode.TASKS -> "Tap + to add a task or schedule to view reminders"
      TodoWidgetFilterMode.SCHEDULED -> "Tap schedule to set a reminder"
      TodoWidgetFilterMode.UNSCHEDULED -> "Tap + to add an unscheduled task"
    }

  fun filterTasks(
    tasks: List<TodoItem>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<TodoItem> = when (filterMode) {
    TodoWidgetFilterMode.TASKS -> TodoListEngine.getMainViewTasks(tasks, nowMillis)
    TodoWidgetFilterMode.SCHEDULED -> TodoListEngine.getScheduledViewTasks(tasks)
    TodoWidgetFilterMode.UNSCHEDULED -> tasks.filter { !it.isScheduled }
  }

  fun toJson(): JSONObject = JSONObject().apply {
    put("filterMode", filterMode.storageValue)
  }

  companion object {
    fun fromJson(json: JSONObject?): TodoWidgetConfig {
      if (json == null) return TodoWidgetConfig()
      val mode = TodoWidgetFilterMode.fromStorageValue(json.optString("filterMode", "tasks"))
      return TodoWidgetConfig(filterMode = mode)
    }
  }
}

/**
 * Snapshot of the task list, undo/redo availability, filter config, and theme palette rendered by
 * the To-Do Home Screen AppWidget ([TodoListWidgetProvider]).
 */
@Immutable
data class TodoWidgetState(
  val config: TodoWidgetConfig = TodoWidgetConfig(),
  val visibleTasks: List<TodoItem>,
  val totalVisibleCount: Int,
  val completedTodayCount: Int,
  val headerTitle: String = config.headerTitle,
  val headerSubtitle: String,
  val emptyStateTitle: String = config.emptyStateTitle,
  val emptyStateSubtitle: String = config.emptyStateSubtitle,
  val canUndo: Boolean,
  val canRedo: Boolean,
  val undoStack: List<TodoHistorySnapshot> = emptyList(),
  val redoStack: List<TodoHistorySnapshot> = emptyList(),
  val palette: ToolboxWidgetPalette,
  val hexagonIconButtons: Boolean = palette.hexagonIconButtons,
)

/**
 * Central state resolver, RemoteViews builder, and action handler for the To-Do List Home Screen
 * AppWidget ([TodoListWidgetProvider]):
 * - Displays the scrollable To-Do task list (Tasks, Scheduled, or Unscheduled)
 * - Resizable horizontally and vertically within reasonable bounds
 * - No drag handle or reordering controls in the widget
 * - Keeps the check circle on each task item to complete tasks directly from the home screen
 * - Features Undo and Redo action buttons at the top-right of the widget header (with no undo popup)
 * - Features two floating circular FABs at the bottom-right: one for Plus (`+`) and one for
 *   Schedule, opening the To-Do tool directly with the "Add a task..." input focused or the
 *   schedule view opened
 */
object TodoListWidgets {

  const val ACTION_WIDGET_REFRESH = "dev.knoir.toolbox.todo.ACTION_WIDGET_REFRESH"
  const val ACTION_WIDGET_ITEM_CLICK = "dev.knoir.toolbox.todo.ACTION_WIDGET_ITEM_CLICK"
  const val ACTION_WIDGET_COMPLETE_TASK = "dev.knoir.toolbox.todo.ACTION_WIDGET_COMPLETE_TASK"
  const val ACTION_WIDGET_UNDO = "dev.knoir.toolbox.todo.ACTION_WIDGET_UNDO"
  const val ACTION_WIDGET_REDO = "dev.knoir.toolbox.todo.ACTION_WIDGET_REDO"
  const val ACTION_WIDGET_UNDO_COMPLETE = "dev.knoir.toolbox.todo.ACTION_WIDGET_UNDO_COMPLETE"
  const val ACTION_WIDGET_OPEN_TODO_ADD_TASK = "dev.knoir.toolbox.todo.ACTION_WIDGET_OPEN_TODO_ADD_TASK"
  const val ACTION_WIDGET_OPEN_TODO_SCHEDULE = "dev.knoir.toolbox.todo.ACTION_WIDGET_OPEN_TODO_SCHEDULE"

  const val EXTRA_TASK_ID = "extra_todo_widget_task_id"
  const val EXTRA_ITEM_CLICK_ACTION = "extra_todo_widget_item_click_action"
  const val ITEM_CLICK_ACTION_COMPLETE = "complete"
  const val ITEM_CLICK_ACTION_OPEN = "open"

  const val KEY_WIDGET_CONFIG_PREFIX = "todo_widget_config_"
  const val KEY_WIDGET_UNDO_STACK_JSON = "todo_widget_undo_stack_json"
  const val KEY_WIDGET_REDO_STACK_JSON = "todo_widget_redo_stack_json"
  const val KEY_WIDGET_LAST_UNDO_JSON = "todo_widget_last_undo_json"
  const val MAX_HISTORY_STACK_SIZE = 50

  const val WIDGET_CORNER_RADIUS_DP = 16f

  private const val WIDGET_REQUEST_CODE_NAMESPACE = 0x0500_0000
  private const val SLOT_OPEN_TODO = 0
  private const val REQUEST_CODE_OPEN_TODO = 3100
  private const val REQUEST_CODE_ITEM_TEMPLATE = 3101
  private const val REQUEST_CODE_UNDO = 3102
  private const val REQUEST_CODE_REDO = 3103
  private const val REQUEST_CODE_FAB_ADD_TASK = 3104
  private const val REQUEST_CODE_FAB_SCHEDULE = 3105

  internal fun widgetRequestCode(appWidgetId: Int, actionSlot: Int): Int {
    return WIDGET_REQUEST_CODE_NAMESPACE + appWidgetId * 16 + (actionSlot and 0x0F)
  }

  private val inMemoryConfigs = mutableMapOf<Int, TodoWidgetConfig>()

  @Volatile
  private var inMemoryUndoStack: List<TodoHistorySnapshot> = emptyList()

  @Volatile
  private var inMemoryRedoStack: List<TodoHistorySnapshot> = emptyList()

  /**
   * Saves the [TodoWidgetConfig] for [appWidgetId].
   */
  fun saveWidgetConfig(
    context: Context?,
    appWidgetId: Int,
    config: TodoWidgetConfig,
  ) {
    synchronized(inMemoryConfigs) {
      inMemoryConfigs[appWidgetId] = config
    }
    if (context == null) return
    try {
      val prefs = context.getSharedPreferences(
        SharedPreferencesTodoListRepository.PREFS_NAME,
        Context.MODE_PRIVATE,
      )
      prefs.edit()
        .putString("$KEY_WIDGET_CONFIG_PREFIX$appWidgetId", config.toJson().toString())
        .apply()
    } catch (_: Throwable) {}
  }

  /**
   * Loads the [TodoWidgetConfig] for [appWidgetId], defaulting to [TodoWidgetFilterMode.TASKS].
   */
  fun loadWidgetConfig(
    context: Context?,
    appWidgetId: Int,
  ): TodoWidgetConfig {
    if (context != null) {
      try {
        val prefs = context.getSharedPreferences(
          SharedPreferencesTodoListRepository.PREFS_NAME,
          Context.MODE_PRIVATE,
        )
        val raw = prefs.getString("$KEY_WIDGET_CONFIG_PREFIX$appWidgetId", null)
        if (!raw.isNullOrBlank()) {
          val parsed = TodoWidgetConfig.fromJson(JSONObject(raw))
          synchronized(inMemoryConfigs) {
            inMemoryConfigs[appWidgetId] = parsed
          }
          return parsed
        }
      } catch (_: Throwable) {}
    }
    return synchronized(inMemoryConfigs) {
      inMemoryConfigs[appWidgetId] ?: TodoWidgetConfig()
    }
  }

  /**
   * Deletes the stored [TodoWidgetConfig] when a widget instance is removed from the home screen.
   */
  fun deleteWidgetConfig(
    context: Context?,
    appWidgetId: Int,
  ) {
    synchronized(inMemoryConfigs) {
      inMemoryConfigs.remove(appWidgetId)
    }
    if (context == null) return
    try {
      val prefs = context.getSharedPreferences(
        SharedPreferencesTodoListRepository.PREFS_NAME,
        Context.MODE_PRIVATE,
      )
      prefs.edit()
        .remove("$KEY_WIDGET_CONFIG_PREFIX$appWidgetId")
        .apply()
    } catch (_: Throwable) {}
  }

  /**
   * Refreshes all pinned Home Screen AppWidgets across every Toolbox tool whenever theme colors,
   * accent colors, dynamic media colors, Star Sign colors, background textures, or Hexagonify change.
   */
  fun refreshAllToolboxWidgets(context: Context?) {
    ToolboxWidgetKit.refreshAllToolboxWidgets(context)
  }

  /**
   * Resolves the current Material 3 [ToolboxWidgetPalette] matching the user's theme settings.
   */
  fun resolveWidgetPalette(context: Context? = null): ToolboxWidgetPalette {
    return ToolboxWidgetKit.resolveWidgetPalette(context)
  }

  /**
   * Serializes a [TodoHistorySnapshot] to a [JSONObject].
   */
  fun snapshotToJson(snapshot: TodoHistorySnapshot): JSONObject = JSONObject().apply {
    put("completedToday", snapshot.completedToday)
    val tasksArray = JSONArray()
    snapshot.tasks.forEach { tasksArray.put(it.toJson()) }
    put("tasks", tasksArray)
    val completedArray = JSONArray()
    snapshot.completedTasks.forEach { completedArray.put(it.toJson()) }
    put("completedTasks", completedArray)
  }

  /**
   * Deserializes a [TodoHistorySnapshot] from a [JSONObject].
   */
  fun snapshotFromJson(json: JSONObject?): TodoHistorySnapshot? {
    if (json == null) return null
    val completedToday = json.optInt("completedToday", 0).coerceAtLeast(0)
    val tasks = mutableListOf<TodoItem>()
    val tasksArray = json.optJSONArray("tasks")
    if (tasksArray != null) {
      for (i in 0 until tasksArray.length()) {
        tasksArray.optJSONObject(i)?.let { tasks.add(TodoItem.fromJson(it)) }
      }
    }
    val completedTasks = mutableListOf<TodoItem>()
    val completedArray = json.optJSONArray("completedTasks")
    if (completedArray != null) {
      for (i in 0 until completedArray.length()) {
        completedArray.optJSONObject(i)?.let { completedTasks.add(TodoItem.fromJson(it)) }
      }
    }
    return TodoHistorySnapshot(
      tasks = tasks,
      completedToday = completedToday,
      completedTasks = completedTasks,
    )
  }

  private fun snapshotListToJsonString(snapshots: List<TodoHistorySnapshot>): String {
    val array = JSONArray()
    snapshots.take(MAX_HISTORY_STACK_SIZE).forEach { array.put(snapshotToJson(it)) }
    return array.toString()
  }

  private fun snapshotListFromJsonString(raw: String?): List<TodoHistorySnapshot> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
      val array = JSONArray(raw)
      val result = mutableListOf<TodoHistorySnapshot>()
      val count = min(array.length(), MAX_HISTORY_STACK_SIZE)
      for (i in 0 until count) {
        snapshotFromJson(array.optJSONObject(i))?.let { result.add(it) }
      }
      result
    } catch (_: Throwable) {
      emptyList()
    }
  }

  /**
   * Saves the current [undoStack] and [redoStack] for the To-Do widget and tool.
   */
  fun saveUndoRedoHistory(
    context: Context?,
    undoStack: List<TodoHistorySnapshot>,
    redoStack: List<TodoHistorySnapshot>,
  ) {
    val boundedUndo = undoStack.take(MAX_HISTORY_STACK_SIZE)
    val boundedRedo = redoStack.take(MAX_HISTORY_STACK_SIZE)
    inMemoryUndoStack = boundedUndo
    inMemoryRedoStack = boundedRedo
    if (context == null) return
    try {
      val prefs = context.getSharedPreferences(
        SharedPreferencesTodoListRepository.PREFS_NAME,
        Context.MODE_PRIVATE,
      )
      val editor = prefs.edit().remove(KEY_WIDGET_LAST_UNDO_JSON)
      if (boundedUndo.isEmpty()) {
        editor.remove(KEY_WIDGET_UNDO_STACK_JSON)
      } else {
        editor.putString(KEY_WIDGET_UNDO_STACK_JSON, snapshotListToJsonString(boundedUndo))
      }
      if (boundedRedo.isEmpty()) {
        editor.remove(KEY_WIDGET_REDO_STACK_JSON)
      } else {
        editor.putString(KEY_WIDGET_REDO_STACK_JSON, snapshotListToJsonString(boundedRedo))
      }
      editor.apply()
    } catch (_: Throwable) {}
  }

  /**
   * Loads the current widget undo history stack.
   */
  fun loadUndoStack(context: Context? = null): List<TodoHistorySnapshot> {
    if (context != null) {
      try {
        val prefs = context.getSharedPreferences(
          SharedPreferencesTodoListRepository.PREFS_NAME,
          Context.MODE_PRIVATE,
        )
        if (prefs.contains(KEY_WIDGET_UNDO_STACK_JSON)) {
          val parsed = snapshotListFromJsonString(prefs.getString(KEY_WIDGET_UNDO_STACK_JSON, null))
          inMemoryUndoStack = parsed
          return parsed
        }
      } catch (_: Throwable) {}
    }
    return inMemoryUndoStack
  }

  /**
   * Loads the current widget redo history stack.
   */
  fun loadRedoStack(context: Context? = null): List<TodoHistorySnapshot> {
    if (context != null) {
      try {
        val prefs = context.getSharedPreferences(
          SharedPreferencesTodoListRepository.PREFS_NAME,
          Context.MODE_PRIVATE,
        )
        if (prefs.contains(KEY_WIDGET_REDO_STACK_JSON)) {
          val parsed = snapshotListFromJsonString(prefs.getString(KEY_WIDGET_REDO_STACK_JSON, null))
          inMemoryRedoStack = parsed
          return parsed
        }
      } catch (_: Throwable) {}
    }
    return inMemoryRedoStack
  }

  /**
   * Clears any in-memory and persisted widget undo/redo history state.
   */
  fun clearUndoRedoHistory(context: Context? = null) {
    saveUndoRedoHistory(context, emptyList(), emptyList())
  }

  /**
   * Alias for [clearUndoRedoHistory] to clear any in-memory and persisted widget undo state.
   */
  fun clearUndoRecord(context: Context? = null) {
    clearUndoRedoHistory(context)
  }

  /**
   * Resolves the current [TodoWidgetState] from [repository] (or [SharedPreferencesTodoListRepository])
   * filtered according to [config] (or the persisted config for [appWidgetId]).
   */
  fun resolveWidgetState(
    context: Context? = null,
    appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
    config: TodoWidgetConfig? = null,
    repository: TodoListRepository? = context?.let { SharedPreferencesTodoListRepository(it) },
    nowMillis: Long = System.currentTimeMillis(),
  ): TodoWidgetState {
    val effectiveConfig = config ?: if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
      loadWidgetConfig(context, appWidgetId)
    } else {
      TodoWidgetConfig()
    }
    val allTasks = repository?.loadTasks().orEmpty()
    val visibleTasks = effectiveConfig.filterTasks(allTasks, nowMillis)
    val todayKey = getTodayDateKey(nowMillis)
    val completedTodayCount = repository?.getCompletedTodayCount(todayKey) ?: 0
    val taskWord = if (visibleTasks.size == 1) "task" else "tasks"
    val headerSubtitle = "${visibleTasks.size} $taskWord • $completedTodayCount completed today"

    val undoStack = loadUndoStack(context)
    val redoStack = loadRedoStack(context)

    return TodoWidgetState(
      config = effectiveConfig,
      visibleTasks = visibleTasks,
      totalVisibleCount = visibleTasks.size,
      completedTodayCount = completedTodayCount,
      headerTitle = effectiveConfig.headerTitle,
      headerSubtitle = headerSubtitle,
      emptyStateTitle = effectiveConfig.emptyStateTitle,
      emptyStateSubtitle = effectiveConfig.emptyStateSubtitle,
      canUndo = undoStack.isNotEmpty(),
      canRedo = redoStack.isNotEmpty(),
      undoStack = undoStack,
      redoStack = redoStack,
      palette = resolveWidgetPalette(context),
    )
  }

  /**
   * Builds the secondary subtitle line for a single [TodoItem] row in the widget (schedule info,
   * notes preview, or subtask preview).
   */
  fun buildTaskItemSubtitle(
    task: TodoItem,
    nowMillis: Long = System.currentTimeMillis(),
  ): String {
    val parts = mutableListOf<String>()
    if (task.scheduledAtMillis != null) {
      val label = TodoListEngine.formatScheduleLabel(
        scheduledAtMillis = task.scheduledAtMillis,
        scheduledEndMillis = task.scheduledEndMillis,
        nowMillis = nowMillis,
      )
      val repeatSuffix = task.recurrenceRule?.let { " (${it.formatShortLabel()})" }.orEmpty()
      val prefix = if (task.isDue(nowMillis)) "Due • " else ""
      parts.add("$prefix$label$repeatSuffix")
    }
    if (task.notes.isNotBlank()) {
      parts.add(task.notes.trim().replace("\n", " "))
    } else if (task.subtasks.isNotEmpty()) {
      val flattened = flattenTodoSubTasks(task.subtasks)
      val unchecked = flattened.filter { !it.subtask.isCompleted }
      val checkedCount = flattened.size - unchecked.size
      unchecked.forEach { (sub, _) ->
        parts.add("○ ${sub.title}")
      }
      if (checkedCount > 0) {
        val word = if (checkedCount == 1) "checked item" else "checked items"
        parts.add("+ $checkedCount $word")
      }
    }
    return parts.joinToString(" • ")
  }

  /**
   * Formats the subtask progress badge (e.g. `"1/3"`) for a [TodoItem], or `null` when the task
   * has no subtasks.
   */
  fun formatSubtaskBadgeText(task: TodoItem): String? {
    val flattened = flattenTodoSubTasks(task.subtasks)
    if (flattened.isEmpty()) return null
    val completed = flattened.count { it.subtask.isCompleted }
    return "$completed/${flattened.size}"
  }

  /**
   * Completes [taskId] from the widget, pushes the pre-completion snapshot onto the undo stack,
   * clears the redo stack, and refreshes the widget without showing any undo popup.
   */
  fun completeTaskFromWidget(
    context: Context?,
    taskId: String,
    repository: TodoListRepository? = context?.let { SharedPreferencesTodoListRepository(it) },
    nowMillis: Long = System.currentTimeMillis(),
  ): TodoHistorySnapshot? {
    val repo = repository ?: return null
    val todayKey = getTodayDateKey(nowMillis)
    val currentTasks = repo.loadTasks()
    if (currentTasks.none { it.id == taskId }) return null
    val currentCompletedToday = repo.getCompletedTodayCount(todayKey)
    val currentCompletedTasks = repo.loadCompletedTasks(todayKey)

    val beforeSnapshot = TodoHistorySnapshot(
      tasks = currentTasks,
      completedToday = currentCompletedToday,
      completedTasks = currentCompletedTasks,
    )
    val nextSnapshot = TodoListEngine.completeTask(beforeSnapshot, taskId, nowMillis)
    if (nextSnapshot == beforeSnapshot) return null

    repo.saveTasks(nextSnapshot.tasks)
    repo.setCompletedTodayCount(nextSnapshot.completedToday, todayKey)
    repo.saveCompletedTasks(nextSnapshot.completedTasks, todayKey)

    val nextUndoStack = listOf(beforeSnapshot) + loadUndoStack(context).take(MAX_HISTORY_STACK_SIZE - 1)
    saveUndoRedoHistory(
      context = context,
      undoStack = nextUndoStack,
      redoStack = emptyList(),
    )

    if (context != null) {
      TodoNotificationHelper.syncTaskNotificationsAndAlarms(
        context = context,
        previousTasks = currentTasks,
        currentTasks = nextSnapshot.tasks,
        nowMillis = nowMillis,
      )
      updateAllWidgets(context)
      CalendarWidgets.updateAllWidgets(context)
    }
    TodoListEngine.notifyExternalRepositoryChanged()

    return nextSnapshot
  }

  /**
   * Undoes the most recent action from the widget's top-right Undo button, pushing the current
   * state onto the redo stack.
   */
  fun undoFromWidget(
    context: Context?,
    repository: TodoListRepository? = context?.let { SharedPreferencesTodoListRepository(it) },
    nowMillis: Long = System.currentTimeMillis(),
  ): TodoHistorySnapshot? {
    val repo = repository ?: return null
    val currentUndoStack = loadUndoStack(context)
    if (currentUndoStack.isEmpty()) return null

    val todayKey = getTodayDateKey(nowMillis)
    val previousTasks = repo.loadTasks()
    val currentSnapshot = TodoHistorySnapshot(
      tasks = previousTasks,
      completedToday = repo.getCompletedTodayCount(todayKey),
      completedTasks = repo.loadCompletedTasks(todayKey),
    )

    val restored = currentUndoStack.first()
    val remainingUndo = currentUndoStack.drop(1)
    val nextRedoStack = listOf(currentSnapshot) + loadRedoStack(context).take(MAX_HISTORY_STACK_SIZE - 1)

    repo.saveTasks(restored.tasks)
    repo.setCompletedTodayCount(restored.completedToday, todayKey)
    repo.saveCompletedTasks(restored.completedTasks, todayKey)
    saveUndoRedoHistory(
      context = context,
      undoStack = remainingUndo,
      redoStack = nextRedoStack,
    )

    if (context != null) {
      TodoNotificationHelper.syncTaskNotificationsAndAlarms(
        context = context,
        previousTasks = previousTasks,
        currentTasks = restored.tasks,
        nowMillis = nowMillis,
      )
      updateAllWidgets(context)
      CalendarWidgets.updateAllWidgets(context)
    }
    TodoListEngine.notifyExternalRepositoryChanged()

    return restored
  }

  /**
   * Redoes the most recently undone action from the widget's top-right Redo button, pushing the
   * current state back onto the undo stack.
   */
  fun redoFromWidget(
    context: Context?,
    repository: TodoListRepository? = context?.let { SharedPreferencesTodoListRepository(it) },
    nowMillis: Long = System.currentTimeMillis(),
  ): TodoHistorySnapshot? {
    val repo = repository ?: return null
    val currentRedoStack = loadRedoStack(context)
    if (currentRedoStack.isEmpty()) return null

    val todayKey = getTodayDateKey(nowMillis)
    val previousTasks = repo.loadTasks()
    val currentSnapshot = TodoHistorySnapshot(
      tasks = previousTasks,
      completedToday = repo.getCompletedTodayCount(todayKey),
      completedTasks = repo.loadCompletedTasks(todayKey),
    )

    val restored = currentRedoStack.first()
    val remainingRedo = currentRedoStack.drop(1)
    val nextUndoStack = listOf(currentSnapshot) + loadUndoStack(context).take(MAX_HISTORY_STACK_SIZE - 1)

    repo.saveTasks(restored.tasks)
    repo.setCompletedTodayCount(restored.completedToday, todayKey)
    repo.saveCompletedTasks(restored.completedTasks, todayKey)
    saveUndoRedoHistory(
      context = context,
      undoStack = nextUndoStack,
      redoStack = remainingRedo,
    )

    if (context != null) {
      TodoNotificationHelper.syncTaskNotificationsAndAlarms(
        context = context,
        previousTasks = previousTasks,
        currentTasks = restored.tasks,
        nowMillis = nowMillis,
      )
      updateAllWidgets(context)
      CalendarWidgets.updateAllWidgets(context)
    }
    TodoListEngine.notifyExternalRepositoryChanged()

    return restored
  }

  /**
   * Renders the rounded background [Bitmap] for the To-Do List widget card (`16dp` rounded corners,
   * matching `MusicPlayerWidgets.ALBUM_WIDGET_CORNER_RADIUS_DP` and `MINI_BAR_CORNER_RADIUS_DP`,
   * with the border inset by `borderWidthPx` so it never appears clipped at the corners).
   */
  fun renderWidgetBackgroundBitmap(
    palette: ToolboxWidgetPalette,
    widthPx: Int = 520,
    heightPx: Int = 520,
    cornerRadiusPx: Float = 32f,
    borderWidthPx: Float = 2f,
  ): Bitmap? {
    return ToolboxWidgetKit.renderWidgetCardBackgroundBitmap(
      palette = palette,
      widthPx = widthPx,
      heightPx = heightPx,
      cornerRadiusPx = cornerRadiusPx,
      borderWidthPx = borderWidthPx,
    )
  }

  fun buildOpenTodoListPendingIntent(
    context: Context,
    requestCode: Int = REQUEST_CODE_OPEN_TODO,
  ): PendingIntent {
    val intent = createStandaloneToolIntent(context, Tool.TODO_LIST)
    return PendingIntent.getActivity(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  fun buildOpenTodoQuickActionPendingIntent(
    context: Context,
    openSchedule: Boolean,
    requestCode: Int = if (openSchedule) REQUEST_CODE_FAB_SCHEDULE else REQUEST_CODE_FAB_ADD_TASK,
  ): PendingIntent {
    val intent = createTodoQuickActionIntent(context, openSchedule = openSchedule)
    return PendingIntent.getActivity(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  fun buildWidgetBroadcastPendingIntent(
    context: Context,
    action: String,
    requestCode: Int,
    mutable: Boolean = false,
  ): PendingIntent {
    val intent = Intent(context, TodoListWidgetProvider::class.java).apply {
      this.action = action
      setPackage(context.packageName)
    }
    val mutabilityFlag = if (mutable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      PendingIntent.FLAG_MUTABLE
    } else if (mutable) {
      0
    } else {
      PendingIntent.FLAG_IMMUTABLE
    }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or mutabilityFlag,
    )
  }

  /**
   * Builds the [RemoteViews] for a single task item inside the widget's scrollable [ListView].
   * Notice that there is no drag handle or reorder control, while the check circle is preserved
   * to complete the task.
   */
  fun buildTaskItemRemoteViews(
    context: Context,
    task: TodoItem,
    palette: ToolboxWidgetPalette = resolveWidgetPalette(context),
    nowMillis: Long = System.currentTimeMillis(),
  ): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_todo_list_item)
    val cardBorderArgb = MusicPlayerWidgets.colorToArgb(
      lerp(
        Color(palette.itemCardArgb),
        Color(palette.borderArgb or 0xFF000000.toInt()),
        0.5f,
      )
    )
    ToolboxWidgetKit.applyWidgetInnerCardBackground(
      views = views,
      fillViewId = R.id.widget_todo_item_bg,
      borderViewId = R.id.widget_todo_item_border,
      hexagonIconButtons = palette.hexagonIconButtons,
      fillArgb = palette.itemCardArgb,
      borderArgb = cardBorderArgb,
    )

    views.setTextViewText(R.id.widget_todo_item_title, task.title)
    views.setTextColor(R.id.widget_todo_item_title, palette.onSurfaceArgb)

    val subtitle = buildTaskItemSubtitle(task, nowMillis)
    if (subtitle.isNotBlank()) {
      views.setViewVisibility(R.id.widget_todo_item_subtitle, View.VISIBLE)
      views.setTextViewText(R.id.widget_todo_item_subtitle, subtitle)
      views.setTextColor(
        R.id.widget_todo_item_subtitle,
        if (task.isDue(nowMillis)) palette.primaryArgb else palette.onSurfaceVariantArgb,
      )
    } else {
      views.setViewVisibility(R.id.widget_todo_item_subtitle, View.GONE)
    }

    val badgeText = formatSubtaskBadgeText(task)
    if (badgeText != null) {
      views.setViewVisibility(R.id.widget_todo_item_subtask_badge_container, View.VISIBLE)
      views.setViewVisibility(R.id.widget_todo_item_subtask_badge, View.VISIBLE)
      views.setInt(
        R.id.widget_todo_item_subtask_badge_bg,
        "setColorFilter",
        palette.primaryContainerArgb,
      )
      views.setTextViewText(R.id.widget_todo_item_subtask_badge, badgeText)
      views.setTextColor(R.id.widget_todo_item_subtask_badge, palette.onPrimaryContainerArgb)
    } else {
      views.setViewVisibility(R.id.widget_todo_item_subtask_badge_container, View.GONE)
      views.setViewVisibility(R.id.widget_todo_item_subtask_badge, View.GONE)
    }

    views.setImageViewResource(
      R.id.widget_todo_item_check_circle,
      palette.taskCheckUncheckedIconRes,
    )
    views.setInt(R.id.widget_todo_item_check_circle, "setColorFilter", palette.primaryArgb)
    views.setContentDescription(
      R.id.widget_todo_item_check_container,
      "Complete ${task.title}",
    )

    // Fill-in intent for completing the task when tapping the check circle
    val completeFillIn = Intent().apply {
      putExtra(EXTRA_TASK_ID, task.id)
      putExtra(EXTRA_ITEM_CLICK_ACTION, ITEM_CLICK_ACTION_COMPLETE)
    }
    views.setOnClickFillInIntent(R.id.widget_todo_item_check_container, completeFillIn)
    views.setOnClickFillInIntent(R.id.widget_todo_item_check_circle, completeFillIn)

    // Fill-in intent for opening the To-Do tool when tapping the task text
    val openFillIn = Intent().apply {
      putExtra(EXTRA_TASK_ID, task.id)
      putExtra(EXTRA_ITEM_CLICK_ACTION, ITEM_CLICK_ACTION_OPEN)
    }
    views.setOnClickFillInIntent(R.id.widget_todo_item_text_container, openFillIn)
    views.setOnClickFillInIntent(R.id.widget_todo_item_root, openFillIn)
    views.setOnClickFillInIntent(R.id.widget_todo_item_bg, openFillIn)
    views.setOnClickFillInIntent(R.id.widget_todo_item_border, openFillIn)

    return views
  }

  /**
   * Builds the full [RemoteViews] for a [TodoListWidgetProvider] instance.
   */
  fun buildWidgetRemoteViews(
    context: Context,
    appWidgetId: Int,
    state: TodoWidgetState = resolveWidgetState(context, appWidgetId = appWidgetId),
    options: Bundle? = null,
  ): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_todo_list)
    val palette = state.palette
    val density = try {
      context.resources.displayMetrics.density.coerceIn(1f, 4f)
    } catch (_: Throwable) {
      2f
    }

    val (widthDp, heightDp) = MusicPlayerWidgets.resolveWidgetSizeDp(
      context = context,
      options = options,
      defaultWidthDp = 260f,
      defaultHeightDp = 260f,
    )
    val rawWidthPx = (widthDp * density).coerceAtLeast(120f)
    val rawHeightPx = (heightDp * density).coerceAtLeast(100f)
    val maxDimPx = 1100f
    val maxRaw = max(rawWidthPx, rawHeightPx)
    val scaleFactor = if (maxRaw > maxDimPx) maxDimPx / maxRaw else 1f
    val bgWidthPx = (rawWidthPx * scaleFactor).roundToInt().coerceAtLeast(120)
    val bgHeightPx = (rawHeightPx * scaleFactor).roundToInt().coerceAtLeast(100)

    renderWidgetBackgroundBitmap(
      palette = palette,
      widthPx = bgWidthPx,
      heightPx = bgHeightPx,
      cornerRadiusPx = WIDGET_CORNER_RADIUS_DP * density * scaleFactor,
      borderWidthPx = max(1f, 1f * density * scaleFactor),
    )?.let { bgBmp ->
      views.setImageViewBitmap(R.id.widget_todo_background, bgBmp)
    }
    ToolboxWidgetKit.applyWidgetRootBackground(views, palette.hexagonIconButtons)

    // Header styling
    views.setImageViewResource(R.id.widget_todo_header_badge_bg, palette.iconButtonBackgroundRes)
    views.setInt(R.id.widget_todo_header_badge_bg, "setColorFilter", palette.primaryContainerArgb)
    views.setInt(R.id.widget_todo_header_badge_icon, "setColorFilter", palette.primaryArgb)
    views.setTextViewText(R.id.widget_todo_title, state.headerTitle)
    views.setTextColor(R.id.widget_todo_title, palette.onSurfaceArgb)
    views.setTextViewText(R.id.widget_todo_subtext, state.headerSubtitle)
    views.setTextColor(R.id.widget_todo_subtext, palette.onSurfaceVariantArgb)

    val openTodoIntent = if (state.config.filterMode == TodoWidgetFilterMode.SCHEDULED) {
      buildOpenTodoQuickActionPendingIntent(
        context = context,
        openSchedule = true,
        requestCode = widgetRequestCode(appWidgetId, SLOT_OPEN_TODO),
      )
    } else {
      buildOpenTodoListPendingIntent(
        context = context,
        requestCode = widgetRequestCode(appWidgetId, SLOT_OPEN_TODO),
      )
    }
    views.setOnClickPendingIntent(R.id.widget_todo_header_badge, openTodoIntent)
    views.setOnClickPendingIntent(R.id.widget_todo_header_text_container, openTodoIntent)
    views.setOnClickPendingIntent(R.id.widget_todo_empty_view, openTodoIntent)

    // Top-Right Undo & Redo buttons in Header
    val undoTint = if (state.canUndo) palette.onSurfaceArgb else palette.disabledIconArgb
    views.setInt(R.id.widget_todo_undo_button, "setColorFilter", undoTint)
    views.setInt(R.id.widget_todo_undo_button, "setImageAlpha", if (state.canUndo) 255 else 97)
    views.setBoolean(R.id.widget_todo_undo_button, "setEnabled", state.canUndo)
    val undoPendingIntent = buildWidgetBroadcastPendingIntent(
      context = context,
      action = ACTION_WIDGET_UNDO,
      requestCode = REQUEST_CODE_UNDO,
    )
    views.setOnClickPendingIntent(R.id.widget_todo_undo_button, undoPendingIntent)

    val redoTint = if (state.canRedo) palette.onSurfaceArgb else palette.disabledIconArgb
    views.setInt(R.id.widget_todo_redo_button, "setColorFilter", redoTint)
    views.setInt(R.id.widget_todo_redo_button, "setImageAlpha", if (state.canRedo) 255 else 97)
    views.setBoolean(R.id.widget_todo_redo_button, "setEnabled", state.canRedo)
    val redoPendingIntent = buildWidgetBroadcastPendingIntent(
      context = context,
      action = ACTION_WIDGET_REDO,
      requestCode = REQUEST_CODE_REDO,
    )
    views.setOnClickPendingIntent(R.id.widget_todo_redo_button, redoPendingIntent)

    // Empty state styling
    views.setImageViewResource(R.id.widget_todo_empty_badge_bg, palette.iconButtonBackgroundRes)
    views.setInt(R.id.widget_todo_empty_badge_bg, "setColorFilter", palette.primaryContainerArgb)
    views.setImageViewResource(R.id.widget_todo_empty_badge_icon, palette.taskCheckCheckedIconRes)
    views.setInt(R.id.widget_todo_empty_badge_icon, "setColorFilter", palette.primaryArgb)
    views.setTextViewText(R.id.widget_todo_empty_title, state.emptyStateTitle)
    views.setTextColor(R.id.widget_todo_empty_title, palette.onSurfaceArgb)
    views.setTextViewText(R.id.widget_todo_empty_subtitle, state.emptyStateSubtitle)
    views.setTextColor(R.id.widget_todo_empty_subtitle, palette.onSurfaceVariantArgb)

    // Scrollable ListView adapter & empty view
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      Api31TodoCollectionAdapter.setRemoteCollectionAdapter(
        context = context,
        views = views,
        listViewId = R.id.widget_todo_list_view,
        tasks = state.visibleTasks,
        palette = palette,
      )
    } else {
      val serviceIntent = Intent(context, TodoWidgetRemoteViewsService::class.java).apply {
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
      }
      @Suppress("DEPRECATION")
      views.setRemoteAdapter(R.id.widget_todo_list_view, serviceIntent)
    }
    views.setEmptyView(R.id.widget_todo_list_view, R.id.widget_todo_empty_view)

    val itemTemplatePendingIntent = buildWidgetBroadcastPendingIntent(
      context = context,
      action = ACTION_WIDGET_ITEM_CLICK,
      requestCode = REQUEST_CODE_ITEM_TEMPLATE,
      mutable = true,
    )
    views.setPendingIntentTemplate(R.id.widget_todo_list_view, itemTemplatePendingIntent)

    // Two Floating FABs at Bottom Right:
    // 1. Schedule FAB -> opens To Do tool with Schedule view opened
    views.setImageViewResource(
      R.id.widget_todo_fab_schedule_bg,
      palette.iconButtonBackgroundRes,
    )
    views.setInt(
      R.id.widget_todo_fab_schedule_bg,
      "setColorFilter",
      palette.secondaryContainerArgb,
    )
    views.setInt(
      R.id.widget_todo_fab_schedule,
      "setColorFilter",
      palette.onSecondaryContainerArgb,
    )
    views.setOnClickPendingIntent(
      R.id.widget_todo_fab_schedule,
      buildOpenTodoQuickActionPendingIntent(context, openSchedule = true),
    )

    // 2. Plus (+) FAB -> opens To Do tool with Add a task focused
    views.setImageViewResource(
      R.id.widget_todo_fab_plus_bg,
      palette.iconButtonBackgroundRes,
    )
    views.setInt(
      R.id.widget_todo_fab_plus_bg,
      "setColorFilter",
      palette.primaryContainerArgb,
    )
    views.setInt(
      R.id.widget_todo_fab_plus,
      "setColorFilter",
      palette.onPrimaryContainerArgb,
    )
    views.setOnClickPendingIntent(
      R.id.widget_todo_fab_plus,
      buildOpenTodoQuickActionPendingIntent(context, openSchedule = false),
    )

    return views
  }

  /**
   * Handles a widget broadcast action from [TodoListWidgetProvider].
   */
  fun handleWidgetAction(
    context: Context?,
    intent: Intent?,
    repository: TodoListRepository? = context?.let { SharedPreferencesTodoListRepository(it) },
  ): Boolean {
    val action = intent?.action ?: return false
    when (action) {
      ACTION_WIDGET_REFRESH -> {
        if (context != null) updateAllWidgets(context)
        return true
      }
      ACTION_WIDGET_UNDO,
      ACTION_WIDGET_UNDO_COMPLETE,
      -> {
        return undoFromWidget(context = context, repository = repository) != null
      }
      ACTION_WIDGET_REDO -> {
        return redoFromWidget(context = context, repository = repository) != null
      }
      ACTION_WIDGET_COMPLETE_TASK -> {
        val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return false
        return completeTaskFromWidget(
          context = context,
          taskId = taskId,
          repository = repository,
        ) != null
      }
      ACTION_WIDGET_ITEM_CLICK -> {
        val clickAction = intent.getStringExtra(EXTRA_ITEM_CLICK_ACTION) ?: ITEM_CLICK_ACTION_OPEN
        val taskId = intent.getStringExtra(EXTRA_TASK_ID)
        return if (clickAction == ITEM_CLICK_ACTION_COMPLETE && !taskId.isNullOrBlank()) {
          completeTaskFromWidget(
            context = context,
            taskId = taskId,
            repository = repository,
          ) != null
        } else {
          if (context != null) {
            try {
              context.startActivity(createStandaloneToolIntent(context, Tool.TODO_LIST))
            } catch (_: Throwable) {}
          }
          true
        }
      }
      ACTION_WIDGET_OPEN_TODO_ADD_TASK -> {
        TodoListEngine.requestQuickAction(openSchedule = false)
        if (context != null) {
          try {
            context.startActivity(createTodoQuickActionIntent(context, openSchedule = false))
          } catch (_: Throwable) {}
        }
        return true
      }
      ACTION_WIDGET_OPEN_TODO_SCHEDULE -> {
        TodoListEngine.requestQuickAction(openSchedule = true)
        if (context != null) {
          try {
            context.startActivity(createTodoQuickActionIntent(context, openSchedule = true))
          } catch (_: Throwable) {}
        }
        return true
      }
      else -> return false
    }
  }

  /**
   * Updates all pinned instances of [TodoListWidgetProvider] on the user's home screen and
   * notifies their scrollable [ListView] adapters that task data changed.
   */
  fun updateAllWidgets(context: Context?) {
    val appCtx = context?.applicationContext ?: context ?: return
    try {
      val manager = AppWidgetManager.getInstance(appCtx) ?: return
      val component = ComponentName(appCtx, TodoListWidgetProvider::class.java)
      val widgetIds = try {
        manager.getAppWidgetIds(component) ?: IntArray(0)
      } catch (_: Throwable) {
        IntArray(0)
      }
      if (widgetIds.isEmpty()) return
      updateTodoWidgets(appCtx, manager, widgetIds)
    } catch (_: Throwable) {}
  }

  /**
   * Updates the specified [appWidgetIds] for [TodoListWidgetProvider].
   */
  fun updateTodoWidgets(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    state: TodoWidgetState? = null,
  ) {
    for (appWidgetId in appWidgetIds) {
      try {
        val options = try {
          appWidgetManager.getAppWidgetOptions(appWidgetId)
        } catch (_: Throwable) {
          null
        }
        val widgetState = state ?: resolveWidgetState(
          context = context,
          appWidgetId = appWidgetId,
        )
        val views = buildWidgetRemoteViews(
          context = context,
          appWidgetId = appWidgetId,
          state = widgetState,
          options = options,
        )
        appWidgetManager.updateAppWidget(appWidgetId, views)
      } catch (_: Throwable) {}
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      try {
        @Suppress("DEPRECATION")
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_todo_list_view)
      } catch (_: Throwable) {}
    }
  }

  internal fun computeTaskItemId(
    task: TodoItem?,
    position: Int,
    palette: ToolboxWidgetPalette,
  ): Long {
    val itemHash = task?.id?.hashCode()?.toLong() ?: position.toLong()
    return (itemHash shl 32) xor (palette.hashCode().toLong() and 0xFFFFFFFFL)
  }
}

/**
 * To-Do List Home Screen AppWidget:
 * - Configurable when placed on the home screen (or reconfigured later) to show **Tasks**,
 *   **Scheduled**, or **Unscheduled** ([TodoListWidgetConfigureActivity]).
 * - Displays the user's scrollable To-Do task list
 * - Resizable horizontally and vertically within reasonable bounds
 * - No drag-handle or reorder controls; keeps check circles to complete tasks directly
 * - Features Undo and Redo buttons at the top-right of the widget header
 * - Features two floating FABs at the bottom-right (`+` and Schedule) that launch the To-Do tool
 *   with the "Add a task..." input focused or the schedule view opened
 */
class TodoListWidgetProvider : AppWidgetProvider() {
  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    TodoListWidgets.updateTodoWidgets(context, appWidgetManager, appWidgetIds)
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    TodoListWidgets.updateTodoWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
  }

  override fun onDeleted(
    context: Context,
    appWidgetIds: IntArray,
  ) {
    super.onDeleted(context, appWidgetIds)
    for (appWidgetId in appWidgetIds) {
      TodoListWidgets.deleteWidgetConfig(context, appWidgetId)
    }
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    val action = intent.action ?: return
    if (action.startsWith("dev.knoir.toolbox.todo.ACTION_")) {
      TodoListWidgets.handleWidgetAction(context, intent)
    }
  }
}

/**
 * [RemoteViewsService] that powers the scrollable [ListView] inside [TodoListWidgetProvider].
 */
class TodoWidgetRemoteViewsService : RemoteViewsService() {
  override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
    val appWidgetId = intent.getIntExtra(
      AppWidgetManager.EXTRA_APPWIDGET_ID,
      AppWidgetManager.INVALID_APPWIDGET_ID,
    )
    return TodoWidgetRemoteViewsFactory(applicationContext, appWidgetId)
  }
}

internal class TodoWidgetRemoteViewsFactory(
  private val context: Context,
  private val appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
) : RemoteViewsService.RemoteViewsFactory {

  private var tasks: List<TodoItem> = emptyList()
  private var palette: ToolboxWidgetPalette = TodoListWidgets.resolveWidgetPalette(context)

  override fun onCreate() {
    reloadTasks()
  }

  override fun onDataSetChanged() {
    reloadTasks()
  }

  private fun reloadTasks() {
    try {
      val repo = SharedPreferencesTodoListRepository(context)
      val config = TodoListWidgets.loadWidgetConfig(context, appWidgetId)
      val state = TodoListWidgets.resolveWidgetState(
        context = context,
        appWidgetId = appWidgetId,
        config = config,
        repository = repo,
      )
      tasks = state.visibleTasks
      palette = state.palette
    } catch (_: Throwable) {
      tasks = emptyList()
    }
  }

  override fun onDestroy() {
    tasks = emptyList()
  }

  override fun getCount(): Int = tasks.size

  override fun getViewAt(position: Int): RemoteViews? {
    val item = tasks.getOrNull(position) ?: return null
    return TodoListWidgets.buildTaskItemRemoteViews(
      context = context,
      task = item,
      palette = palette,
    )
  }

  override fun getLoadingView(): RemoteViews? = null

  override fun getViewTypeCount(): Int = 1

  override fun getItemId(position: Int): Long {
    return TodoListWidgets.computeTaskItemId(
      task = tasks.getOrNull(position),
      position = position,
      palette = palette,
    )
  }

  override fun hasStableIds(): Boolean = true
}

@RequiresApi(Build.VERSION_CODES.S)
private object Api31TodoCollectionAdapter {
  fun setRemoteCollectionAdapter(
    context: Context,
    views: RemoteViews,
    listViewId: Int,
    tasks: List<TodoItem>,
    palette: ToolboxWidgetPalette,
  ) {
    val builder = RemoteViews.RemoteCollectionItems.Builder()
      .setHasStableIds(true)
      .setViewTypeCount(1)
    tasks.forEachIndexed { index, task ->
      val itemViews = TodoListWidgets.buildTaskItemRemoteViews(
        context = context,
        task = task,
        palette = palette,
      )
      val itemId = TodoListWidgets.computeTaskItemId(
        task = task,
        position = index,
        palette = palette,
      )
      builder.addItem(itemId, itemViews)
    }
    views.setRemoteAdapter(listViewId, builder.build())
  }
}

/**
 * Configuration Activity launched by the Android Home Screen launcher when placing or reconfiguring
 * a [TodoListWidgetProvider] widget, allowing the user to choose between:
 * - **Tasks**
 * - **Scheduled**
 * - **Unscheduled**
 */
class TodoListWidgetConfigureActivity : ComponentActivity() {

  private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    appWidgetId = intent?.extras?.getInt(
      AppWidgetManager.EXTRA_APPWIDGET_ID,
      AppWidgetManager.INVALID_APPWIDGET_ID,
    ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

    // Default result is RESULT_CANCELED in case the user backs out before confirming
    val cancelResult = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    setResult(RESULT_CANCELED, cancelResult)

    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
      finish()
      return
    }

    val repository = SharedPreferencesTodoListRepository(this)
    val initialConfig = TodoListWidgets.loadWidgetConfig(this, appWidgetId)

    enableEdgeToEdge()
    setContent {
      val preferencesRepository = rememberNavigationPreferencesRepository()
      val themeSettings by preferencesRepository.themeSettingsFlow.collectAsState()

      ToolboxTheme(themeSettings = themeSettings) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = Color.Black.copy(alpha = 0.45f),
        ) {
          TodoListWidgetConfigureDialog(
            initialConfig = initialConfig,
            repository = repository,
            onConfirm = { chosenConfig ->
              TodoListWidgets.saveWidgetConfig(
                context = this@TodoListWidgetConfigureActivity,
                appWidgetId = appWidgetId,
                config = chosenConfig,
              )
              val appWidgetManager = AppWidgetManager.getInstance(this@TodoListWidgetConfigureActivity)
              TodoListWidgets.updateTodoWidgets(
                context = this@TodoListWidgetConfigureActivity,
                appWidgetManager = appWidgetManager,
                appWidgetIds = intArrayOf(appWidgetId),
              )
              val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
              setResult(RESULT_OK, resultValue)
              finish()
            },
            onDismiss = {
              finish()
            },
          )
        }
      }
    }
  }
}

/**
 * Material 3 configuration dialog (`28.dp` corner radius, `44.dp` `primaryContainer` circular icon
 * badge, explanatory subtitle, option cards, and `CircleShape` action buttons per
 * `DESIGN_LANGUAGE.md` Section 5.2) allowing the user to select **Tasks**,
 * **Scheduled**, or **Unscheduled** when placing the To Do widget on the home screen.
 */
@Composable
fun TodoListWidgetConfigureDialog(
  initialConfig: TodoWidgetConfig = TodoWidgetConfig(),
  repository: TodoListRepository,
  onConfirm: (TodoWidgetConfig) -> Unit,
  onDismiss: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val nowMillis = remember { System.currentTimeMillis() }
  val allTasks = remember(repository) { repository.loadTasks() }
  var selectedMode by remember { mutableStateOf(initialConfig.filterMode) }

  val tasksCount = remember(allTasks, nowMillis) {
    TodoListEngine.getMainViewTasks(allTasks, nowMillis).size
  }
  val scheduledTasksCount = remember(allTasks) { allTasks.count { it.isScheduled } }
  val unscheduledTasksCount = remember(allTasks) { allTasks.count { !it.isScheduled } }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("todo_widget_configure_dialog"),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Checklist,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = "Configure To Do Widget",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Choose which tasks to display on your Home Screen",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // 1. Tasks option (matches main To Do Tasks view filtering)
        TodoWidgetFilterOptionCard(
          title = "Tasks",
          subtitle = if (tasksCount == 1) {
            "Show unscheduled and due tasks (1 task)"
          } else {
            "Show unscheduled and due tasks ($tasksCount tasks)"
          },
          icon = Icons.Default.Checklist,
          selected = selectedMode == TodoWidgetFilterMode.TASKS,
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            selectedMode = TodoWidgetFilterMode.TASKS
          },
          testTag = "todo_widget_option_tasks",
        )

        // 2. Scheduled option
        TodoWidgetFilterOptionCard(
          title = "Scheduled",
          subtitle = if (scheduledTasksCount == 1) {
            "Show all scheduled tasks (1 task)"
          } else {
            "Show all scheduled tasks ($scheduledTasksCount tasks)"
          },
          icon = Icons.Default.Schedule,
          selected = selectedMode == TodoWidgetFilterMode.SCHEDULED,
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            selectedMode = TodoWidgetFilterMode.SCHEDULED
          },
          testTag = "todo_widget_option_scheduled",
        )

        // 3. Unscheduled option
        TodoWidgetFilterOptionCard(
          title = "Unscheduled",
          subtitle = if (unscheduledTasksCount == 1) {
            "Show all unscheduled tasks (1 task)"
          } else {
            "Show all unscheduled tasks ($unscheduledTasksCount tasks)"
          },
          icon = Icons.AutoMirrored.Filled.FormatListBulleted,
          selected = selectedMode == TodoWidgetFilterMode.UNSCHEDULED,
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            selectedMode = TodoWidgetFilterMode.UNSCHEDULED
          },
          testTag = "todo_widget_option_unscheduled",
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onConfirm(TodoWidgetConfig(filterMode = selectedMode))
        },
        shape = CircleShape,
        modifier = Modifier.testTag("todo_widget_confirm_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Check,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Add Widget")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        shape = CircleShape,
        modifier = Modifier.testTag("todo_widget_cancel_button"),
      ) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun TodoWidgetFilterOptionCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val containerColor = if (selected) {
    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
  } else {
    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
  }
  val borderColor = if (selected) {
    MaterialTheme.colorScheme.primary
  } else {
    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
  }

  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(CircleShape)
          .background(
            if (selected) {
              MaterialTheme.colorScheme.primaryContainer
            } else {
              MaterialTheme.colorScheme.surfaceVariant
            },
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (selected) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          modifier = Modifier.size(18.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Icon(
        imageVector = if (selected) {
          Icons.Default.RadioButtonChecked
        } else {
          Icons.Default.RadioButtonUnchecked
        },
        contentDescription = null,
        tint = if (selected) {
          MaterialTheme.colorScheme.primary
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier.size(20.dp),
      )
    }
  }
}
