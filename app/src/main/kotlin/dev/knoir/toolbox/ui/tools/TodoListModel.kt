package dev.knoir.toolbox.ui.tools

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

const val TODO_ROOT_FOLDER_NAME = "ToDo"
const val TODO_ROOT_DISPLAY_PATH = "/ToDo"
const val TODO_LIST_TEXT_FILE_NAME = "to-do.text"
const val TODO_COMPLETED_TEXT_FILE_NAME = "todo_completed.text"
const val TODO_SAVED_TEXT_FILE_NAME = "todo_saved.text"
private const val TODO_EXTERNAL_STORAGE_DOCUMENTS_AUTHORITY = "com.android.externalstorage.documents"

/**
 * Represents a scoped storage folder used by the To Do tool (defaulting to `/ToDo` in root storage).
 */
data class TodoFolder(
  val folderName: String = TODO_ROOT_FOLDER_NAME,
  val displayPath: String = TODO_ROOT_DISPLAY_PATH,
  val treeUri: String? = null,
  val customAbsolutePath: String? = null,
) {
  val folderPath: String get() = displayPath
  val pillLabel: String get() = folderName
}

val DEFAULT_TODO_SCOPED_FOLDER = TodoFolder(
  folderName = TODO_ROOT_FOLDER_NAME,
  displayPath = TODO_ROOT_DISPLAY_PATH,
)

/**
 * Generates a date key formatted as YYYY-MM-DD for midnight reset comparison.
 */
fun getTodayDateKey(timeMillis: Long = System.currentTimeMillis()): String {
  val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  return sdf.format(Date(timeMillis))
}

/**
 * Represents a single subtask (with optional nested child [subtasks]) within a [TodoItem].
 * In `.text` files, nested subtasks use tab indentation (`"\t".repeat(indentLevel)`)
 * with `- <title>` for uncompleted items and `+ <title>` for completed items.
 */
data class TodoSubTask(
  val id: String = UUID.randomUUID().toString(),
  val title: String,
  val isCompleted: Boolean = false,
  val subtasks: List<TodoSubTask> = emptyList(),
) {
  /**
   * Internal `.text` list marker: `-` when uncompleted, `+` when completed.
   */
  val textPrefix: Char
    get() = if (isCompleted) '+' else '-'

  /**
   * Formats this subtask and any nested [subtasks] into tab-indented `.text` lines.
   * Each level of nesting uses 1 tab (`"\t".repeat(indentLevel)`).
   */
  fun toText(indentLevel: Int = 1): String {
    val indent = "\t".repeat(indentLevel.coerceAtLeast(0))
    val selfLine = "$indent$textPrefix ${title.trim()}"
    val validChildren = subtasks.filter { it.title.isNotBlank() }
    if (validChildren.isEmpty()) return selfLine
    val childLines = validChildren.map { it.toText(indentLevel + 1) }
    return (listOf(selfLine) + childLines).joinToString("\n")
  }

  fun toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("isCompleted", isCompleted)
    if (subtasks.isNotEmpty()) {
      val childrenArray = JSONArray()
      subtasks.forEach { childrenArray.put(it.toJson()) }
      put("subtasks", childrenArray)
    }
    put("text", toText(indentLevel = 1))
  }

  companion object {
    fun fromJson(json: JSONObject): TodoSubTask {
      val childrenList = mutableListOf<TodoSubTask>()
      val childrenArray = json.optJSONArray("subtasks")
      if (childrenArray != null) {
        for (i in 0 until childrenArray.length()) {
          val childObj = childrenArray.optJSONObject(i)
          if (childObj != null) {
            childrenList.add(fromJson(childObj))
          }
        }
      }
      return TodoSubTask(
        id = json.optString("id", UUID.randomUUID().toString()),
        title = json.optString("title", ""),
        isCompleted = json.optBoolean("isCompleted", false),
        subtasks = childrenList,
      )
    }
  }
}

data class FlattenedTodoSubTask(
  val subtask: TodoSubTask,
  val depth: Int,
)

fun flattenTodoSubTasks(
  subtasks: List<TodoSubTask>,
  depth: Int = 0,
): List<FlattenedTodoSubTask> {
  if (subtasks.isEmpty()) return emptyList()
  val result = mutableListOf<FlattenedTodoSubTask>()
  for (sub in subtasks) {
    result.add(FlattenedTodoSubTask(sub, depth))
    if (sub.subtasks.isNotEmpty()) {
      result.addAll(flattenTodoSubTasks(sub.subtasks, depth + 1))
    }
  }
  return result
}

/**
 * Supported recurrence units for Google Calendar-style recurring tasks and relative schedule presets.
 */
enum class TodoRecurrenceUnit(
  val calendarField: Int,
  val singularLabel: String,
  val pluralLabel: String,
) {
  MINUTE(Calendar.MINUTE, "minute", "minutes"),
  HOUR(Calendar.HOUR_OF_DAY, "hour", "hours"),
  DAY(Calendar.DAY_OF_YEAR, "day", "days"),
  WEEK(Calendar.WEEK_OF_YEAR, "week", "weeks"),
  MONTH(Calendar.MONTH, "month", "months"),
  YEAR(Calendar.YEAR, "year", "years"),
  WEEKDAYS(Calendar.DAY_OF_YEAR, "weekday", "weekdays"),
  ;

  companion object {
    fun fromCalendarField(field: Int): TodoRecurrenceUnit = when (field) {
      Calendar.MINUTE -> MINUTE
      Calendar.HOUR_OF_DAY, Calendar.HOUR -> HOUR
      Calendar.DAY_OF_YEAR, Calendar.DAY_OF_MONTH, Calendar.DATE -> DAY
      Calendar.WEEK_OF_YEAR, Calendar.WEEK_OF_MONTH -> WEEK
      Calendar.MONTH -> MONTH
      Calendar.YEAR -> YEAR
      else -> DAY
    }

    fun fromNameOrNull(name: String?): TodoRecurrenceUnit? {
      if (name.isNullOrBlank()) return null
      return entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
  }
}

/**
 * Defines how a recurring task repeats upon task completion.
 */
data class TodoRecurrenceRule(
  val interval: Int = 1,
  val unit: TodoRecurrenceUnit = TodoRecurrenceUnit.DAY,
  val presetLabel: String? = null,
  val daysOfWeek: Set<Int> = emptySet(),
  val monthlyMode: CustomRecurrenceMonthlyMode = CustomRecurrenceMonthlyMode.DAY_OF_MONTH,
  val monthlyOrdinal: Int? = null,
  val monthlyDayOfWeek: Int? = null,
  val endMode: RecurrenceEndMode = RecurrenceEndMode.NEVER,
  val endDateKey: String? = null,
  val maxOccurrences: Int? = null,
  val completedOccurrences: Int = 0,
  val isExplicitCustom: Boolean = false,
) {
  val normalizedDaysOfWeek: List<Int>
    get() = daysOfWeek.filter { it in Calendar.SUNDAY..Calendar.SATURDAY }.distinct().sorted()

  val isCustomConfigured: Boolean
    get() = isExplicitCustom ||
      normalizedDaysOfWeek.isNotEmpty() ||
      monthlyMode != CustomRecurrenceMonthlyMode.DAY_OF_MONTH ||
      endMode != RecurrenceEndMode.NEVER

  /**
   * Computes the next scheduled timestamp starting from [fromMillis] (typically completion time).
   */
  fun nextScheduledAtMillis(fromMillis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = fromMillis }
    val safeInterval = interval.coerceAtLeast(1)
    when {
      unit == TodoRecurrenceUnit.WEEKDAYS -> {
        var remaining = safeInterval
        while (remaining > 0) {
          cal.add(Calendar.DAY_OF_YEAR, 1)
          val dow = cal.get(Calendar.DAY_OF_WEEK)
          if (dow != Calendar.SATURDAY && dow != Calendar.SUNDAY) {
            remaining--
          }
        }
      }
      unit == TodoRecurrenceUnit.WEEK && normalizedDaysOfWeek.isNotEmpty() -> {
        val sortedDays = normalizedDaysOfWeek
        val currentDow = cal.get(Calendar.DAY_OF_WEEK)
        val nextInSameWeek = sortedDays.firstOrNull { it > currentDow }
        if (nextInSameWeek != null) {
          cal.add(Calendar.DAY_OF_YEAR, nextInSameWeek - currentDow)
        } else {
          val daysSinceSunday = (currentDow - Calendar.SUNDAY).coerceIn(0, 6)
          val daysToTargetWeekSunday = (safeInterval * 7) - daysSinceSunday
          val targetOffsetFromSunday = sortedDays.first() - Calendar.SUNDAY
          cal.add(Calendar.DAY_OF_YEAR, daysToTargetWeekSunday + targetOffsetFromSunday)
        }
      }
      unit == TodoRecurrenceUnit.MONTH && monthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY -> {
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val startDay = CalendarDay.fromCalendar(cal)
        val ord = monthlyOrdinal ?: CustomRecurrenceEngine.weekdayOrdinalInMonth(startDay)
        val dow = monthlyDayOfWeek ?: startDay.dayOfWeek
        var probe = CalendarDay(startDay.year, startDay.month, 1).plusMonths(safeInterval)
        var resolvedDay: CalendarDay? = null
        repeat(12) {
          val dom = CustomRecurrenceEngine.resolveMonthlyWeekdayDay(probe.year, probe.month, dow, ord)
          if (dom != null) {
            resolvedDay = CalendarDay(probe.year, probe.month, dom)
            return@repeat
          }
          probe = CalendarDay(probe.year, probe.month, 1).plusMonths(safeInterval)
        }
        if (resolvedDay != null) {
          return resolvedDay.withTime(hour, minute)
        }
        cal.add(Calendar.MONTH, safeInterval)
      }
      else -> {
        cal.add(unit.calendarField, safeInterval)
      }
    }
    return cal.timeInMillis
  }

  /**
   * Computes the next scheduled timestamp after completing [task] at [nowMillis], preserving the
   * task's scheduled `(hourOfDay, minute)` for daily, weekly, weekday, monthly, and yearly rules
   * while stepping forward from [TodoItem.scheduledAtMillis] until strictly `> nowMillis`.
   */
  fun nextOccurrenceForTaskCompletion(
    task: TodoItem,
    nowMillis: Long = System.currentTimeMillis(),
  ): Long {
    val scheduledAt = task.scheduledAtMillis ?: return nextScheduledAtMillis(nowMillis)
    if (unit == TodoRecurrenceUnit.MINUTE || unit == TodoRecurrenceUnit.HOUR) {
      val baseMillis = maxOf(nowMillis, scheduledAt)
      return nextScheduledAtMillis(baseMillis)
    }
    val isRelativeDurationPreset = !isCustomConfigured &&
      !presetLabel.isNullOrBlank() &&
      presetLabel !in setOf("1 day", "1 wk", "1 mo")
    if (isRelativeDurationPreset) {
      val baseMillis = maxOf(nowMillis, scheduledAt)
      return nextScheduledAtMillis(baseMillis)
    }

    val schedCal = Calendar.getInstance().apply { timeInMillis = scheduledAt }
    val schedHour = schedCal.get(Calendar.HOUR_OF_DAY)
    val schedMin = schedCal.get(Calendar.MINUTE)
    val startAnchorDay = CalendarDay.fromCalendar(schedCal)
    val anchoredStartMillis = startAnchorDay.withTime(schedHour, schedMin)
    val safeInterval = interval.coerceAtLeast(1)

    return when {
      unit == TodoRecurrenceUnit.DAY -> {
        var stepCount = 1
        if (nowMillis > anchoredStartMillis) {
          val approxDays = ((nowMillis - anchoredStartMillis) / 86_400_000L).toInt()
          val skippedCycles = (approxDays / safeInterval) - 1
          if (skippedCycles > 0) {
            stepCount += skippedCycles
          }
        }
        var candidate = startAnchorDay.plusDays(safeInterval * stepCount).withTime(schedHour, schedMin)
        while (candidate <= nowMillis) {
          stepCount++
          candidate = startAnchorDay.plusDays(safeInterval * stepCount).withTime(schedHour, schedMin)
        }
        candidate
      }
      unit == TodoRecurrenceUnit.WEEK && normalizedDaysOfWeek.isEmpty() -> {
        val stepDays = safeInterval * 7
        var stepCount = 1
        if (nowMillis > anchoredStartMillis) {
          val approxDays = ((nowMillis - anchoredStartMillis) / 86_400_000L).toInt()
          val skippedCycles = (approxDays / stepDays) - 1
          if (skippedCycles > 0) {
            stepCount += skippedCycles
          }
        }
        var candidate = startAnchorDay.plusDays(stepDays * stepCount).withTime(schedHour, schedMin)
        while (candidate <= nowMillis) {
          stepCount++
          candidate = startAnchorDay.plusDays(stepDays * stepCount).withTime(schedHour, schedMin)
        }
        candidate
      }
      unit == TodoRecurrenceUnit.MONTH && monthlyMode == CustomRecurrenceMonthlyMode.DAY_OF_MONTH -> {
        var stepCount = 1
        if (nowMillis > anchoredStartMillis) {
          val nowDay = CalendarDay.fromMillis(nowMillis)
          val monthsDiff = (nowDay.year - startAnchorDay.year) * 12 + (nowDay.month - startAnchorDay.month)
          val skippedCycles = (monthsDiff / safeInterval) - 1
          if (skippedCycles > 0) {
            stepCount += skippedCycles
          }
        }
        var candidate = startAnchorDay.plusMonths(safeInterval * stepCount).withTime(schedHour, schedMin)
        while (candidate <= nowMillis) {
          stepCount++
          candidate = startAnchorDay.plusMonths(safeInterval * stepCount).withTime(schedHour, schedMin)
        }
        candidate
      }
      unit == TodoRecurrenceUnit.YEAR -> {
        var stepCount = 1
        if (nowMillis > anchoredStartMillis) {
          val nowDay = CalendarDay.fromMillis(nowMillis)
          val yearsDiff = nowDay.year - startAnchorDay.year
          val skippedCycles = (yearsDiff / safeInterval) - 1
          if (skippedCycles > 0) {
            stepCount += skippedCycles
          }
        }
        fun yearCandidate(cycles: Int): Long {
          val cal = Calendar.getInstance().apply {
            timeInMillis = anchoredStartMillis
            add(Calendar.YEAR, safeInterval * cycles)
          }
          return CalendarDay.fromCalendar(cal).withTime(schedHour, schedMin)
        }
        var candidate = yearCandidate(stepCount)
        while (candidate <= nowMillis) {
          stepCount++
          candidate = yearCandidate(stepCount)
        }
        candidate
      }
      else -> {
        var cursor = anchoredStartMillis
        if (
          unit == TodoRecurrenceUnit.WEEKDAYS &&
          safeInterval == 1 &&
          nowMillis - cursor > 30L * 86_400_000L
        ) {
          cursor = CalendarDay.fromMillis(nowMillis).plusDays(-1).withTime(schedHour, schedMin)
        }
        var candidate = CalendarDay.fromMillis(nextScheduledAtMillis(cursor)).withTime(schedHour, schedMin)
        var guard = 0
        while (candidate <= nowMillis && guard < 10_000) {
          candidate = CalendarDay.fromMillis(nextScheduledAtMillis(candidate)).withTime(schedHour, schedMin)
          guard++
        }
        candidate
      }
    }
  }

  /**
   * Aligns [currentStartMillis] when applying a custom recurrence rule in the schedule panel so
   * weekday/monthly-weekday selections land on their first matching date while keeping the chosen time.
   */
  fun alignStartMillisForSchedule(
    currentStartMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = currentStartMillis }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    val anchorDay = CalendarDay.fromMillis(currentStartMillis)
    return when {
      unit == TodoRecurrenceUnit.WEEK && normalizedDaysOfWeek.isNotEmpty() -> {
        val matchedDay = CustomRecurrenceEngine.firstMatchingDayOnOrAfter(
          anchorDay = anchorDay,
          rule = toCustomRecurrenceRule(anchorDay),
        )
        matchedDay.withTime(hour, minute)
      }
      unit == TodoRecurrenceUnit.MONTH && monthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY -> {
        val matchedDay = CustomRecurrenceEngine.firstMatchingDayOnOrAfter(
          anchorDay = anchorDay,
          rule = toCustomRecurrenceRule(anchorDay),
        )
        matchedDay.withTime(hour, minute)
      }
      currentStartMillis <= nowMillis -> nextScheduledAtMillis(nowMillis)
      else -> currentStartMillis
    }
  }

  /**
   * Returns `true` if the recurring task should schedule another occurrence at [nextScheduledMillis]
   * after reaching [nextCompletedOccurrences] completions; `false` once `ON_DATE` or `AFTER_OCCURRENCES` ends.
   */
  fun shouldContinueRecurring(
    nextScheduledMillis: Long,
    nextCompletedOccurrences: Int,
  ): Boolean {
    when (endMode) {
      RecurrenceEndMode.NEVER -> return true
      RecurrenceEndMode.AFTER_OCCURRENCES -> {
        val maxCount = (maxOccurrences ?: 1).coerceAtLeast(1)
        return nextCompletedOccurrences < maxCount
      }
      RecurrenceEndMode.ON_DATE -> {
        val endDay = CalendarDay.fromDateKeyOrNull(endDateKey) ?: return true
        return CalendarDay.fromMillis(nextScheduledMillis) <= endDay
      }
    }
  }

  fun toCustomRecurrenceRule(
    anchorDay: CalendarDay,
    adjustRemainingOccurrences: Boolean = false,
  ): CustomRecurrenceRule {
    val freq = when (unit) {
      TodoRecurrenceUnit.MINUTE -> CustomRecurrenceFrequency.MINUTE
      TodoRecurrenceUnit.HOUR -> CustomRecurrenceFrequency.HOUR
      TodoRecurrenceUnit.DAY -> CustomRecurrenceFrequency.DAY
      TodoRecurrenceUnit.WEEK -> CustomRecurrenceFrequency.WEEK
      TodoRecurrenceUnit.WEEKDAYS -> CustomRecurrenceFrequency.WEEK
      TodoRecurrenceUnit.MONTH -> CustomRecurrenceFrequency.MONTH
      TodoRecurrenceUnit.YEAR -> CustomRecurrenceFrequency.YEAR
    }
    val resolvedDays = when {
      unit == TodoRecurrenceUnit.WEEKDAYS -> CustomRecurrenceEngine.WEEKDAY_DAYS_SET
      unit == TodoRecurrenceUnit.WEEK -> normalizedDaysOfWeek.toSet().ifEmpty { setOf(anchorDay.dayOfWeek) }
      else -> emptySet()
    }
    val resolvedMaxOccurrences = if (endMode == RecurrenceEndMode.AFTER_OCCURRENCES) {
      val total = (maxOccurrences ?: 1).coerceIn(1, 999)
      if (adjustRemainingOccurrences) {
        (total - completedOccurrences).coerceAtLeast(1)
      } else {
        total
      }
    } else {
      null
    }
    return CustomRecurrenceRule(
      interval = interval.coerceIn(1, 999),
      frequency = freq,
      daysOfWeek = resolvedDays,
      monthlyMode = monthlyMode,
      monthlyOrdinal = monthlyOrdinal,
      monthlyDayOfWeek = monthlyDayOfWeek,
      endMode = endMode,
      endDateKey = endDateKey,
      maxOccurrences = resolvedMaxOccurrences,
    )
  }

  fun toCalendarRecurrencePair(
    anchorDay: CalendarDay,
  ): Pair<CalendarRecurrence, CustomRecurrenceRule?> {
    if (unit == TodoRecurrenceUnit.MINUTE || unit == TodoRecurrenceUnit.HOUR) {
      return CalendarRecurrence.NONE to null
    }
    if (
      endMode == RecurrenceEndMode.AFTER_OCCURRENCES &&
      completedOccurrences >= (maxOccurrences ?: 1).coerceAtLeast(1)
    ) {
      return CalendarRecurrence.NONE to null
    }
    if (
      endMode == RecurrenceEndMode.NEVER &&
      normalizedDaysOfWeek.isEmpty() &&
      monthlyMode == CustomRecurrenceMonthlyMode.DAY_OF_MONTH
    ) {
      when {
        unit == TodoRecurrenceUnit.DAY && interval == 1 -> return CalendarRecurrence.DAILY to null
        unit == TodoRecurrenceUnit.WEEK && interval == 1 -> return CalendarRecurrence.WEEKLY to null
        unit == TodoRecurrenceUnit.WEEK && interval == 2 -> return CalendarRecurrence.BIWEEKLY to null
        unit == TodoRecurrenceUnit.WEEKDAYS && interval == 1 -> return CalendarRecurrence.WEEKDAYS to null
        unit == TodoRecurrenceUnit.MONTH && interval == 1 -> return CalendarRecurrence.MONTHLY to null
        unit == TodoRecurrenceUnit.YEAR && interval == 1 -> return CalendarRecurrence.YEARLY to null
      }
    }
    return CalendarRecurrence.NONE to toCustomRecurrenceRule(
      anchorDay = anchorDay,
      adjustRemainingOccurrences = true,
    )
  }

  fun formatLabel(anchorDay: CalendarDay? = null): String {
    if (isCustomConfigured) {
      return toCustomRecurrenceRule(anchorDay ?: CalendarDay.today()).formatLabel(anchorDay)
    }
    if (unit == TodoRecurrenceUnit.WEEKDAYS) {
      return if (interval <= 1) "Every weekday (Mon–Fri)" else "Every $interval weekdays"
    }
    if (!presetLabel.isNullOrBlank()) {
      return "Every $presetLabel"
    }
    val safeInterval = interval.coerceAtLeast(1)
    return if (safeInterval == 1) {
      when (unit) {
        TodoRecurrenceUnit.MINUTE -> "Every minute"
        TodoRecurrenceUnit.HOUR -> "Hourly"
        TodoRecurrenceUnit.DAY -> "Daily"
        TodoRecurrenceUnit.WEEK -> "Weekly"
        TodoRecurrenceUnit.MONTH -> "Monthly"
        TodoRecurrenceUnit.YEAR -> "Yearly"
        TodoRecurrenceUnit.WEEKDAYS -> "Every weekday (Mon–Fri)"
      }
    } else {
      "Every $safeInterval ${unit.pluralLabel}"
    }
  }

  fun formatShortLabel(anchorDay: CalendarDay? = null): String {
    if (isCustomConfigured) {
      return toCustomRecurrenceRule(anchorDay ?: CalendarDay.today()).formatShortLabel(anchorDay)
    }
    if (unit == TodoRecurrenceUnit.WEEKDAYS) {
      return "Weekdays"
    }
    if (!presetLabel.isNullOrBlank()) {
      return "Every $presetLabel"
    }
    val safeInterval = interval.coerceAtLeast(1)
    return if (safeInterval == 1) {
      when (unit) {
        TodoRecurrenceUnit.MINUTE -> "Every 1 min"
        TodoRecurrenceUnit.HOUR -> "Hourly"
        TodoRecurrenceUnit.DAY -> "Daily"
        TodoRecurrenceUnit.WEEK -> "Weekly"
        TodoRecurrenceUnit.MONTH -> "Monthly"
        TodoRecurrenceUnit.YEAR -> "Yearly"
        TodoRecurrenceUnit.WEEKDAYS -> "Weekdays"
      }
    } else {
      "Every $safeInterval ${unit.pluralLabel}"
    }
  }

  fun toJson(): JSONObject = JSONObject().apply {
    put("interval", interval.coerceAtLeast(1))
    put("unit", unit.name)
    if (!presetLabel.isNullOrBlank()) {
      put("presetLabel", presetLabel)
    }
    if (normalizedDaysOfWeek.isNotEmpty()) {
      val arr = JSONArray()
      normalizedDaysOfWeek.forEach { arr.put(it) }
      put("daysOfWeek", arr)
    }
    if (monthlyMode != CustomRecurrenceMonthlyMode.DAY_OF_MONTH) {
      put("monthlyMode", monthlyMode.name)
    }
    if (monthlyOrdinal != null) {
      put("monthlyOrdinal", monthlyOrdinal)
    }
    if (monthlyDayOfWeek != null) {
      put("monthlyDayOfWeek", monthlyDayOfWeek)
    }
    if (endMode != RecurrenceEndMode.NEVER) {
      put("endMode", endMode.name)
    }
    if (!endDateKey.isNullOrBlank()) {
      put("endDateKey", endDateKey)
    }
    if (maxOccurrences != null) {
      put("maxOccurrences", maxOccurrences.coerceAtLeast(1))
    }
    if (completedOccurrences > 0) {
      put("completedOccurrences", completedOccurrences)
    }
    if (isExplicitCustom) {
      put("isExplicitCustom", true)
    }
  }

  companion object {
    val DAILY = TodoRecurrenceRule(interval = 1, unit = TodoRecurrenceUnit.DAY, presetLabel = "1 day")
    val WEEKLY = TodoRecurrenceRule(interval = 1, unit = TodoRecurrenceUnit.WEEK, presetLabel = "1 wk")
    val MONTHLY = TodoRecurrenceRule(interval = 1, unit = TodoRecurrenceUnit.MONTH, presetLabel = "1 mo")
    val YEARLY = TodoRecurrenceRule(interval = 1, unit = TodoRecurrenceUnit.YEAR)
    val WEEKDAYS = TodoRecurrenceRule(interval = 1, unit = TodoRecurrenceUnit.WEEKDAYS)

    fun fromPreset(label: String, calendarField: Int, amount: Int): TodoRecurrenceRule {
      return TodoRecurrenceRule(
        interval = amount.coerceAtLeast(1),
        unit = TodoRecurrenceUnit.fromCalendarField(calendarField),
        presetLabel = label,
      )
    }

    fun fromCustomRecurrenceRule(rule: CustomRecurrenceRule): TodoRecurrenceRule {
      val unit = when (rule.frequency) {
        CustomRecurrenceFrequency.MINUTE -> TodoRecurrenceUnit.MINUTE
        CustomRecurrenceFrequency.HOUR -> TodoRecurrenceUnit.HOUR
        CustomRecurrenceFrequency.DAY -> TodoRecurrenceUnit.DAY
        CustomRecurrenceFrequency.WEEK -> TodoRecurrenceUnit.WEEK
        CustomRecurrenceFrequency.MONTH -> TodoRecurrenceUnit.MONTH
        CustomRecurrenceFrequency.YEAR -> TodoRecurrenceUnit.YEAR
      }
      return TodoRecurrenceRule(
        interval = rule.safeInterval,
        unit = unit,
        presetLabel = null,
        daysOfWeek = if (unit == TodoRecurrenceUnit.WEEK) rule.normalizedDaysOfWeek.toSet() else emptySet(),
        monthlyMode = if (unit == TodoRecurrenceUnit.MONTH) rule.monthlyMode else CustomRecurrenceMonthlyMode.DAY_OF_MONTH,
        monthlyOrdinal = if (unit == TodoRecurrenceUnit.MONTH) rule.monthlyOrdinal else null,
        monthlyDayOfWeek = if (unit == TodoRecurrenceUnit.MONTH) rule.monthlyDayOfWeek else null,
        endMode = rule.endMode,
        endDateKey = if (rule.endMode == RecurrenceEndMode.ON_DATE) rule.endDateKey else null,
        maxOccurrences = if (rule.endMode == RecurrenceEndMode.AFTER_OCCURRENCES) rule.safeMaxOccurrences else null,
        completedOccurrences = 0,
        isExplicitCustom = true,
      )
    }

    fun fromJson(json: JSONObject?): TodoRecurrenceRule? {
      if (json == null) return null
      val unit = TodoRecurrenceUnit.fromNameOrNull(json.optString("unit", "")) ?: return null
      val interval = json.optInt("interval", 1).coerceAtLeast(1)
      val presetLabel = if (json.has("presetLabel") && !json.isNull("presetLabel")) {
        json.optString("presetLabel").takeIf { it.isNotBlank() }
      } else {
        null
      }
      val days = mutableSetOf<Int>()
      val daysArr = json.optJSONArray("daysOfWeek")
      if (daysArr != null) {
        for (i in 0 until daysArr.length()) {
          val d = daysArr.optInt(i, -1)
          if (d in Calendar.SUNDAY..Calendar.SATURDAY) {
            days.add(d)
          }
        }
      }
      val monthlyMode = CustomRecurrenceMonthlyMode.fromNameOrDefault(json.optString("monthlyMode", ""))
      val monthlyOrdinal = if (json.has("monthlyOrdinal") && !json.isNull("monthlyOrdinal")) {
        json.optInt("monthlyOrdinal")
      } else {
        null
      }
      val monthlyDayOfWeek = if (json.has("monthlyDayOfWeek") && !json.isNull("monthlyDayOfWeek")) {
        json.optInt("monthlyDayOfWeek").takeIf { it in Calendar.SUNDAY..Calendar.SATURDAY }
      } else {
        null
      }
      val endMode = RecurrenceEndMode.fromNameOrDefault(json.optString("endMode", ""))
      val endDateKey = if (json.has("endDateKey") && !json.isNull("endDateKey")) {
        json.optString("endDateKey").takeIf { CalendarDay.fromDateKeyOrNull(it) != null }
      } else {
        null
      }
      val maxOccurrences = if (json.has("maxOccurrences") && !json.isNull("maxOccurrences")) {
        json.optInt("maxOccurrences", 1).coerceAtLeast(1)
      } else {
        null
      }
      val completedOccurrences = json.optInt("completedOccurrences", 0).coerceAtLeast(0)
      val isExplicitCustom = json.optBoolean("isExplicitCustom", false)
      return TodoRecurrenceRule(
        interval = interval,
        unit = unit,
        presetLabel = presetLabel,
        daysOfWeek = days,
        monthlyMode = monthlyMode,
        monthlyOrdinal = monthlyOrdinal,
        monthlyDayOfWeek = monthlyDayOfWeek,
        endMode = endMode,
        endDateKey = endDateKey,
        maxOccurrences = maxOccurrences,
        completedOccurrences = completedOccurrences,
        isExplicitCustom = isExplicitCustom,
      )
    }
  }
}

/**
 * Single relative schedule quick-preset pill option inside [TodoSchedulePresetGroup].
 */
data class TodoSchedulePresetOption(
  val label: String,
  val calendarField: Int,
  val amount: Int,
) {
  fun toPresetRule(): TodoRecurrenceRule =
    TodoRecurrenceRule.fromPreset(label = label, calendarField = calendarField, amount = amount)
}

/**
 * Grouped horizontally scrollable schedule quick-preset row in the To Do schedule panel.
 */
data class TodoSchedulePresetGroup(
  val id: String,
  val title: String,
  val presets: List<TodoSchedulePresetOption>,
)

val TODO_SCHEDULE_PRESET_GROUPS: List<TodoSchedulePresetGroup> = listOf(
  TodoSchedulePresetGroup(
    id = "minutes_hours",
    title = "Minutes / Hours",
    presets = listOf(
      TodoSchedulePresetOption("15 min", Calendar.MINUTE, 15),
      TodoSchedulePresetOption("20 min", Calendar.MINUTE, 20),
      TodoSchedulePresetOption("30 min", Calendar.MINUTE, 30),
      TodoSchedulePresetOption("1 hr", Calendar.HOUR_OF_DAY, 1),
      TodoSchedulePresetOption("2 hr", Calendar.HOUR_OF_DAY, 2),
      TodoSchedulePresetOption("4 hr", Calendar.HOUR_OF_DAY, 4),
    ),
  ),
  TodoSchedulePresetGroup(
    id = "days_weeks",
    title = "Days / Weeks",
    presets = listOf(
      TodoSchedulePresetOption("1 day", Calendar.DAY_OF_YEAR, 1),
      TodoSchedulePresetOption("3 days", Calendar.DAY_OF_YEAR, 3),
      TodoSchedulePresetOption("5 days", Calendar.DAY_OF_YEAR, 5),
      TodoSchedulePresetOption("1 wk", Calendar.WEEK_OF_YEAR, 1),
      TodoSchedulePresetOption("2 wks", Calendar.WEEK_OF_YEAR, 2),
      TodoSchedulePresetOption("3 wks", Calendar.WEEK_OF_YEAR, 3),
    ),
  ),
  TodoSchedulePresetGroup(
    id = "months",
    title = "Months",
    presets = listOf(
      TodoSchedulePresetOption("1 mo", Calendar.MONTH, 1),
      TodoSchedulePresetOption("2 mo", Calendar.MONTH, 2),
      TodoSchedulePresetOption("3 mo", Calendar.MONTH, 3),
      TodoSchedulePresetOption("4 mo", Calendar.MONTH, 4),
      TodoSchedulePresetOption("6 mo", Calendar.MONTH, 6),
    ),
  ),
)

/**
 * Quick repeat preset options shown in the To Do schedule panel:
 * `[ Does not repeat, Daily, Weekly, Monthly, Custom ]`.
 */
enum class TodoRepeatQuickPreset(
  val label: String,
  val builtInRule: TodoRecurrenceRule?,
) {
  DOES_NOT_REPEAT("Does not repeat", null),
  DAILY("Daily", TodoRecurrenceRule.DAILY),
  WEEKLY("Weekly", TodoRecurrenceRule.WEEKLY),
  MONTHLY("Monthly", TodoRecurrenceRule.MONTHLY),
  CUSTOM("Custom", null),
  ;

  companion object {
    fun activePresetFor(rule: TodoRecurrenceRule?): TodoRepeatQuickPreset {
      if (rule == null) return DOES_NOT_REPEAT
      if (!rule.isCustomConfigured && rule.interval == 1) {
        when (rule.unit) {
          TodoRecurrenceUnit.DAY -> return DAILY
          TodoRecurrenceUnit.WEEK -> return WEEKLY
          TodoRecurrenceUnit.MONTH -> return MONTHLY
          else -> Unit
        }
      }
      return CUSTOM
    }
  }
}

/**
 * Represents a single todo task, optionally containing subtasks, notes, and a scheduled date/time range.
 */
data class TodoItem(
  val id: String = UUID.randomUUID().toString(),
  val title: String,
  val notes: String = "",
  val subtasks: List<TodoSubTask> = emptyList(),
  val isSubtasksCollapsed: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val scheduledAtMillis: Long? = null,
  val scheduledEndMillis: Long? = null,
  val notifiedAtScheduleMillis: Long? = null,
  val dismissedNotificationAtScheduleMillis: Long? = null,
  val recurrenceRule: TodoRecurrenceRule? = null,
) {
  val isScheduled: Boolean
    get() = scheduledAtMillis != null

  val isRecurring: Boolean
    get() = recurrenceRule != null

  fun isVisibleInMainTasksView(
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean = scheduledAtMillis == null || isDue(nowMillis)

  fun isDue(nowMillis: Long = System.currentTimeMillis()): Boolean =
    scheduledAtMillis != null && nowMillis >= scheduledAtMillis

  fun isNotificationDismissedForCurrentSchedule(): Boolean =
    scheduledAtMillis != null && dismissedNotificationAtScheduleMillis == scheduledAtMillis

  fun shouldTriggerNotification(nowMillis: Long = System.currentTimeMillis()): Boolean =
    scheduledAtMillis != null &&
      nowMillis >= scheduledAtMillis &&
      notifiedAtScheduleMillis != scheduledAtMillis &&
      dismissedNotificationAtScheduleMillis != scheduledAtMillis

  fun hasActiveDueNotification(nowMillis: Long = System.currentTimeMillis()): Boolean =
    scheduledAtMillis != null &&
      nowMillis >= scheduledAtMillis &&
      notifiedAtScheduleMillis == scheduledAtMillis &&
      dismissedNotificationAtScheduleMillis != scheduledAtMillis

  /**
   * Builds the notification body from the note's contents (notes text and/or subtasks).
   */
  fun buildNotificationContent(): String {
    val parts = mutableListOf<String>()
    val trimmedNotes = notes.trim()
    if (trimmedNotes.isNotEmpty()) {
      parts.add(trimmedNotes)
    }
    val flattened = flattenTodoSubTasks(subtasks)
    if (flattened.isNotEmpty()) {
      val subtasksText = flattened.joinToString("\n") { (sub, depth) ->
        val indent = "  ".repeat(depth.coerceAtLeast(0))
        val prefix = if (sub.isCompleted) "✓" else "•"
        "$indent$prefix ${sub.title}"
      }
      parts.add(subtasksText)
    }
    if (parts.isEmpty()) {
      val scheduleText = scheduledAtMillis?.let {
        TodoListEngine.formatScheduleLabel(it, scheduledEndMillis)
      }
      return if (scheduleText != null) {
        "$title ($scheduleText)"
      } else {
        title
      }
    }
    return parts.joinToString("\n")
  }

  /**
   * Formats this task and its nested [subtasks] into tab-indented `.text` lines:
   * - `- <title>` at indent 0 when [isCompleted] is `false`, or `+ <title>` when [isCompleted] is `true`.
   * - Nested subtasks indented by 1 tab per level (`"\t".repeat(level)`), using `-` for uncompleted
   *   and `+` for completed subtasks.
   */
  fun toText(isCompleted: Boolean = false): String =
    TodoListEngine.formatTaskToText(this, isCompleted = isCompleted)

  fun toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("notes", notes)
    val subtasksArray = JSONArray()
    subtasks.forEach { subtasksArray.put(it.toJson()) }
    put("subtasks", subtasksArray)
    put("text", toText(isCompleted = false))
    put("format", NOTES_FILE_EXTENSION)
    put("isSubtasksCollapsed", isSubtasksCollapsed)
    put("createdAt", createdAt)
    if (scheduledAtMillis != null) {
      put("scheduledAtMillis", scheduledAtMillis)
    }
    if (scheduledEndMillis != null) {
      put("scheduledEndMillis", scheduledEndMillis)
    }
    if (notifiedAtScheduleMillis != null) {
      put("notifiedAtScheduleMillis", notifiedAtScheduleMillis)
    }
    if (dismissedNotificationAtScheduleMillis != null) {
      put("dismissedNotificationAtScheduleMillis", dismissedNotificationAtScheduleMillis)
    }
    if (recurrenceRule != null) {
      put("recurrenceRule", recurrenceRule.toJson())
    }
  }

  companion object {
    fun fromText(
      rawText: String,
      id: String = UUID.randomUUID().toString(),
      nowMs: Long = System.currentTimeMillis(),
    ): TodoItem = TodoListEngine.parseTaskFromText(
      rawText = rawText,
      id = id,
      nowMs = nowMs,
    )

    fun fromJson(json: JSONObject): TodoItem {
      val subtasksList = mutableListOf<TodoSubTask>()
      val hasSubtasksKey = json.has("subtasks")
      if (hasSubtasksKey) {
        val array = json.optJSONArray("subtasks")
        if (array != null) {
          for (i in 0 until array.length()) {
            val subObj = array.optJSONObject(i)
            if (subObj != null) {
              subtasksList.add(TodoSubTask.fromJson(subObj))
            }
          }
        }
      }
      val scheduledAt = if (json.has("scheduledAtMillis") && !json.isNull("scheduledAtMillis")) {
        json.optLong("scheduledAtMillis")
      } else {
        null
      }
      val scheduledEnd = if (json.has("scheduledEndMillis") && !json.isNull("scheduledEndMillis")) {
        json.optLong("scheduledEndMillis")
      } else {
        null
      }
      val notifiedAt = if (json.has("notifiedAtScheduleMillis") && !json.isNull("notifiedAtScheduleMillis")) {
        json.optLong("notifiedAtScheduleMillis")
      } else {
        null
      }
      val dismissedAt = if (
        json.has("dismissedNotificationAtScheduleMillis") &&
        !json.isNull("dismissedNotificationAtScheduleMillis")
      ) {
        json.optLong("dismissedNotificationAtScheduleMillis")
      } else {
        null
      }
      val recurrence = if (json.has("recurrenceRule") && !json.isNull("recurrenceRule")) {
        TodoRecurrenceRule.fromJson(json.optJSONObject("recurrenceRule"))
      } else {
        null
      }
      val id = json.optString("id", UUID.randomUUID().toString())
      val createdAt = json.optLong("createdAt", System.currentTimeMillis())
      val rawText = json.optString("text", "")
      if (!json.has("title") && !hasSubtasksKey && rawText.isNotBlank()) {
        val parsed = fromText(rawText = rawText, id = id, nowMs = createdAt)
        return parsed.copy(
          notes = json.optString("notes", parsed.notes),
          isSubtasksCollapsed = json.optBoolean("isSubtasksCollapsed", false),
          createdAt = createdAt,
          scheduledAtMillis = scheduledAt,
          scheduledEndMillis = scheduledEnd,
          notifiedAtScheduleMillis = notifiedAt,
          dismissedNotificationAtScheduleMillis = dismissedAt,
          recurrenceRule = recurrence,
        )
      }
      return TodoItem(
        id = id,
        title = json.optString("title", ""),
        notes = json.optString("notes", ""),
        subtasks = subtasksList,
        isSubtasksCollapsed = json.optBoolean("isSubtasksCollapsed", false),
        createdAt = createdAt,
        scheduledAtMillis = scheduledAt,
        scheduledEndMillis = scheduledEnd,
        notifiedAtScheduleMillis = notifiedAt,
        dismissedNotificationAtScheduleMillis = dismissedAt,
        recurrenceRule = recurrence,
      )
    }
  }
}

/**
 * Snapshot of tasks and daily completed counter for undo/redo history.
 */
data class TodoHistorySnapshot(
  val tasks: List<TodoItem>,
  val completedToday: Int,
  val completedTasks: List<TodoItem> = emptyList(),
)

/**
 * Parsed result of reading a `.text` To Do list document containing active tasks (`- `)
 * and completed tasks (`+ `) with nested YAML subtasks.
 */
data class ParsedTodoListText(
  val title: String = "To Do",
  val tasks: List<TodoItem> = emptyList(),
  val completedTasks: List<TodoItem> = emptyList(),
)

/**
 * Repository interface for saving and retrieving tasks in `.text` format in `/ToDo/to-do.text`,
 * scoped storage folder access state, and the daily completed count.
 */
interface TodoListRepository {
  fun loadTasks(): List<TodoItem>
  fun saveTasks(tasks: List<TodoItem>)
  fun getCompletedTodayCount(currentDate: String = getTodayDateKey()): Int
  fun setCompletedTodayCount(count: Int, currentDate: String = getTodayDateKey())
  fun loadCompletedTasks(currentDate: String = getTodayDateKey()): List<TodoItem>
  fun saveCompletedTasks(tasks: List<TodoItem>, currentDate: String = getTodayDateKey())
  fun loadSavedTasks(): List<TodoItem>
  fun saveSavedTasks(tasks: List<TodoItem>)
  fun toText(currentDate: String = getTodayDateKey()): String =
    TodoListEngine.formatTodoListToText(
      tasks = loadTasks(),
      completedTasks = loadCompletedTasks(currentDate),
    )
  fun isTodoFolderAccessGranted(): Boolean = true
  fun setTodoFolderAccessGranted(granted: Boolean) {}
  fun getGrantedFolderPaths(): Set<String> =
    if (isTodoFolderAccessGranted()) setOf(DEFAULT_TODO_SCOPED_FOLDER.displayPath) else emptySet()
  fun setGrantedFolderPaths(paths: Set<String>) {
    setTodoFolderAccessGranted(TodoListEngine.isTodoFolderAccessGranted(paths))
  }
  fun getTodoDirectory(): File? = getTodoTextFile()?.parentFile
  fun getTodoTextFile(): File? = null
}

/**
 * In-memory repository for unit tests, previews, and isolation.
 * When [todoFile] or [todoDirectory] is provided, the whole To Do list is also persisted to
 * and loaded from `to-do.text` in `.text` format.
 */
class InMemoryTodoListRepository(
  initialTasks: List<TodoItem> = emptyList(),
  private var completedDate: String = getTodayDateKey(),
  private var completedCount: Int = 0,
  initialCompletedTasks: List<TodoItem> = emptyList(),
  initialSavedTasks: List<TodoItem> = emptyList(),
  todoFile: File? = null,
  private val todoDirectory: File? = null,
  initialTodoFolderGranted: Boolean = true,
  private val currentDateProvider: () -> String = { getTodayDateKey() },
) : TodoListRepository {
  private val tasks = initialTasks.toMutableList()
  private val completedTasksList = initialCompletedTasks.toMutableList()
  private val savedTasksList = initialSavedTasks.toMutableList()
  private var todoFolderGranted = initialTodoFolderGranted
  private val resolvedTodoFile: File? = when {
    todoFile != null -> if (todoFile.isDirectory) File(todoFile, TODO_LIST_TEXT_FILE_NAME) else todoFile
    todoDirectory != null -> File(todoDirectory, TODO_LIST_TEXT_FILE_NAME)
    else -> null
  }

  init {
    val file = resolvedTodoFile
    if (file != null) {
      if (initialTasks.isNotEmpty() || initialCompletedTasks.isNotEmpty()) {
        TodoListEngine.saveTodoListToTextFile(file, tasks, completedTasksList)
      } else if (file.exists()) {
        val parsed = TodoListEngine.loadTodoListFromTextFile(file)
        tasks.addAll(parsed.tasks)
        completedTasksList.addAll(parsed.completedTasks)
        if (completedCount == 0 && parsed.completedTasks.isNotEmpty()) {
          completedCount = parsed.completedTasks.size
        }
      }
    }
  }

  override fun loadTasks(): List<TodoItem> {
    val file = resolvedTodoFile
    if (file != null && file.exists()) {
      val parsed = TodoListEngine.loadTodoListFromTextFile(
        file = file,
        metadataTasks = tasks.toList(),
        metadataCompletedTasks = completedTasksList.toList(),
      )
      tasks.clear()
      tasks.addAll(parsed.tasks)
    }
    return tasks.toList()
  }

  override fun saveTasks(tasks: List<TodoItem>) {
    this.tasks.clear()
    this.tasks.addAll(tasks)
    val file = resolvedTodoFile
    if (file != null) {
      val activeCompleted = if (completedDate == currentDateProvider()) {
        this.completedTasksList.toList()
      } else {
        emptyList()
      }
      TodoListEngine.saveTodoListToTextFile(file, this.tasks, activeCompleted)
    }
  }

  override fun getCompletedTodayCount(currentDate: String): Int {
    if (completedDate != currentDate) return 0
    val file = resolvedTodoFile
    if (completedCount == 0 && file != null && file.exists()) {
      val parsed = TodoListEngine.loadTodoListFromTextFile(
        file = file,
        metadataTasks = tasks.toList(),
        metadataCompletedTasks = completedTasksList.toList(),
      )
      if (parsed.completedTasks.isNotEmpty()) {
        completedCount = parsed.completedTasks.size
      }
    }
    return completedCount
  }

  override fun setCompletedTodayCount(count: Int, currentDate: String) {
    completedDate = currentDate
    completedCount = maxOf(0, count)
  }

  override fun loadCompletedTasks(currentDate: String): List<TodoItem> {
    if (completedDate != currentDate) return emptyList()
    val file = resolvedTodoFile
    if (file != null && file.exists()) {
      val parsed = TodoListEngine.loadTodoListFromTextFile(
        file = file,
        metadataTasks = tasks.toList(),
        metadataCompletedTasks = completedTasksList.toList(),
      )
      completedTasksList.clear()
      completedTasksList.addAll(parsed.completedTasks)
      if (completedCount == 0 && completedTasksList.isNotEmpty()) {
        completedCount = completedTasksList.size
      }
    }
    return completedTasksList.toList()
  }

  override fun saveCompletedTasks(tasks: List<TodoItem>, currentDate: String) {
    completedDate = currentDate
    completedTasksList.clear()
    completedTasksList.addAll(tasks)
    val file = resolvedTodoFile
    if (file != null) {
      TodoListEngine.saveTodoListToTextFile(file, this.tasks, this.completedTasksList)
    }
  }

  override fun loadSavedTasks(): List<TodoItem> {
    return savedTasksList.toList()
  }

  override fun saveSavedTasks(tasks: List<TodoItem>) {
    savedTasksList.clear()
    savedTasksList.addAll(tasks)
  }

  override fun isTodoFolderAccessGranted(): Boolean = todoFolderGranted

  override fun setTodoFolderAccessGranted(granted: Boolean) {
    todoFolderGranted = granted
  }

  override fun getTodoDirectory(): File? = todoDirectory ?: resolvedTodoFile?.parentFile

  override fun getTodoTextFile(): File? = resolvedTodoFile
}

/**
 * Android [SharedPreferences] and `/ToDo/to-do.text` file-backed repository for the To Do List tool.
 */
class SharedPreferencesTodoListRepository(
  private val sharedPreferences: SharedPreferences,
  todoFile: File? = null,
  private val todoDirectory: File? = null,
  private val hasExplicitTodoFile: Boolean = todoFile != null || todoDirectory != null,
  private val appPrivateRoots: List<File> = emptyList(),
  private val currentDateProvider: () -> String = { getTodayDateKey() },
) : TodoListRepository {

  private val resolvedTodoFile: File? = when {
    todoFile != null -> if (todoFile.isDirectory) File(todoFile, TODO_LIST_TEXT_FILE_NAME) else todoFile
    todoDirectory != null -> File(todoDirectory, TODO_LIST_TEXT_FILE_NAME)
    else -> null
  }

  companion object {
    const val PREFS_NAME = "todo_list_preferences"
    const val KEY_TASKS_JSON = "tasks_json"
    const val KEY_TASKS_TEXT = "tasks_text"
    const val KEY_COMPLETED_TODAY_DATE = "completed_today_date"
    const val KEY_COMPLETED_TODAY_COUNT = "completed_today_count"
    const val KEY_COMPLETED_TASKS_JSON = "completed_tasks_json"
    const val KEY_COMPLETED_TASKS_TEXT = "completed_tasks_text"
    const val KEY_SAVED_TASKS_JSON = "saved_tasks_json"
    const val KEY_SAVED_TASKS_TEXT = "saved_tasks_text"
    const val KEY_TODO_FOLDER_GRANTED = "todo_folder_granted"
    const val KEY_GRANTED_FOLDER_PATHS = "todo_granted_folder_paths"
  }

  constructor(context: Context) : this(
    sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    todoFile = TodoListEngine.getDefaultTodoTextFile(context),
    todoDirectory = TodoListEngine.getDefaultTodoDirectory(context),
    hasExplicitTodoFile = false,
    appPrivateRoots = NotesEngine.resolveAppPrivateRoots(context),
  )

  constructor(context: Context, todoFile: File) : this(
    sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    todoFile = if (todoFile.isDirectory) File(todoFile, TODO_LIST_TEXT_FILE_NAME) else todoFile,
    todoDirectory = if (todoFile.isDirectory) todoFile else todoFile.parentFile,
    hasExplicitTodoFile = true,
    appPrivateRoots = NotesEngine.resolveAppPrivateRoots(context),
  )

  private fun parseTasksJson(jsonString: String?): List<TodoItem> {
    if (jsonString.isNullOrBlank()) return emptyList()
    return try {
      val array = JSONArray(jsonString)
      val list = mutableListOf<TodoItem>()
      for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i)
        if (obj != null) {
          list.add(TodoItem.fromJson(obj))
        }
      }
      list
    } catch (_: Exception) {
      emptyList()
    }
  }

  override fun loadTasks(): List<TodoItem> {
    val jsonString = sharedPreferences.getString(KEY_TASKS_JSON, null)
    val textString = sharedPreferences.getString(KEY_TASKS_TEXT, null)
    val file = resolvedTodoFile

    if (jsonString == null && textString == null) {
      if (file != null) {
        if (hasExplicitTodoFile || isTodoFolderAccessGranted()) {
          if (file.exists()) {
            return TodoListEngine.loadTodoListFromTextFile(file).tasks
          }
        } else if (!hasExplicitTodoFile && file.exists() && NotesEngine.isInsideAppPrivateStorage(file, appPrivateRoots)) {
          // Only remove stale managed to-do.text inside app-private fallback storage; never delete external user files!
          try {
            file.delete()
          } catch (_: Throwable) {}
        }
      }
      return emptyList()
    }

    val todayKey = currentDateProvider()
    val savedCompletedDate = sharedPreferences.getString(KEY_COMPLETED_TODAY_DATE, null)
    val metadataTasks = parseTasksJson(jsonString)
    val metadataCompleted = if (savedCompletedDate == null || savedCompletedDate == todayKey) {
      parseTasksJson(sharedPreferences.getString(KEY_COMPLETED_TASKS_JSON, null))
    } else {
      emptyList()
    }
    if (file != null && (hasExplicitTodoFile || isTodoFolderAccessGranted())) {
      try {
        if (file.exists()) {
          return TodoListEngine.loadTodoListFromTextFile(
            file = file,
            metadataTasks = metadataTasks,
            metadataCompletedTasks = metadataCompleted,
          ).tasks
        } else if (metadataTasks.isNotEmpty() || metadataCompleted.isNotEmpty()) {
          TodoListEngine.saveTodoListToTextFile(file, metadataTasks, metadataCompleted)
          return metadataTasks
        }
      } catch (_: Throwable) {}
    }

    if (!textString.isNullOrBlank()) {
      val parsed = TodoListEngine.parseTodoListFromText(
        rawText = textString,
        metadataTasks = metadataTasks,
      )
      if (parsed.tasks.isNotEmpty() || metadataTasks.isEmpty()) {
        if (file != null && !file.exists() && parsed.tasks.isNotEmpty()) {
          try {
            TodoListEngine.saveTodoListToTextFile(file, parsed.tasks, metadataCompleted)
          } catch (_: Throwable) {}
        }
        return parsed.tasks
      }
    }

    if (file != null && !file.exists() && metadataTasks.isNotEmpty()) {
      try {
        TodoListEngine.saveTodoListToTextFile(file, metadataTasks, metadataCompleted)
      } catch (_: Throwable) {}
    }
    return metadataTasks
  }

  override fun saveTasks(tasks: List<TodoItem>) {
    val array = JSONArray()
    tasks.forEach { array.put(it.toJson()) }
    val tasksText = TodoListEngine.formatTasksSectionToText(tasks, isCompleted = false)
    sharedPreferences.edit()
      .putString(KEY_TASKS_JSON, array.toString())
      .putString(KEY_TASKS_TEXT, tasksText)
      .apply()
    val file = resolvedTodoFile
    if (file != null) {
      try {
        val currentCompleted = loadCompletedTasks(currentDateProvider())
        TodoListEngine.saveTodoListToTextFile(file, tasks, currentCompleted)
      } catch (_: Throwable) {}
    }
  }

  override fun getCompletedTodayCount(currentDate: String): Int {
    val savedDate = sharedPreferences.getString(KEY_COMPLETED_TODAY_DATE, null)
    if (savedDate == currentDate) {
      return sharedPreferences.getInt(KEY_COMPLETED_TODAY_COUNT, 0)
    }
    val file = resolvedTodoFile
    if (savedDate == null && (hasExplicitTodoFile || isTodoFolderAccessGranted()) && file != null && file.exists()) {
      return TodoListEngine.loadTodoListFromTextFile(file).completedTasks.size
    }
    return 0
  }

  override fun setCompletedTodayCount(count: Int, currentDate: String) {
    sharedPreferences.edit()
      .putString(KEY_COMPLETED_TODAY_DATE, currentDate)
      .putInt(KEY_COMPLETED_TODAY_COUNT, maxOf(0, count))
      .apply()
  }

  override fun loadCompletedTasks(currentDate: String): List<TodoItem> {
    val savedDate = sharedPreferences.getString(KEY_COMPLETED_TODAY_DATE, null)
    val file = resolvedTodoFile
    if (savedDate != currentDate) {
      if ((hasExplicitTodoFile || isTodoFolderAccessGranted()) && file != null && file.exists() && savedDate == null) {
        return TodoListEngine.loadTodoListFromTextFile(file).completedTasks
      }
      return emptyList()
    }
    val jsonString = sharedPreferences.getString(KEY_COMPLETED_TASKS_JSON, null)
    val textString = sharedPreferences.getString(KEY_COMPLETED_TASKS_TEXT, null)
    val metadataCompleted = parseTasksJson(jsonString)
    val metadataTasks = parseTasksJson(sharedPreferences.getString(KEY_TASKS_JSON, null))

    if ((hasExplicitTodoFile || isTodoFolderAccessGranted()) && file != null && file.exists()) {
      return TodoListEngine.loadTodoListFromTextFile(
        file = file,
        metadataTasks = metadataTasks,
        metadataCompletedTasks = metadataCompleted,
      ).completedTasks
    }

    if (!textString.isNullOrBlank()) {
      val parsed = TodoListEngine.parseTodoListFromText(
        rawText = textString,
        metadataCompletedTasks = metadataCompleted,
      )
      if (parsed.completedTasks.isNotEmpty() || metadataCompleted.isEmpty()) {
        return parsed.completedTasks
      }
    }
    return metadataCompleted
  }

  override fun saveCompletedTasks(tasks: List<TodoItem>, currentDate: String) {
    val array = JSONArray()
    tasks.forEach { array.put(it.toJson()) }
    val completedText = TodoListEngine.formatTasksSectionToText(tasks, isCompleted = true)
    sharedPreferences.edit()
      .putString(KEY_COMPLETED_TODAY_DATE, currentDate)
      .putString(KEY_COMPLETED_TASKS_JSON, array.toString())
      .putString(KEY_COMPLETED_TASKS_TEXT, completedText)
      .apply()
    val file = resolvedTodoFile
    if (file != null) {
      try {
        val currentActive = parseTasksJson(sharedPreferences.getString(KEY_TASKS_JSON, null))
        TodoListEngine.saveTodoListToTextFile(file, currentActive, tasks)
      } catch (_: Throwable) {}
    }
  }

  override fun loadSavedTasks(): List<TodoItem> {
    val jsonString = sharedPreferences.getString(KEY_SAVED_TASKS_JSON, null)
    val textString = sharedPreferences.getString(KEY_SAVED_TASKS_TEXT, null)
    val metadataSaved = parseTasksJson(jsonString)
    if (!textString.isNullOrBlank()) {
      val parsed = TodoListEngine.parseTodoListFromText(
        rawText = textString,
        metadataTasks = metadataSaved,
      )
      if (parsed.tasks.isNotEmpty() || metadataSaved.isEmpty()) {
        return parsed.tasks
      }
    }
    return metadataSaved
  }

  override fun saveSavedTasks(tasks: List<TodoItem>) {
    val array = JSONArray()
    tasks.forEach { array.put(it.toJson()) }
    val savedText = TodoListEngine.formatTasksSectionToText(tasks, isCompleted = false)
    sharedPreferences.edit()
      .putString(KEY_SAVED_TASKS_JSON, array.toString())
      .putString(KEY_SAVED_TASKS_TEXT, savedText)
      .apply()
  }

  override fun isTodoFolderAccessGranted(): Boolean {
    if (sharedPreferences.getBoolean(KEY_TODO_FOLDER_GRANTED, false)) {
      return true
    }
    val rawPaths = sharedPreferences.getString(KEY_GRANTED_FOLDER_PATHS, null)
    return TodoListEngine.isTodoFolderAccessGranted(TodoListEngine.parseGrantedFolderPaths(rawPaths))
  }

  override fun setTodoFolderAccessGranted(granted: Boolean) {
    val updatedPaths = if (granted) {
      getGrantedFolderPaths() + DEFAULT_TODO_SCOPED_FOLDER.displayPath
    } else {
      emptySet()
    }
    sharedPreferences.edit()
      .putBoolean(KEY_TODO_FOLDER_GRANTED, granted)
      .putString(KEY_GRANTED_FOLDER_PATHS, TodoListEngine.serializeGrantedFolderPaths(updatedPaths))
      .apply()
  }

  override fun getGrantedFolderPaths(): Set<String> {
    val parsed = TodoListEngine.parseGrantedFolderPaths(
      sharedPreferences.getString(KEY_GRANTED_FOLDER_PATHS, null)
    )
    return if (sharedPreferences.getBoolean(KEY_TODO_FOLDER_GRANTED, false)) {
      parsed + DEFAULT_TODO_SCOPED_FOLDER.displayPath
    } else {
      parsed
    }
  }

  override fun setGrantedFolderPaths(paths: Set<String>) {
    val granted = TodoListEngine.isTodoFolderAccessGranted(paths)
    sharedPreferences.edit()
      .putBoolean(KEY_TODO_FOLDER_GRANTED, granted)
      .putString(KEY_GRANTED_FOLDER_PATHS, TodoListEngine.serializeGrantedFolderPaths(paths))
      .apply()
  }

  override fun getTodoDirectory(): File? = todoDirectory ?: resolvedTodoFile?.parentFile

  override fun getTodoTextFile(): File? = resolvedTodoFile
}

/**
 * Manages an undo and redo history stack for task list states and daily completed count.
 */
class TodoHistoryManager(
  initialTasks: List<TodoItem> = emptyList(),
  initialCompletedToday: Int = 0,
  initialCompletedTasks: List<TodoItem> = emptyList(),
) {
  private val undoStack = mutableListOf<TodoHistorySnapshot>()
  private val redoStack = mutableListOf<TodoHistorySnapshot>()

  var currentSnapshot: TodoHistorySnapshot = TodoHistorySnapshot(initialTasks, initialCompletedToday, initialCompletedTasks)
    private set

  val currentTasks: List<TodoItem> get() = currentSnapshot.tasks
  val currentCompletedToday: Int get() = currentSnapshot.completedToday
  val currentCompletedTasks: List<TodoItem> get() = currentSnapshot.completedTasks

  val canUndo: Boolean get() = undoStack.isNotEmpty()
  val canRedo: Boolean get() = redoStack.isNotEmpty()

  fun applyAction(
    newTasks: List<TodoItem>,
    newCompletedToday: Int = currentSnapshot.completedToday,
    newCompletedTasks: List<TodoItem> = currentSnapshot.completedTasks,
  ) {
    val nextSnapshot = TodoHistorySnapshot(newTasks, newCompletedToday, newCompletedTasks)
    if (nextSnapshot == currentSnapshot) return
    undoStack.add(currentSnapshot)
    if (undoStack.size > 50) {
      undoStack.removeAt(0)
    }
    redoStack.clear()
    currentSnapshot = nextSnapshot
  }

  fun applySnapshot(nextSnapshot: TodoHistorySnapshot) {
    applyAction(
      newTasks = nextSnapshot.tasks,
      newCompletedToday = nextSnapshot.completedToday,
      newCompletedTasks = nextSnapshot.completedTasks,
    )
  }

  fun completeTask(taskId: String): TodoHistorySnapshot {
    val next = TodoListEngine.completeTask(currentSnapshot, taskId)
    applySnapshot(next)
    return currentSnapshot
  }

  fun deleteTask(
    taskId: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): TodoHistorySnapshot {
    val next = TodoListEngine.deleteTask(currentSnapshot, taskId, nowMillis)
    applySnapshot(next)
    return currentSnapshot
  }

  fun uncompleteTask(taskId: String): TodoHistorySnapshot {
    val next = TodoListEngine.uncompleteTask(currentSnapshot, taskId)
    applySnapshot(next)
    return currentSnapshot
  }

  fun deleteCompletedTask(taskId: String): TodoHistorySnapshot {
    val next = TodoListEngine.deleteCompletedTask(currentSnapshot, taskId)
    applySnapshot(next)
    return currentSnapshot
  }

  fun promoteSubTaskToMainTask(taskId: String, subtaskId: String): TodoHistorySnapshot {
    val updatedTasks = TodoListEngine.promoteSubTaskToMainTask(currentSnapshot.tasks, taskId, subtaskId)
    applyAction(newTasks = updatedTasks)
    return currentSnapshot
  }

  fun undo(): TodoHistorySnapshot? {
    if (undoStack.isEmpty()) return null
    redoStack.add(currentSnapshot)
    currentSnapshot = undoStack.removeAt(undoStack.lastIndex)
    return currentSnapshot
  }

  fun redo(): TodoHistorySnapshot? {
    if (redoStack.isEmpty()) return null
    undoStack.add(currentSnapshot)
    currentSnapshot = redoStack.removeAt(redoStack.lastIndex)
    return currentSnapshot
  }
}

/**
 * Helper functions for tasks.
 */
object TodoListEngine {

  data class PendingQuickActionRequest(
    val openSchedule: Boolean,
    val rescheduleTaskId: String? = null,
    val requestId: Long = System.nanoTime(),
  )

  var pendingQuickActionRequest by mutableStateOf<PendingQuickActionRequest?>(null)
    private set

  var externalMutationVersion by mutableIntStateOf(0)
    private set

  /**
   * Notifies any active [TodoListScreen] that tasks or completion history were updated externally
   * (such as via a notification action or home-screen widget).
   */
  fun notifyExternalRepositoryChanged() {
    externalMutationVersion += 1
  }

  /**
   * Requests that [TodoListScreen] immediately focus the "Add a task..." input
   * ([openSchedule] = `false`) or open the schedule view ([openSchedule] = `true`),
   * optionally pre-selecting [rescheduleTaskId] for rescheduling.
   */
  fun requestQuickAction(
    openSchedule: Boolean,
    rescheduleTaskId: String? = null,
  ) {
    pendingQuickActionRequest = PendingQuickActionRequest(
      openSchedule = openSchedule || !rescheduleTaskId.isNullOrBlank(),
      rescheduleTaskId = rescheduleTaskId?.trim()?.takeIf { it.isNotEmpty() },
    )
  }

  /**
   * Consumes any pending quick-action request after [TodoListScreen] handles it.
   */
  fun consumePendingQuickActionRequest(): PendingQuickActionRequest? {
    val current = pendingQuickActionRequest
    pendingQuickActionRequest = null
    return current
  }

  private val TEXT_NESTED_LIST_LINE_REGEX = Regex("""^([ \t]*)([-+])\s+(.+)$""")

  private class MutableTextListNode(
    val indentSpaces: Int,
    val title: String,
    val isCompleted: Boolean,
    val children: MutableList<MutableTextListNode> = mutableListOf(),
  )

  /**
   * Formats a single [TodoItem] and its nested [TodoItem.subtasks] into tab-indented `.text`
   * lines:
   * - `- <task title>` at indent 0 when [isCompleted] is `false`, or `+ <task title>` when `true`.
   * - Each level of nested [TodoSubTask]s is indented by 1 tab (`"\t".repeat(level)`),
   *   using `-` for uncompleted subtasks and `+` for completed subtasks.
   */
  fun formatTaskToText(
    task: TodoItem,
    isCompleted: Boolean = false,
  ): String {
    val prefix = if (isCompleted) '+' else '-'
    val selfLine = "$prefix ${task.title.trim()}"
    val validSubtasks = task.subtasks.filter { it.title.isNotBlank() }
    if (validSubtasks.isEmpty()) return selfLine
    val childLines = validSubtasks.map { it.toText(indentLevel = 1) }
    return (listOf(selfLine) + childLines).joinToString("\n")
  }

  /**
   * Formats a list of [TodoItem]s into `.text` nested YAML list lines.
   */
  fun formatTasksSectionToText(
    tasks: List<TodoItem>,
    isCompleted: Boolean = false,
  ): String {
    return tasks
      .filter { it.title.isNotBlank() }
      .joinToString("\n") { formatTaskToText(it, isCompleted = isCompleted) }
  }

  /**
   * Formats the full To Do list ([tasks] and [completedTasks]) into a `.text` document
   * with YAML-style nested subtasks.
   */
  fun formatTodoListToText(
    tasks: List<TodoItem>,
    completedTasks: List<TodoItem> = emptyList(),
    title: String = "To Do",
    includeHeader: Boolean = true,
  ): String {
    val sb = StringBuilder()
    if (includeHeader && title.isNotBlank()) {
      sb.append("# ").append(title.trim())
    }
    val activeSection = formatTasksSectionToText(tasks, isCompleted = false)
    val completedSection = formatTasksSectionToText(completedTasks, isCompleted = true)
    val combinedBody = listOf(activeSection, completedSection)
      .filter { it.isNotBlank() }
      .joinToString("\n")
    if (combinedBody.isNotBlank()) {
      if (sb.isNotEmpty()) sb.append("\n\n")
      sb.append(combinedBody)
    }
    return sb.toString()
  }

  private fun parseTextLinesToNodeTree(lines: List<String>): List<MutableTextListNode> {
    val rootNodes = mutableListOf<MutableTextListNode>()
    val stack = mutableListOf<MutableTextListNode>()

    for (rawLine in lines) {
      if (rawLine.isBlank()) continue
      val match = TEXT_NESTED_LIST_LINE_REGEX.matchEntire(rawLine) ?: continue
      val indentStr = match.groupValues[1].replace("\t", "  ")
      val indentSpaces = indentStr.length
      val marker = match.groupValues[2]
      val rawText = match.groupValues[3].trim()
      if (rawText.isEmpty()) continue

      val (cleanTitle, isCompleted) = when {
        marker == "-" && rawText.startsWith("[x] ", ignoreCase = true) ->
          rawText.substring(4).trim() to true
        marker == "-" && rawText.startsWith("[ ] ") ->
          rawText.substring(4).trim() to false
        else ->
          rawText to (marker == "+")
      }
      if (cleanTitle.isEmpty()) continue

      while (stack.isNotEmpty() && stack.last().indentSpaces >= indentSpaces) {
        stack.removeAt(stack.lastIndex)
      }

      val node = MutableTextListNode(
        indentSpaces = indentSpaces,
        title = cleanTitle,
        isCompleted = isCompleted,
      )
      if (stack.isEmpty()) {
        rootNodes.add(node)
      } else {
        stack.last().children.add(node)
      }
      stack.add(node)
    }
    return rootNodes
  }

  private fun convertNodesToSubtasks(
    nodes: List<MutableTextListNode>,
    existingSubtasks: List<TodoSubTask> = emptyList(),
  ): List<TodoSubTask> {
    val remainingExisting = existingSubtasks.toMutableList()
    return nodes.map { node ->
      val matchIdx = remainingExisting.indexOfFirst {
        it.title == node.title && it.isCompleted == node.isCompleted
      }.takeIf { it >= 0 }
        ?: remainingExisting.indexOfFirst { it.title == node.title }.takeIf { it >= 0 }
      val matchedSub = if (matchIdx != null) {
        remainingExisting.removeAt(matchIdx)
      } else {
        null
      }
      TodoSubTask(
        id = matchedSub?.id ?: UUID.randomUUID().toString(),
        title = node.title,
        isCompleted = node.isCompleted,
        subtasks = convertNodesToSubtasks(
          nodes = node.children,
          existingSubtasks = matchedSub?.subtasks.orEmpty(),
        ),
      )
    }
  }

  /**
   * Parses a `.text` To Do list document (with YAML-style 2-space nested lists) into active
   * [ParsedTodoListText.tasks] (`- ` top-level items) and [ParsedTodoListText.completedTasks]
   * (`+ ` top-level items), merging with optional [metadataTasks] and [metadataCompletedTasks].
   */
  fun parseTodoListFromText(
    rawText: String,
    metadataTasks: List<TodoItem> = emptyList(),
    metadataCompletedTasks: List<TodoItem> = emptyList(),
    nowMs: Long = System.currentTimeMillis(),
  ): ParsedTodoListText {
    val normalized = rawText.replace("\r\n", "\n").replace('\r', '\n')
    val lines = normalized.split('\n')
    val firstNonBlankIdx = lines.indexOfFirst { it.isNotBlank() }
    if (firstNonBlankIdx == -1) {
      return ParsedTodoListText()
    }

    val firstTrimmed = lines[firstNonBlankIdx].trim()
    val docTitle: String
    val bodyLines: List<String>
    if (firstTrimmed.startsWith("# ") || firstTrimmed == "#") {
      docTitle = firstTrimmed.removePrefix("#").trim().ifBlank { "To Do" }
      bodyLines = lines.drop(firstNonBlankIdx + 1)
    } else {
      docTitle = "To Do"
      bodyLines = lines.drop(firstNonBlankIdx)
    }

    val rootNodes = parseTextLinesToNodeTree(bodyLines)
    val remainingActiveMeta = metadataTasks.toMutableList()
    val remainingCompletedMeta = metadataCompletedTasks.toMutableList()
    val activeTasks = mutableListOf<TodoItem>()
    val completedTasks = mutableListOf<TodoItem>()

    for (rootNode in rootNodes) {
      val metaPool = if (rootNode.isCompleted) remainingCompletedMeta else remainingActiveMeta
      val fallbackPool = if (rootNode.isCompleted) remainingActiveMeta else remainingCompletedMeta
      val matchIdx = metaPool.indexOfFirst { it.title == rootNode.title }.takeIf { it >= 0 }
      val matchedMeta = if (matchIdx != null) {
        metaPool.removeAt(matchIdx)
      } else {
        val fbIdx = fallbackPool.indexOfFirst { it.title == rootNode.title }.takeIf { it >= 0 }
        if (fbIdx != null) fallbackPool.removeAt(fbIdx) else null
      }

      val subtasks = convertNodesToSubtasks(
        nodes = rootNode.children,
        existingSubtasks = matchedMeta?.subtasks.orEmpty(),
      )
      val item = if (matchedMeta != null) {
        matchedMeta.copy(
          title = rootNode.title,
          subtasks = subtasks,
        )
      } else {
        TodoItem(
          id = UUID.randomUUID().toString(),
          title = rootNode.title,
          subtasks = subtasks,
          createdAt = nowMs,
        )
      }
      if (rootNode.isCompleted) {
        completedTasks.add(item)
      } else {
        activeTasks.add(item)
      }
    }

    return ParsedTodoListText(
      title = docTitle,
      tasks = activeTasks,
      completedTasks = completedTasks,
    )
  }

  /**
   * Parses a single [TodoItem] (and its nested YAML subtasks) from a `.text` string.
   */
  fun parseTaskFromText(
    rawText: String,
    id: String = UUID.randomUUID().toString(),
    nowMs: Long = System.currentTimeMillis(),
  ): TodoItem {
    val parsed = parseTodoListFromText(rawText = rawText, nowMs = nowMs)
    val allTopLevel = parsed.tasks + parsed.completedTasks
    if (allTopLevel.size == 1) {
      return allTopLevel.first().copy(id = id, createdAt = nowMs)
    }
    if (allTopLevel.size > 1) {
      val normalized = rawText.replace("\r\n", "\n").replace('\r', '\n')
      val firstNonBlank = normalized.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
      if (firstNonBlank.startsWith("# ")) {
        val headingTitle = firstNonBlank.removePrefix("# ").trim()
        val bodyNodes = parseTextLinesToNodeTree(
          normalized.lines().dropWhile { it.isBlank() || it.trim().startsWith("#") }
        )
        return TodoItem(
          id = id,
          title = headingTitle.ifBlank { "Imported Task" },
          subtasks = convertNodesToSubtasks(bodyNodes),
          createdAt = nowMs,
        )
      }
      val first = allTopLevel.first()
      return first.copy(id = id, createdAt = nowMs)
    }
    val fallbackTitle = rawText.lineSequence()
      .map { it.trim().removePrefix("#").trim() }
      .firstOrNull { it.isNotEmpty() }
      .orEmpty()
    return TodoItem(
      id = id,
      title = fallbackTitle,
      createdAt = nowMs,
    )
  }

  /**
   * Writes the To Do list ([tasks] and [completedTasks]) to [file] in `.text` format.
   */
  fun saveTodoListToTextFile(
    file: File,
    tasks: List<TodoItem>,
    completedTasks: List<TodoItem> = emptyList(),
  ) {
    file.parentFile?.let { parent ->
      if (!parent.exists()) {
        parent.mkdirs()
      }
    }
    file.writeText(formatTodoListToText(tasks = tasks, completedTasks = completedTasks))
  }

  /**
   * Reads and parses a `.text` To Do list from [file].
   */
  fun loadTodoListFromTextFile(
    file: File,
    metadataTasks: List<TodoItem> = emptyList(),
    metadataCompletedTasks: List<TodoItem> = emptyList(),
  ): ParsedTodoListText {
    if (!file.exists() || !file.isFile) {
      return ParsedTodoListText(tasks = metadataTasks, completedTasks = metadataCompletedTasks)
    }
    val rawText = try {
      file.readText()
    } catch (_: Throwable) {
      return ParsedTodoListText(tasks = metadataTasks, completedTasks = metadataCompletedTasks)
    }
    return parseTodoListFromText(
      rawText = rawText,
      metadataTasks = metadataTasks,
      metadataCompletedTasks = metadataCompletedTasks,
      nowMs = file.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis(),
    )
  }

  /**
   * Resolves the `/ToDo` directory in the root storage ([userRoot]), falling back to app storage
   * `/ToDo` in restricted/test environments where external root storage isn't directly writable via [File].
   */
  fun getDefaultTodoDirectory(
    context: Context? = null,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
  ): File {
    val primaryTodoDir = File(userRoot, TODO_ROOT_FOLDER_NAME)
    try {
      if ((primaryTodoDir.exists() && primaryTodoDir.canWrite()) || primaryTodoDir.mkdirs()) {
        return primaryTodoDir
      }
    } catch (_: Throwable) {}

    if (context != null) {
      val fallbackParent = context.getExternalFilesDir(null) ?: context.filesDir
      val fallbackTodoDir = File(fallbackParent, TODO_ROOT_FOLDER_NAME)
      fallbackTodoDir.mkdirs()
      return fallbackTodoDir
    }
    return primaryTodoDir
  }

  /**
   * Resolves the default `to-do.text` file inside `/ToDo` (or app files fallback).
   */
  fun getDefaultTodoTextFile(
    context: Context? = null,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
  ): File {
    val todoDir = getDefaultTodoDirectory(context = context, userRoot = userRoot)
    return File(todoDir, TODO_LIST_TEXT_FILE_NAME)
  }

  /**
   * Creates the Android system prompt [Intent] (`Intent.ACTION_OPEN_DOCUMENT_TREE`) scoped to `/ToDo`
   * in the root directory so the user can grant scoped storage access to use the To Do tool.
   */
  fun createFolderAccessIntent(
    context: Context? = null,
    folder: TodoFolder = DEFAULT_TODO_SCOPED_FOLDER,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
  ): Intent {
    val relativePath = folder.displayPath.trim().trim('/').ifEmpty { TODO_ROOT_FOLDER_NAME }
    try {
      val targetDir = if (!folder.customAbsolutePath.isNullOrBlank()) {
        File(folder.customAbsolutePath)
      } else {
        File(userRoot, relativePath)
      }
      if (!targetDir.exists()) {
        targetDir.mkdirs()
      }
    } catch (_: Throwable) {}

    val docId = "primary:$relativePath"
    val initialUri = try {
      DocumentsContract.buildDocumentUri(
        TODO_EXTERNAL_STORAGE_DOCUMENTS_AUTHORITY,
        docId,
      )
    } catch (_: Throwable) {
      Uri.parse("content://$TODO_EXTERNAL_STORAGE_DOCUMENTS_AUTHORITY/document/primary%3A$relativePath")
    }
    val baseIntent = if (context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      try {
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        storageManager?.primaryStorageVolume?.createOpenDocumentTreeIntent()
      } catch (_: Throwable) {
        null
      }
    } else {
      null
    } ?: Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)

    return baseIntent.apply {
      action = Intent.ACTION_OPEN_DOCUMENT_TREE
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        putExtra(DocumentsContract.EXTRA_INITIAL_URI, initialUri)
      }
      addFlags(
        Intent.FLAG_GRANT_READ_URI_PERMISSION or
          Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
          Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
          Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
      )
    }
  }

  fun isTodoFolderAccessGranted(grantedFolderPaths: Set<String>): Boolean {
    return grantedFolderPaths.any { path ->
      val clean = path.trim().trim('/')
      clean.equals(TODO_ROOT_FOLDER_NAME, ignoreCase = true)
    }
  }

  fun parseGrantedFolderPaths(raw: String?): Set<String> {
    if (raw.isNullOrBlank()) return emptySet()
    return raw.split('\n')
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .map { if (it.startsWith("/")) it else "/$it" }
      .toSet()
  }

  fun serializeGrantedFolderPaths(paths: Set<String>): String {
    return paths
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .map { if (it.startsWith("/")) it else "/$it" }
      .distinct()
      .joinToString("\n")
  }

  fun getGrantedFolderPaths(context: Context): Set<String> {
    return SharedPreferencesTodoListRepository(context).getGrantedFolderPaths()
  }

  fun setFolderPathAccessGranted(
    context: Context,
    folderPath: String = DEFAULT_TODO_SCOPED_FOLDER.displayPath,
    granted: Boolean = true,
  ): Set<String> {
    val repo = SharedPreferencesTodoListRepository(context)
    val normalized = if (folderPath.startsWith("/")) folderPath else "/$folderPath"
    val updated = if (granted) {
      repo.getGrantedFolderPaths() + normalized
    } else {
      repo.getGrantedFolderPaths().filterNot { it.equals(normalized, ignoreCase = true) }.toSet()
    }
    repo.setGrantedFolderPaths(updated)
    return updated
  }

  /**
   * Result of applying a vertical drag delta during task or subtask reordering.
   */
  data class DragReorderStepResult<T>(
    val items: List<T>,
    val remainingOffsetY: Float,
    val moved: Boolean,
    val fromIndex: Int,
    val toIndex: Int,
  )

  /**
   * Calculates item reordering and residual visual offset during a vertical drag gesture,
   * accounting for individual item heights, inter-item spacing, and list boundaries.
   */
  fun <T> calculateDragReorder(
    items: List<T>,
    draggedId: String,
    idSelector: (T) -> String,
    currentOffsetY: Float,
    itemHeightsPx: Map<String, Float>,
    defaultItemHeightPx: Float,
    itemSpacingPx: Float,
    thresholdFraction: Float = 0.55f,
    maxOverscrollPx: Float = 0f,
  ): DragReorderStepResult<T> {
    val initialIndex = items.indexOfFirst { idSelector(it) == draggedId }
    if (initialIndex == -1 || items.size <= 1) {
      val clamped = currentOffsetY.coerceIn(-maxOverscrollPx, maxOverscrollPx)
      return DragReorderStepResult(
        items = items,
        remainingOffsetY = clamped,
        moved = false,
        fromIndex = initialIndex,
        toIndex = initialIndex,
      )
    }

    var currentIndex = initialIndex
    var offsetY = currentOffsetY
    var currentList = items
    var moved = false

    while (true) {
      if (offsetY > 0f && currentIndex < currentList.size - 1) {
        val nextItem = currentList[currentIndex + 1]
        val nextHeight = (itemHeightsPx[idSelector(nextItem)] ?: defaultItemHeightPx).coerceAtLeast(1f)
        val stepPx = nextHeight + itemSpacingPx
        val threshold = stepPx * thresholdFraction
        if (offsetY > threshold) {
          val mutable = currentList.toMutableList()
          val item = mutable.removeAt(currentIndex)
          mutable.add(currentIndex + 1, item)
          currentList = mutable.toList()
          offsetY -= stepPx
          currentIndex += 1
          moved = true
          continue
        }
      } else if (offsetY < 0f && currentIndex > 0) {
        val prevItem = currentList[currentIndex - 1]
        val prevHeight = (itemHeightsPx[idSelector(prevItem)] ?: defaultItemHeightPx).coerceAtLeast(1f)
        val stepPx = prevHeight + itemSpacingPx
        val threshold = stepPx * thresholdFraction
        if (offsetY < -threshold) {
          val mutable = currentList.toMutableList()
          val item = mutable.removeAt(currentIndex)
          mutable.add(currentIndex - 1, item)
          currentList = mutable.toList()
          offsetY += stepPx
          currentIndex -= 1
          moved = true
          continue
        }
      }
      break
    }

    if (currentIndex == 0 && offsetY < -maxOverscrollPx) {
      offsetY = -maxOverscrollPx
    }
    if (currentIndex == currentList.lastIndex && offsetY > maxOverscrollPx) {
      offsetY = maxOverscrollPx
    }

    return DragReorderStepResult(
      items = currentList,
      remainingOffsetY = offsetY,
      moved = moved,
      fromIndex = initialIndex,
      toIndex = currentIndex,
    )
  }

  /**
   * Calculates the per-frame vertical auto-scroll step (in pixels, negative when scrolling up /
   * backward, positive when scrolling down / forward, or `0f` when no auto-scroll is needed) when
   * a dragged list item is moved toward the visible top or bottom edge of a scrollable viewport.
   */
  fun calculateDragAutoScrollSpeed(
    pointerY: Float,
    viewportTop: Float,
    viewportBottom: Float,
    edgeThresholdPx: Float,
    maxScrollStepPx: Float,
    canScrollBackward: Boolean,
    canScrollForward: Boolean,
    canMoveItemBackward: Boolean = true,
    canMoveItemForward: Boolean = true,
    topEdgeTriggerY: Float = viewportTop + edgeThresholdPx,
    bottomEdgeTriggerY: Float = viewportBottom - edgeThresholdPx,
  ): Float {
    val viewportHeight = viewportBottom - viewportTop
    if (viewportHeight <= 0f || edgeThresholdPx <= 0f || maxScrollStepPx <= 0f) {
      return 0f
    }
    val effectiveTopTriggerY = topEdgeTriggerY.coerceIn(viewportTop, viewportTop + edgeThresholdPx)
    val effectiveBottomTriggerY = bottomEdgeTriggerY.coerceIn(viewportBottom - edgeThresholdPx, viewportBottom)
    val topTriggerSpanPx = (effectiveTopTriggerY - viewportTop).coerceAtLeast(1f)
    val bottomTriggerSpanPx = (viewportBottom - effectiveBottomTriggerY).coerceAtLeast(1f)

    return when {
      pointerY < effectiveTopTriggerY && canScrollBackward && canMoveItemBackward -> {
        val fraction = ((effectiveTopTriggerY - pointerY) / topTriggerSpanPx).coerceIn(0f, 1f)
        -maxScrollStepPx * fraction
      }
      pointerY > effectiveBottomTriggerY && canScrollForward && canMoveItemForward -> {
        val fraction = ((pointerY - effectiveBottomTriggerY) / bottomTriggerSpanPx).coerceIn(0f, 1f)
        maxScrollStepPx * fraction
      }
      else -> 0f
    }
  }

  /**
   * Moves a task from [fromIndex] to [toIndex].
   */
  fun reorderTasks(tasks: List<TodoItem>, fromIndex: Int, toIndex: Int): List<TodoItem> {
    if (fromIndex !in tasks.indices || toIndex !in tasks.indices || fromIndex == toIndex) {
      return tasks
    }
    val mutable = tasks.toMutableList()
    val item = mutable.removeAt(fromIndex)
    mutable.add(toIndex, item)
    return mutable.toList()
  }

  /**
   * Moves a subtask from [fromIndex] to [toIndex] within task [taskId].
   */
  fun reorderSubTasks(
    tasks: List<TodoItem>,
    taskId: String,
    fromIndex: Int,
    toIndex: Int,
  ): List<TodoItem> {
    return tasks.map { item ->
      if (item.id == taskId) {
        if (fromIndex !in item.subtasks.indices || toIndex !in item.subtasks.indices || fromIndex == toIndex) {
          item
        } else {
          val mutable = item.subtasks.toMutableList()
          val sub = mutable.removeAt(fromIndex)
          mutable.add(toIndex, sub)
          item.copy(subtasks = mutable.toList())
        }
      } else item
    }
  }

  /**
   * Toggles the collapsed/expanded state of subtasks for task [taskId].
   */
  fun toggleSubtasksCollapsed(tasks: List<TodoItem>, taskId: String): List<TodoItem> {
    return tasks.map { item ->
      if (item.id == taskId) {
        item.copy(isSubtasksCollapsed = !item.isSubtasksCollapsed)
      } else item
    }
  }

  private fun toggleSubTaskRecursive(
    subtasks: List<TodoSubTask>,
    subtaskId: String,
  ): List<TodoSubTask> {
    return subtasks.map { sub ->
      when {
        sub.id == subtaskId -> sub.copy(isCompleted = !sub.isCompleted)
        sub.subtasks.isNotEmpty() -> sub.copy(subtasks = toggleSubTaskRecursive(sub.subtasks, subtaskId))
        else -> sub
      }
    }
  }

  /**
   * Toggles completion of a subtask (or nested subtask) within a task.
   */
  fun toggleSubTask(tasks: List<TodoItem>, taskId: String, subtaskId: String): List<TodoItem> {
    return tasks.map { item ->
      if (item.id == taskId) {
        item.copy(subtasks = toggleSubTaskRecursive(item.subtasks, subtaskId))
      } else item
    }
  }

  private fun appendSubTaskAtDepth(
    subtasks: List<TodoSubTask>,
    newChild: TodoSubTask,
    remainingDepth: Int,
  ): List<TodoSubTask> {
    if (remainingDepth <= 0 || subtasks.isEmpty()) {
      return subtasks + newChild
    }
    val lastIdx = subtasks.lastIndex
    val last = subtasks[lastIdx]
    val updatedLast = last.copy(
      subtasks = appendSubTaskAtDepth(last.subtasks, newChild, remainingDepth - 1)
    )
    return subtasks.dropLast(1) + updatedLast
  }

  /**
   * Appends a subtask to a task. If [subtaskTitle] contains a multi-line tab-indented `.text` list,
   * parses the nested subtask hierarchy in place.
   */
  fun addSubTask(tasks: List<TodoItem>, taskId: String, subtaskTitle: String): List<TodoItem> {
    val trimmed = subtaskTitle.trim()
    if (trimmed.isEmpty()) return tasks
    val hasMultipleLines = subtaskTitle.contains('\n') || subtaskTitle.contains('\r')
    if (hasMultipleLines) {
      val rawLines = subtaskTitle.replace("\r\n", "\n").replace('\r', '\n').lines()
      val normalizedLines = rawLines.mapNotNull { line ->
        if (line.isBlank()) {
          null
        } else if (TEXT_NESTED_LIST_LINE_REGEX.matches(line)) {
          line
        } else {
          val indent = line.takeWhile { it == ' ' || it == '\t' }
          val body = line.drop(indent.length).trim()
          if (body.isEmpty()) null else "$indent- $body"
        }
      }
      val nodes = parseTextLinesToNodeTree(normalizedLines)
      val parsedSubtasks = if (nodes.isNotEmpty()) {
        convertNodesToSubtasks(nodes)
      } else {
        listOf(TodoSubTask(title = trimmed))
      }
      return tasks.map { item ->
        if (item.id == taskId) {
          item.copy(subtasks = item.subtasks + parsedSubtasks)
        } else item
      }
    }

    val leadingTabs = subtaskTitle.takeWhile { it == '\t' }.length
    val isCompleted = trimmed.startsWith("+ ")
    val cleanTitle = when {
      trimmed.startsWith("- ") || trimmed.startsWith("+ ") -> trimmed.substring(2).trim()
      else -> trimmed
    }
    if (cleanTitle.isEmpty()) return tasks
    val newSub = TodoSubTask(title = cleanTitle, isCompleted = isCompleted)
    return tasks.map { item ->
      if (item.id == taskId) {
        item.copy(
          subtasks = appendSubTaskAtDepth(item.subtasks, newSub, leadingTabs)
        )
      } else item
    }
  }

  private fun addNestedSubTaskRecursive(
    subtasks: List<TodoSubTask>,
    parentSubtaskId: String,
    newChild: TodoSubTask,
  ): List<TodoSubTask> {
    return subtasks.map { sub ->
      when {
        sub.id == parentSubtaskId -> sub.copy(subtasks = sub.subtasks + newChild)
        sub.subtasks.isNotEmpty() -> sub.copy(
          subtasks = addNestedSubTaskRecursive(sub.subtasks, parentSubtaskId, newChild)
        )
        else -> sub
      }
    }
  }

  /**
   * Appends a nested child subtask under [parentSubtaskId] within task [taskId].
   */
  fun addNestedSubTask(
    tasks: List<TodoItem>,
    taskId: String,
    parentSubtaskId: String,
    subtaskTitle: String,
  ): List<TodoItem> {
    val trimmed = subtaskTitle.trim()
    if (trimmed.isEmpty()) return tasks
    val newChild = TodoSubTask(title = trimmed)
    return tasks.map { item ->
      if (item.id == taskId) {
        item.copy(subtasks = addNestedSubTaskRecursive(item.subtasks, parentSubtaskId, newChild))
      } else item
    }
  }

  private fun deleteSubTaskRecursive(
    subtasks: List<TodoSubTask>,
    subtaskId: String,
  ): List<TodoSubTask> {
    return subtasks
      .filter { it.id != subtaskId }
      .map { sub ->
        if (sub.subtasks.isNotEmpty()) {
          sub.copy(subtasks = deleteSubTaskRecursive(sub.subtasks, subtaskId))
        } else {
          sub
        }
      }
  }

  /**
   * Removes a subtask (or nested subtask) from a task.
   */
  fun deleteSubTask(tasks: List<TodoItem>, taskId: String, subtaskId: String): List<TodoItem> {
    return tasks.map { item ->
      if (item.id == taskId) {
        item.copy(subtasks = deleteSubTaskRecursive(item.subtasks, subtaskId))
      } else item
    }
  }

  fun findSubTask(
    subtasks: List<TodoSubTask>,
    subtaskId: String,
  ): TodoSubTask? = findSubTaskRecursive(subtasks, subtaskId)

  private fun findSubTaskRecursive(
    subtasks: List<TodoSubTask>,
    subtaskId: String,
  ): TodoSubTask? {
    for (sub in subtasks) {
      if (sub.id == subtaskId) return sub
      if (sub.subtasks.isNotEmpty()) {
        findSubTaskRecursive(sub.subtasks, subtaskId)?.let { return it }
      }
    }
    return null
  }

  /**
   * Removes a subtask from task [taskId] and promotes it into a standalone [TodoItem]
   * in the main task list (inserted immediately after the parent task), preserving any nested children
   * as its own subtasks.
   */
  fun promoteSubTaskToMainTask(
    tasks: List<TodoItem>,
    taskId: String,
    subtaskId: String,
  ): List<TodoItem> {
    val parentIndex = tasks.indexOfFirst { it.id == taskId }
    if (parentIndex == -1) return tasks
    val parentTask = tasks[parentIndex]
    val subtask = findSubTaskRecursive(parentTask.subtasks, subtaskId) ?: return tasks

    val updatedParent = parentTask.copy(
      subtasks = deleteSubTaskRecursive(parentTask.subtasks, subtaskId),
    )
    val promotedTask = TodoItem(
      id = subtask.id,
      title = subtask.title,
      subtasks = subtask.subtasks,
    )
    val mutable = tasks.toMutableList()
    mutable[parentIndex] = updatedParent
    mutable.add(parentIndex + 1, promotedTask)
    return mutable.toList()
  }

  private fun updateSubTaskTitleRecursive(
    subtasks: List<TodoSubTask>,
    subtaskId: String,
    newTitle: String,
  ): List<TodoSubTask> {
    return subtasks.map { sub ->
      when {
        sub.id == subtaskId -> sub.copy(title = newTitle)
        sub.subtasks.isNotEmpty() -> sub.copy(
          subtasks = updateSubTaskTitleRecursive(sub.subtasks, subtaskId, newTitle)
        )
        else -> sub
      }
    }
  }

  /**
   * Updates the title of an existing subtask (or nested subtask).
   */
  fun updateSubTaskTitle(tasks: List<TodoItem>, taskId: String, subtaskId: String, newTitle: String): List<TodoItem> {
    val trimmed = newTitle.trim()
    if (trimmed.isEmpty()) return tasks
    return tasks.map { item ->
      if (item.id == taskId) {
        item.copy(subtasks = updateSubTaskTitleRecursive(item.subtasks, subtaskId, trimmed))
      } else item
    }
  }

  /**
   * Removes a completed task by [taskId] from the completed tasks list.
   */
  fun removeCompletedTask(completedTasks: List<TodoItem>, taskId: String): List<TodoItem> {
    return completedTasks.filter { it.id != taskId }
  }

  /**
   * Returns active tasks that should be shown in the main tasks view at [nowMillis]:
   * all unscheduled tasks plus scheduled tasks that are currently due (`nowMillis >= scheduledAtMillis`).
   */
  fun getMainViewTasks(
    tasks: List<TodoItem>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<TodoItem> {
    return tasks.filter { it.isVisibleInMainTasksView(nowMillis) }
  }

  /**
   * Returns all active scheduled tasks ordered chronologically by [TodoItem.scheduledAtMillis]
   * ascending so the nearest/soonest task appears at the top.
   */
  fun getScheduledViewTasks(
    tasks: List<TodoItem>,
  ): List<TodoItem> {
    return tasks
      .filter { it.isScheduled }
      .sortedBy { it.scheduledAtMillis ?: Long.MAX_VALUE }
  }

  private fun containsSubTaskQueryRecursive(
    subtasks: List<TodoSubTask>,
    query: String,
  ): Boolean {
    return subtasks.any { sub ->
      sub.title.contains(query, ignoreCase = true) ||
        (sub.subtasks.isNotEmpty() && containsSubTaskQueryRecursive(sub.subtasks, query))
    }
  }

  /**
   * Filters [tasks] by case-insensitive substring matching across title, notes, subtasks,
   * formatted schedule label, and recurrence rule label.
   */
  fun filterTasks(tasks: List<TodoItem>, query: String): List<TodoItem> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return tasks
    return tasks.filter { task ->
      task.title.contains(trimmed, ignoreCase = true) ||
        task.notes.contains(trimmed, ignoreCase = true) ||
        containsSubTaskQueryRecursive(task.subtasks, trimmed) ||
        (task.scheduledAtMillis != null &&
          formatScheduleLabel(task.scheduledAtMillis, task.scheduledEndMillis)
            .contains(trimmed, ignoreCase = true)) ||
        (task.recurrenceRule != null &&
          task.recurrenceRule.formatLabel().contains(trimmed, ignoreCase = true))
    }
  }

  private fun setAllSubTasksCompletedRecursive(
    subtasks: List<TodoSubTask>,
    isCompleted: Boolean,
  ): List<TodoSubTask> {
    return subtasks.map { sub ->
      sub.copy(
        isCompleted = isCompleted,
        subtasks = if (sub.subtasks.isNotEmpty()) {
          setAllSubTasksCompletedRecursive(sub.subtasks, isCompleted)
        } else {
          emptyList()
        },
      )
    }
  }

  /**
   * If [task] is recurring and has another occurrence according to its [TodoRecurrenceRule],
   * returns a copy rescheduled to its next occurrence after [nowMillis] with subtasks reset to
   * uncompleted and [TodoItem.notifiedAtScheduleMillis] cleared; otherwise returns `null`.
   */
  private fun rescheduleRecurringTaskForNextOccurrence(
    task: TodoItem,
    nowMillis: Long,
  ): TodoItem? {
    val rule = task.recurrenceRule ?: return null
    val nextCompleted = rule.completedOccurrences + 1
    val nextStart = rule.nextOccurrenceForTaskCompletion(task, nowMillis)
    if (!rule.shouldContinueRecurring(nextStart, nextCompleted)) {
      return null
    }
    val duration = if (
      task.scheduledAtMillis != null &&
      task.scheduledEndMillis != null &&
      task.scheduledEndMillis > task.scheduledAtMillis
    ) {
      task.scheduledEndMillis - task.scheduledAtMillis
    } else {
      null
    }
    return task.copy(
      scheduledAtMillis = nextStart,
      scheduledEndMillis = duration?.let { nextStart + it },
      notifiedAtScheduleMillis = null,
      dismissedNotificationAtScheduleMillis = null,
      recurrenceRule = rule.copy(completedOccurrences = nextCompleted),
      subtasks = setAllSubTasksCompletedRecursive(task.subtasks, false),
    )
  }

  /**
   * Completes an active task by [taskId].
   * - Non-recurring tasks move from [TodoHistorySnapshot.tasks] to [TodoHistorySnapshot.completedTasks].
   * - Recurring tasks ([TodoItem.recurrenceRule] != null) automatically reschedule themselves for
   *   their next occurrence based on the selected recurrence preset at [nowMillis] (with subtasks reset
   *   to uncompleted), while also recording the completed occurrence in [TodoHistorySnapshot.completedTasks]
   *   and incrementing [TodoHistorySnapshot.completedToday].
   */
  fun completeTask(
    snapshot: TodoHistorySnapshot,
    taskId: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): TodoHistorySnapshot {
    val task = snapshot.tasks.firstOrNull { it.id == taskId } ?: return snapshot
    val rescheduledTask = rescheduleRecurringTaskForNextOccurrence(task, nowMillis)
    if (rescheduledTask != null) {
      val completedOccurrence = task.copy(
        id = "${task.id}_completed_$nowMillis",
        isSubtasksCollapsed = true,
        subtasks = setAllSubTasksCompletedRecursive(task.subtasks, true),
      )
      return snapshot.copy(
        tasks = snapshot.tasks.map { if (it.id == taskId) rescheduledTask else it },
        completedToday = snapshot.completedToday + 1,
        completedTasks = listOf(completedOccurrence) + snapshot.completedTasks,
      )
    }

    val updatedTasks = snapshot.tasks.filter { it.id != taskId }
    val completedItem = task.copy(
      isSubtasksCollapsed = true,
      subtasks = setAllSubTasksCompletedRecursive(task.subtasks, true),
    )
    return snapshot.copy(
      tasks = updatedTasks,
      completedToday = snapshot.completedToday + 1,
      completedTasks = listOf(completedItem) + snapshot.completedTasks,
    )
  }

  /**
   * Completes multiple active tasks by [taskIds].
   * Recurring tasks automatically reschedule to their next occurrence at [nowMillis] unless their
   * configured end date or maximum occurrence count has been reached.
   */
  fun completeTasks(
    snapshot: TodoHistorySnapshot,
    taskIds: Set<String>,
    nowMillis: Long = System.currentTimeMillis(),
  ): TodoHistorySnapshot {
    val toComplete = snapshot.tasks.filter { it.id in taskIds }
    if (toComplete.isEmpty()) return snapshot

    val updatedTasks = snapshot.tasks.mapNotNull { task ->
      if (task.id !in taskIds) {
        task
      } else {
        rescheduleRecurringTaskForNextOccurrence(task, nowMillis)
      }
    }

    val completedItems = toComplete.mapIndexed { idx, task ->
      val completedId = if (task.recurrenceRule != null) {
        "${task.id}_completed_${nowMillis}_$idx"
      } else {
        task.id
      }
      task.copy(
        id = completedId,
        isSubtasksCollapsed = true,
        subtasks = setAllSubTasksCompletedRecursive(task.subtasks, true),
      )
    }
    return snapshot.copy(
      tasks = updatedTasks,
      completedToday = snapshot.completedToday + completedItems.size,
      completedTasks = completedItems + snapshot.completedTasks,
    )
  }

  /**
   * Deletes an active task by [taskId] from [TodoHistorySnapshot.tasks].
   * If the task is recurring ([TodoItem.recurrenceRule] != null) and has a next occurrence,
   * it reschedules itself to its next recurrence instead of being removed (without marking it completed).
   */
  fun deleteTask(
    snapshot: TodoHistorySnapshot,
    taskId: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): TodoHistorySnapshot {
    val task = snapshot.tasks.firstOrNull { it.id == taskId } ?: return snapshot
    val rescheduledTask = rescheduleRecurringTaskForNextOccurrence(task, nowMillis)
    if (rescheduledTask != null) {
      return snapshot.copy(
        tasks = snapshot.tasks.map { if (it.id == taskId) rescheduledTask else it },
      )
    }
    return snapshot.copy(
      tasks = snapshot.tasks.filter { it.id != taskId },
    )
  }

  /**
   * Deletes multiple active tasks by [taskIds].
   * Recurring tasks automatically reschedule to their next occurrence at [nowMillis] unless their
   * configured end date or maximum occurrence count has been reached (without marking them completed).
   */
  fun deleteTasks(
    snapshot: TodoHistorySnapshot,
    taskIds: Set<String>,
    nowMillis: Long = System.currentTimeMillis(),
  ): TodoHistorySnapshot {
    if (snapshot.tasks.none { it.id in taskIds }) return snapshot
    val updatedTasks = snapshot.tasks.mapNotNull { task ->
      if (task.id !in taskIds) {
        task
      } else {
        rescheduleRecurringTaskForNextOccurrence(task, nowMillis)
      }
    }
    return snapshot.copy(
      tasks = updatedTasks,
    )
  }

  /**
   * Uncompletes a completed task by [taskId], restoring it from [TodoHistorySnapshot.completedTasks]
   * back to [TodoHistorySnapshot.tasks] and decrementing [TodoHistorySnapshot.completedToday].
   */
  fun uncompleteTask(snapshot: TodoHistorySnapshot, taskId: String): TodoHistorySnapshot {
    val completedTask = snapshot.completedTasks.firstOrNull { it.id == taskId } ?: return snapshot
    val updatedCompleted = snapshot.completedTasks.filter { it.id != taskId }
    val restoredTask = completedTask.copy(
      isSubtasksCollapsed = false,
      subtasks = setAllSubTasksCompletedRecursive(completedTask.subtasks, false),
    )
    return snapshot.copy(
      tasks = listOf(restoredTask) + snapshot.tasks,
      completedToday = maxOf(0, snapshot.completedToday - 1),
      completedTasks = updatedCompleted,
    )
  }

  /**
   * Uncompletes multiple completed tasks by [taskIds].
   */
  fun uncompleteTasks(snapshot: TodoHistorySnapshot, taskIds: Set<String>): TodoHistorySnapshot {
    val toRestore = snapshot.completedTasks.filter { it.id in taskIds }
    if (toRestore.isEmpty()) return snapshot
    val updatedCompleted = snapshot.completedTasks.filterNot { it.id in taskIds }
    val restoredTasks = toRestore.map { completedTask ->
      completedTask.copy(
        isSubtasksCollapsed = false,
        subtasks = setAllSubTasksCompletedRecursive(completedTask.subtasks, false),
      )
    }
    return snapshot.copy(
      tasks = restoredTasks + snapshot.tasks,
      completedToday = maxOf(0, snapshot.completedToday - restoredTasks.size),
      completedTasks = updatedCompleted,
    )
  }

  /**
   * Deletes a completed task by [taskId] from [TodoHistorySnapshot.completedTasks]
   * and decrements [TodoHistorySnapshot.completedToday].
   */
  fun deleteCompletedTask(snapshot: TodoHistorySnapshot, taskId: String): TodoHistorySnapshot {
    if (snapshot.completedTasks.none { it.id == taskId }) return snapshot
    return snapshot.copy(
      completedToday = maxOf(0, snapshot.completedToday - 1),
      completedTasks = snapshot.completedTasks.filter { it.id != taskId },
    )
  }

  /**
   * Deletes multiple completed tasks by [taskIds] and decrements [TodoHistorySnapshot.completedToday].
   */
  fun deleteCompletedTasks(snapshot: TodoHistorySnapshot, taskIds: Set<String>): TodoHistorySnapshot {
    val removedCount = snapshot.completedTasks.count { it.id in taskIds }
    if (removedCount == 0) return snapshot
    return snapshot.copy(
      completedToday = maxOf(0, snapshot.completedToday - removedCount),
      completedTasks = snapshot.completedTasks.filterNot { it.id in taskIds },
    )
  }

  private fun cloneSubTasksWithFreshIdsAndResetCompletion(
    subtasks: List<TodoSubTask>,
  ): List<TodoSubTask> {
    return subtasks.map { sub ->
      TodoSubTask(
        title = sub.title,
        isCompleted = false,
        subtasks = if (sub.subtasks.isNotEmpty()) {
          cloneSubTasksWithFreshIdsAndResetCompletion(sub.subtasks)
        } else {
          emptyList()
        },
      )
    }
  }

  /**
   * Creates a fresh active [TodoItem] instance from a saved task template [savedTask],
   * resetting subtask completion states and assigning fresh IDs.
   */
  fun instantiateSavedTask(
    savedTask: TodoItem,
    scheduledAtMillis: Long? = null,
    scheduledEndMillis: Long? = null,
    recurrenceRule: TodoRecurrenceRule? = null,
  ): TodoItem {
    return TodoItem(
      title = savedTask.title,
      notes = savedTask.notes,
      subtasks = cloneSubTasksWithFreshIdsAndResetCompletion(savedTask.subtasks),
      isSubtasksCollapsed = false,
      scheduledAtMillis = scheduledAtMillis,
      scheduledEndMillis = scheduledEndMillis,
      recurrenceRule = recurrenceRule,
    )
  }

  /**
   * Saves [task] as a template in [savedTasks], preserving its title, notes, and subtasks
   * (with completion reset to false) and deduplicating by trimmed title.
   */
  fun saveTaskAsTemplate(savedTasks: List<TodoItem>, task: TodoItem): List<TodoItem> {
    val trimmed = task.title.trim()
    if (trimmed.isEmpty()) return savedTasks
    val template = TodoItem(
      title = trimmed,
      notes = task.notes.trim(),
      subtasks = cloneSubTasksWithFreshIdsAndResetCompletion(task.subtasks),
      isSubtasksCollapsed = false,
    )
    return listOf(template) + savedTasks.filter { it.title != trimmed }
  }

  /**
   * Returns saved tasks from [savedTasks] whose title, notes, or subtasks match [query]
   * (case-insensitive), prioritizing title prefix matches followed by title substring matches
   * and subtask/notes matches.
   */
  fun getSavedTaskSuggestions(
    savedTasks: List<TodoItem>,
    query: String,
  ): List<TodoItem> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return emptyList()
    val matching = savedTasks.filter { item ->
      val itemTitle = item.title.trim()
      itemTitle.isNotEmpty() && (
        itemTitle.contains(trimmed, ignoreCase = true) ||
          item.notes.contains(trimmed, ignoreCase = true) ||
          containsSubTaskQueryRecursive(item.subtasks, trimmed)
        )
    }.distinctBy { it.title.trim().lowercase(Locale.US) }

    val (prefixMatches, otherMatches) = matching.partition { item ->
      item.title.trim().startsWith(trimmed, ignoreCase = true)
    }
    val (titleContainsMatches, metadataMatches) = otherMatches.partition { item ->
      item.title.trim().contains(trimmed, ignoreCase = true)
    }
    return prefixMatches + titleContainsMatches + metadataMatches
  }

  /**
   * Schedules or reschedules a task for [scheduledAtMillis] and an optional [scheduledEndMillis]
   * date/time range and optional [recurrenceRule]. Resets [TodoItem.notifiedAtScheduleMillis]
   * so a notification fires when [scheduledAtMillis] is reached.
   */
  fun scheduleTask(
    tasks: List<TodoItem>,
    taskId: String,
    scheduledAtMillis: Long,
    scheduledEndMillis: Long? = null,
    notes: String? = null,
    recurrenceRule: TodoRecurrenceRule? = null,
  ): List<TodoItem> {
    val normalizedEnd = scheduledEndMillis?.takeIf { it > scheduledAtMillis }
    return tasks.map { item ->
      if (item.id == taskId) {
        item.copy(
          scheduledAtMillis = scheduledAtMillis,
          scheduledEndMillis = normalizedEnd,
          notifiedAtScheduleMillis = null,
          dismissedNotificationAtScheduleMillis = null,
          notes = notes?.trim() ?: item.notes,
          recurrenceRule = recurrenceRule,
        )
      } else {
        item
      }
    }
  }

  /**
   * Schedules or reschedules multiple tasks by [taskIds].
   */
  fun scheduleTasks(
    tasks: List<TodoItem>,
    taskIds: Set<String>,
    scheduledAtMillis: Long,
    scheduledEndMillis: Long? = null,
    recurrenceRule: TodoRecurrenceRule? = null,
  ): List<TodoItem> {
    val normalizedEnd = scheduledEndMillis?.takeIf { it > scheduledAtMillis }
    return tasks.map { item ->
      if (item.id in taskIds) {
        item.copy(
          scheduledAtMillis = scheduledAtMillis,
          scheduledEndMillis = normalizedEnd,
          notifiedAtScheduleMillis = null,
          dismissedNotificationAtScheduleMillis = null,
          recurrenceRule = recurrenceRule,
        )
      } else {
        item
      }
    }
  }

  /**
   * Clears any schedule and recurrence rule from the specified task.
   */
  fun unscheduleTask(tasks: List<TodoItem>, taskId: String): List<TodoItem> {
    return tasks.map { item ->
      if (item.id == taskId) {
        item.copy(
          scheduledAtMillis = null,
          scheduledEndMillis = null,
          notifiedAtScheduleMillis = null,
          dismissedNotificationAtScheduleMillis = null,
          recurrenceRule = null,
        )
      } else {
        item
      }
    }
  }

  /**
   * Clears any schedule and recurrence rule from multiple tasks by [taskIds].
   */
  fun unscheduleTasks(tasks: List<TodoItem>, taskIds: Set<String>): List<TodoItem> {
    return tasks.map { item ->
      if (item.id in taskIds) {
        item.copy(
          scheduledAtMillis = null,
          scheduledEndMillis = null,
          notifiedAtScheduleMillis = null,
          dismissedNotificationAtScheduleMillis = null,
          recurrenceRule = null,
        )
      } else {
        item
      }
    }
  }

  /**
   * Updates the note contents of an existing task.
   */
  fun updateTaskNotes(tasks: List<TodoItem>, taskId: String, notes: String): List<TodoItem> {
    val trimmed = notes.trim()
    return tasks.map { item ->
      if (item.id == taskId) {
        item.copy(notes = trimmed)
      } else {
        item
      }
    }
  }

  /**
   * Marks that a notification has been shown for [scheduledAtMillis] on [taskId].
   */
  fun markTaskNotified(
    tasks: List<TodoItem>,
    taskId: String,
    scheduledAtMillis: Long,
  ): List<TodoItem> {
    return tasks.map { item ->
      if (item.id == taskId) {
        item.copy(notifiedAtScheduleMillis = scheduledAtMillis)
      } else {
        item
      }
    }
  }

  /**
   * Marks the active due notification / in-app card for [taskId] as dismissed for its current
   * schedule (or for [scheduledAtMillis] when provided, ignoring stale dismissals for older schedules).
   */
  fun dismissTaskNotification(
    tasks: List<TodoItem>,
    taskId: String,
    scheduledAtMillis: Long? = null,
  ): List<TodoItem> {
    return tasks.map { item ->
      if (item.id != taskId) {
        item
      } else {
        val currentScheduledAt = item.scheduledAtMillis ?: return@map item
        if (scheduledAtMillis != null && scheduledAtMillis > 0L && scheduledAtMillis != currentScheduledAt) {
          item
        } else if (item.dismissedNotificationAtScheduleMillis == currentScheduledAt) {
          item
        } else {
          item.copy(
            notifiedAtScheduleMillis = currentScheduledAt,
            dismissedNotificationAtScheduleMillis = currentScheduledAt,
          )
        }
      }
    }
  }

  /**
   * Returns all active tasks whose scheduled date/time has been reached and have not yet
   * triggered a notification for their current schedule.
   */
  fun getDueUnnotifiedTasks(
    tasks: List<TodoItem>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<TodoItem> {
    return tasks.filter { it.shouldTriggerNotification(nowMillis) }
  }

  /**
   * Returns all active tasks whose due notification is currently active (due, notified, and not
   * dismissed) ordered with the most recently due schedule first.
   */
  fun getActiveDueNotificationTasks(
    tasks: List<TodoItem>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<TodoItem> {
    return tasks
      .filter { it.hasActiveDueNotification(nowMillis) }
      .sortedByDescending { it.scheduledAtMillis ?: 0L }
  }

  /**
   * Returns the set of task IDs from [previousTasks] whose pending alarms should be cancelled
   * because they were deleted, completed, unscheduled, dismissed, or already notified in [currentTasks].
   */
  fun getTaskIdsToCancelAlarms(
    previousTasks: List<TodoItem>,
    currentTasks: List<TodoItem>,
  ): Set<String> {
    val activePendingAlarmIds = currentTasks
      .filter {
        it.scheduledAtMillis != null &&
          it.notifiedAtScheduleMillis != it.scheduledAtMillis &&
          it.dismissedNotificationAtScheduleMillis != it.scheduledAtMillis
      }
      .map { it.id }
      .toSet()
    return previousTasks
      .map { it.id }
      .filter { it !in activePendingAlarmIds }
      .toSet()
  }

  /**
   * Returns the set of task IDs whose active status-bar notifications should be dismissed when
   * transitioning from [previousTasks] to [currentTasks] (completed, deleted, unscheduled,
   * rescheduled/recurred to a new timestamp, explicitly dismissed, or no longer actively due).
   * Unrelated tasks that remain due for the same schedule are NOT included.
   */
  fun getTaskIdsToDismissNotifications(
    previousTasks: List<TodoItem>,
    currentTasks: List<TodoItem>,
    nowMillis: Long = System.currentTimeMillis(),
  ): Set<String> {
    val currentById = currentTasks.associateBy { it.id }
    val toDismiss = mutableSetOf<String>()
    previousTasks.forEach { prev ->
      val curr = currentById[prev.id]
      when {
        curr == null -> toDismiss.add(prev.id)
        curr.scheduledAtMillis == null -> toDismiss.add(prev.id)
        prev.scheduledAtMillis != null && curr.scheduledAtMillis != prev.scheduledAtMillis ->
          toDismiss.add(prev.id)
        curr.isNotificationDismissedForCurrentSchedule() -> toDismiss.add(prev.id)
        prev.hasActiveDueNotification(nowMillis) && !curr.hasActiveDueNotification(nowMillis) ->
          toDismiss.add(prev.id)
      }
    }
    return toDismiss
  }

  /**
   * Returns active tasks whose status-bar notification should be silently refreshed in place
   * (either because their title/notes/subtasks/end-time were edited while actively due, or because
   * an actively due task was restored via undo/uncomplete).
   */
  fun getTasksToRefreshNotifications(
    previousTasks: List<TodoItem>,
    currentTasks: List<TodoItem>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<TodoItem> {
    val previousById = previousTasks.associateBy { it.id }
    return currentTasks.filter { curr ->
      if (!curr.hasActiveDueNotification(nowMillis)) return@filter false
      val prev = previousById[curr.id]
      if (prev == null || !prev.hasActiveDueNotification(nowMillis) || prev.scheduledAtMillis != curr.scheduledAtMillis) {
        true
      } else {
        prev.title != curr.title ||
          prev.notes != curr.notes ||
          prev.subtasks != curr.subtasks ||
          prev.scheduledEndMillis != curr.scheduledEndMillis
      }
    }
  }

  /**
   * Evaluates a fired scheduled alarm against the active tasks in [repository].
   * If the task still exists in active tasks, is still scheduled for [scheduledAtMillis] (when provided),
   * and has not yet been notified or dismissed for that schedule, marks it notified in [repository]
   * and returns it. Returns null if the task was deleted, completed, unscheduled, rescheduled,
   * dismissed, or already notified.
   */
  @Synchronized
  fun consumeScheduledAlarm(
    repository: TodoListRepository,
    taskId: String?,
    scheduledAtMillis: Long? = null,
  ): TodoItem? {
    if (taskId.isNullOrBlank()) return null
    val tasks = repository.loadTasks()
    val matchingTask = tasks.firstOrNull { it.id == taskId } ?: return null
    val currentScheduledAt = matchingTask.scheduledAtMillis ?: return null
    if (scheduledAtMillis != null && scheduledAtMillis > 0L && scheduledAtMillis != currentScheduledAt) {
      return null
    }
    if (matchingTask.notifiedAtScheduleMillis == currentScheduledAt) {
      return null
    }
    if (matchingTask.dismissedNotificationAtScheduleMillis == currentScheduledAt) {
      return null
    }
    val updated = markTaskNotified(tasks, matchingTask.id, currentScheduledAt)
    repository.saveTasks(updated)
    return matchingTask
  }

  /**
   * Formats a scheduled timestamp or date/time range into a concise human-readable label.
   */
  fun formatScheduleLabel(
    scheduledAtMillis: Long,
    scheduledEndMillis: Long? = null,
    nowMillis: Long = System.currentTimeMillis(),
  ): String {
    val timeFormat = SimpleDateFormat("h:mm a", Locale.US)
    val shortDateFormat = SimpleDateFormat("MMM d", Locale.US)
    val fullDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)

    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val startCal = Calendar.getInstance().apply { timeInMillis = scheduledAtMillis }

    fun formatDayPrefix(cal: Calendar): String {
      val sameYear = cal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
      val dayDiff = if (sameYear) {
        cal.get(Calendar.DAY_OF_YEAR) - nowCal.get(Calendar.DAY_OF_YEAR)
      } else {
        Int.MIN_VALUE
      }
      return when {
        sameYear && dayDiff == 0 -> "Today"
        sameYear && dayDiff == 1 -> "Tomorrow"
        sameYear && dayDiff == -1 -> "Yesterday"
        sameYear -> shortDateFormat.format(Date(cal.timeInMillis))
        else -> fullDateFormat.format(Date(cal.timeInMillis))
      }
    }

    val startDayLabel = formatDayPrefix(startCal)
    val startTimeLabel = timeFormat.format(Date(scheduledAtMillis))

    val validEnd = scheduledEndMillis?.takeIf { it > scheduledAtMillis }
      ?: return "$startDayLabel, $startTimeLabel"

    val endCal = Calendar.getInstance().apply { timeInMillis = validEnd }
    val endTimeLabel = timeFormat.format(Date(validEnd))
    val sameDay = startCal.get(Calendar.YEAR) == endCal.get(Calendar.YEAR) &&
      startCal.get(Calendar.DAY_OF_YEAR) == endCal.get(Calendar.DAY_OF_YEAR)

    return if (sameDay) {
      "$startDayLabel, $startTimeLabel – $endTimeLabel"
    } else {
      val endDayLabel = formatDayPrefix(endCal)
      "$startDayLabel, $startTimeLabel – $endDayLabel, $endTimeLabel"
    }
  }
}
