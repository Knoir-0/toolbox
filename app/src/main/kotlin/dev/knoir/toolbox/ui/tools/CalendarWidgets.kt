package dev.knoir.toolbox.ui.tools

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import dev.knoir.toolbox.R
import dev.knoir.toolbox.ui.main.createCalendarWidgetIntent
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A single row item inside the scrollable [ListView] of the Calendar Schedule Home Screen AppWidget
 * ([CalendarWidgetProvider]), matching the Google Calendar Schedule (Agenda) view in [CalendarScreen]:
 * - Left Date Column (weekday + circular/hexagonal date badge, shown on the first item of each day)
 * - Right 14.dp Event Card (or empty "No events scheduled for Today" card when [occurrence] is `null`)
 */
@Immutable
data class CalendarWidgetScheduleItem(
  val day: CalendarDay,
  val isToday: Boolean,
  val showDateBadge: Boolean,
  val occurrence: CalendarEventOccurrence?,
) {
  val itemId: String
    get() = occurrence?.instanceId ?: "empty_${day.dateKey}"
}

/**
 * Snapshot of the upcoming schedule rendered by the Calendar Schedule Home Screen AppWidget ([CalendarWidgetProvider]).
 */
@Immutable
data class CalendarWidgetState(
  val focusedDay: CalendarDay,
  val today: CalendarDay,
  val isToday: Boolean,
  val occurrences: List<CalendarEventOccurrence>,
  val scheduleItems: List<CalendarWidgetScheduleItem> = emptyList(),
  val headerTitle: String,
  val headerSubtitle: String,
  val dayNumberText: String,
  val dayOfWeekText: String,
  val agendaSummaryText: String,
  val palette: ToolboxWidgetPalette,
  val hexagonIconButtons: Boolean = palette.hexagonIconButtons,
  val iconButtonBackgroundRes: Int = palette.iconButtonBackgroundRes,
)

/**
 * Snapshot of the monthly 6×7 calendar grid rendered by the Calendar Month Home Screen AppWidget ([CalendarMonthWidgetProvider]).
 */
@Immutable
data class CalendarMonthWidgetState(
  val focusedMonthDay: CalendarDay,
  val year: Int,
  val month: Int,
  val today: CalendarDay,
  val isCurrentMonth: Boolean,
  val gridDays: List<CalendarDay>,
  val occurrencesByDay: Map<CalendarDay, List<CalendarEventOccurrence>>,
  val totalMonthOccurrences: Int,
  val headerTitle: String,
  val headerSubtitle: String,
  val badgeDayNumberText: String,
  val palette: ToolboxWidgetPalette,
  val hexagonIconButtons: Boolean = palette.hexagonIconButtons,
  val iconButtonBackgroundRes: Int = palette.iconButtonBackgroundRes,
)

/**
 * Central state resolver, day & month navigation handler, and RemoteViews builder for the two
 * Calendar Home Screen AppWidgets:
 * 1. **Calendar Schedule** ([CalendarWidgetProvider]): Surfaces the focused day's Google Calendar schedule
 *    (events, all-day holidays, and scheduled To-Do tasks) with `<` (Previous Day), `Today` reset,
 *    `>` (Next Day), and `+` (New Event) controls. Opens Calendar in [CalendarViewMode.SCHEDULE].
 * 2. **Calendar Month** ([CalendarMonthWidgetProvider]): Surfaces the full 6×7 Sunday-aligned monthly
 *    grid with weekday headers, highlighted Today badge, and colored event dots per day cell, paired with
 *    `<` (Previous Month), `Today` reset, `>` (Next Month), and `+` (New Event) controls. Opens Calendar
 *    in [CalendarViewMode.MONTH].
 *
 * Strictly follows `DESIGN_LANGUAGE.md` Section 5.8 (`16.dp` outer corner radius,
 * `@android:id/background` + `clipToOutline="true"` launcher opt-out, inset `1.dp` border stroke,
 * and automatic Hexagonify badge support).
 */
object CalendarWidgets {

  const val ACTION_WIDGET_REFRESH = "dev.knoir.toolbox.calendar.ACTION_WIDGET_REFRESH"
  const val ACTION_WIDGET_PREV_DAY = "dev.knoir.toolbox.calendar.ACTION_WIDGET_PREV_DAY"
  const val ACTION_WIDGET_NEXT_DAY = "dev.knoir.toolbox.calendar.ACTION_WIDGET_NEXT_DAY"
  const val ACTION_WIDGET_TODAY = "dev.knoir.toolbox.calendar.ACTION_WIDGET_TODAY"
  const val ACTION_WIDGET_ITEM_CLICK = "dev.knoir.toolbox.calendar.ACTION_WIDGET_ITEM_CLICK"

  const val EXTRA_EVENT_ID = "extra_calendar_widget_event_id"
  const val EXTRA_DATE_KEY = "extra_calendar_widget_date_key"
  const val EXTRA_ITEM_CLICK_ACTION = "extra_calendar_widget_item_click_action"
  const val ITEM_CLICK_ACTION_OPEN_EVENT = "open_event"
  const val ITEM_CLICK_ACTION_OPEN_DAY = "open_day"
  const val ITEM_CLICK_ACTION_TOGGLE_FAVORITE = "toggle_favorite"

  const val ACTION_MONTH_WIDGET_REFRESH = "dev.knoir.toolbox.calendar.ACTION_MONTH_WIDGET_REFRESH"
  const val ACTION_MONTH_WIDGET_PREV_MONTH = "dev.knoir.toolbox.calendar.ACTION_MONTH_WIDGET_PREV_MONTH"
  const val ACTION_MONTH_WIDGET_NEXT_MONTH = "dev.knoir.toolbox.calendar.ACTION_MONTH_WIDGET_NEXT_MONTH"
  const val ACTION_MONTH_WIDGET_TODAY = "dev.knoir.toolbox.calendar.ACTION_MONTH_WIDGET_TODAY"

  const val KEY_WIDGET_FOCUSED_DATE_KEY = "calendar_widget_focused_date_key"
  const val KEY_MONTH_WIDGET_FOCUSED_DATE_KEY = "calendar_month_widget_focused_date_key"
  const val WIDGET_CORNER_RADIUS_DP = 16f

  private const val REQUEST_CODE_OPEN_CALENDAR_BASE = 9600
  private const val REQUEST_CODE_ADD_EVENT_BASE = 9700
  private const val REQUEST_CODE_PREV_DAY_BASE = 9800
  private const val REQUEST_CODE_NEXT_DAY_BASE = 9900
  private const val REQUEST_CODE_TODAY_BASE = 9950
  private const val REQUEST_CODE_ITEM_TEMPLATE_BASE = 10000

  private const val REQUEST_CODE_OPEN_MONTH_CALENDAR_BASE = 10100
  private const val REQUEST_CODE_MONTH_ADD_EVENT_BASE = 10200
  private const val REQUEST_CODE_PREV_MONTH_BASE = 10300
  private const val REQUEST_CODE_NEXT_MONTH_BASE = 10400
  private const val REQUEST_CODE_MONTH_TODAY_BASE = 10450

  private const val PENDING_INTENT_SLOTS_PER_WIDGET = 16
  private val REQUEST_CODE_SLOTS = listOf(
    REQUEST_CODE_OPEN_CALENDAR_BASE,
    REQUEST_CODE_ADD_EVENT_BASE,
    REQUEST_CODE_PREV_DAY_BASE,
    REQUEST_CODE_NEXT_DAY_BASE,
    REQUEST_CODE_TODAY_BASE,
    REQUEST_CODE_ITEM_TEMPLATE_BASE,
    REQUEST_CODE_OPEN_MONTH_CALENDAR_BASE,
    REQUEST_CODE_MONTH_ADD_EVENT_BASE,
    REQUEST_CODE_PREV_MONTH_BASE,
    REQUEST_CODE_NEXT_MONTH_BASE,
    REQUEST_CODE_MONTH_TODAY_BASE,
  )

  @Volatile
  private var inMemoryFocusedDay: CalendarDay? = null

  @Volatile
  private var inMemoryFocusedMonthDay: CalendarDay? = null

  private val inMemoryFocusedMonthDays = java.util.concurrent.ConcurrentHashMap<Int, CalendarDay>()

  fun clearInMemoryStateForTesting() {
    inMemoryFocusedDay = null
    inMemoryFocusedMonthDay = null
    inMemoryFocusedMonthDays.clear()
  }

  // ---------------------------------------------------------------------------
  // 1. Schedule Widget Focused Day State
  // ---------------------------------------------------------------------------

  fun loadFocusedDay(
    context: Context? = null,
    defaultDay: CalendarDay = CalendarDay.today(),
  ): CalendarDay {
    if (context != null) {
      try {
        val prefs = context.getSharedPreferences(CALENDAR_PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_WIDGET_FOCUSED_DATE_KEY, null)
        val parsed = CalendarDay.fromDateKeyOrNull(raw)
        if (parsed != null) {
          inMemoryFocusedDay = parsed
          return parsed
        }
      } catch (_: Throwable) {}
    }
    return inMemoryFocusedDay ?: defaultDay
  }

  fun saveFocusedDay(
    context: Context?,
    day: CalendarDay,
  ): CalendarDay {
    inMemoryFocusedDay = day
    if (context != null) {
      try {
        val prefs = context.getSharedPreferences(CALENDAR_PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_WIDGET_FOCUSED_DATE_KEY, day.dateKey).apply()
      } catch (_: Throwable) {}
    }
    return day
  }

  fun stepFocusedDay(
    context: Context?,
    deltaDays: Int,
    currentDayOverride: CalendarDay? = null,
  ): CalendarDay {
    val current = currentDayOverride ?: loadFocusedDay(context)
    val next = current.plusDays(deltaDays)
    return saveFocusedDay(context, next)
  }

  fun resetFocusedDayToToday(
    context: Context?,
    today: CalendarDay = CalendarDay.today(),
  ): CalendarDay {
    return saveFocusedDay(context, today)
  }

  // ---------------------------------------------------------------------------
  // 2. Month Widget Focused Month State
  // ---------------------------------------------------------------------------

  fun loadFocusedMonthDay(
    context: Context? = null,
    defaultDay: CalendarDay = CalendarDay.today(),
    appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
  ): CalendarDay {
    val isPerWidget = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
    if (context != null) {
      try {
        val prefs = context.getSharedPreferences(CALENDAR_PREFS_NAME, Context.MODE_PRIVATE)
        val key = if (isPerWidget) {
          monthWidgetFocusedDateKey(appWidgetId)
        } else {
          KEY_MONTH_WIDGET_FOCUSED_DATE_KEY
        }
        val raw = prefs.getString(key, null)
        val parsed = CalendarDay.fromDateKeyOrNull(raw)
        if (parsed != null) {
          if (isPerWidget) {
            inMemoryFocusedMonthDays[appWidgetId] = parsed
          } else {
            inMemoryFocusedMonthDay = parsed
          }
          return parsed
        }
      } catch (_: Throwable) {}
    }
    if (isPerWidget) {
      inMemoryFocusedMonthDays[appWidgetId]?.let { return it }
    }
    return inMemoryFocusedMonthDay ?: defaultDay
  }

  fun saveFocusedMonthDay(
    context: Context?,
    day: CalendarDay,
    appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
  ): CalendarDay {
    val isPerWidget = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
    if (isPerWidget) {
      inMemoryFocusedMonthDays[appWidgetId] = day
    } else {
      inMemoryFocusedMonthDay = day
    }
    if (context != null) {
      try {
        val prefs = context.getSharedPreferences(CALENDAR_PREFS_NAME, Context.MODE_PRIVATE)
        val key = if (isPerWidget) monthWidgetFocusedDateKey(appWidgetId) else KEY_MONTH_WIDGET_FOCUSED_DATE_KEY
        prefs.edit().putString(key, day.dateKey).apply()
      } catch (_: Throwable) {}
    }
    return day
  }

  fun stepFocusedMonth(
    context: Context?,
    deltaMonths: Int,
    currentDayOverride: CalendarDay? = null,
    appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
  ): CalendarDay {
    val current = currentDayOverride ?: loadFocusedMonthDay(context, appWidgetId = appWidgetId)
    val next = current.plusMonths(deltaMonths)
    return saveFocusedMonthDay(context, next, appWidgetId)
  }

  fun resetFocusedMonthToToday(
    context: Context?,
    today: CalendarDay = CalendarDay.today(),
    appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
  ): CalendarDay {
    return saveFocusedMonthDay(context, today, appWidgetId)
  }

  /** SharedPreferences key holding the focused month of a single Month widget instance. */
  fun monthWidgetFocusedDateKey(appWidgetId: Int): String = "${KEY_MONTH_WIDGET_FOCUSED_DATE_KEY}_$appWidgetId"

  /** Removes the per-instance focused month state of deleted Month widgets. */
  fun clearMonthWidgetState(
    context: Context?,
    appWidgetIds: IntArray,
  ) {
    appWidgetIds.forEach { inMemoryFocusedMonthDays.remove(it) }
    if (context == null || appWidgetIds.isEmpty()) return
    try {
      val prefs = context.getSharedPreferences(CALENDAR_PREFS_NAME, Context.MODE_PRIVATE)
      val editor = prefs.edit()
      appWidgetIds.forEach { editor.remove(monthWidgetFocusedDateKey(it)) }
      editor.apply()
    } catch (_: Throwable) {}
  }

  /**
   * Returns a [PendingIntent] request code unique per `(appWidgetId, action slot)` so multiple widget
   * instances never overwrite each other's [PendingIntent]s via `FLAG_UPDATE_CURRENT`.
   */
  fun widgetPendingIntentRequestCode(
    appWidgetId: Int,
    requestCodeBase: Int,
  ): Int {
    val slot = REQUEST_CODE_SLOTS.indexOf(requestCodeBase).let { idx ->
      if (idx >= 0) idx else Math.floorMod(requestCodeBase, PENDING_INTENT_SLOTS_PER_WIDGET)
    }
    return appWidgetId * PENDING_INTENT_SLOTS_PER_WIDGET + slot
  }

  // ---------------------------------------------------------------------------
  // 3. State Resolution (Schedule & Month)
  // ---------------------------------------------------------------------------

  fun formatAgendaLines(occurrences: List<CalendarEventOccurrence>): String {
    if (occurrences.isEmpty()) {
      return "No events scheduled • Tap + to create an event"
    }
    return occurrences.take(5).joinToString("\n") { occ ->
      val ev = occ.event
      val timePrefix = if (ev.isAllDay) {
        "All day"
      } else {
        CalendarEngine.formatTime(occ.instanceStartMillis)
      }
      val locSuffix = if (ev.location.isNotBlank() && !ev.isReadOnlyBuiltIn) " (${ev.location})" else ""
      "• $timePrefix — ${ev.title}$locSuffix"
    }.let { text ->
      if (occurrences.size > 5) {
        "$text\n+${occurrences.size - 5} more scheduled"
      } else {
        text
      }
    }
  }

  private fun collectAllEventsForYears(
    context: Context?,
    calendarRepository: CalendarRepository?,
    todoRepository: TodoListRepository?,
    years: Set<Int>,
    themePrimaryArgb: Int? = null,
  ): Pair<List<CalendarEvent>, Boolean> {
    val isCalendarGranted = calendarRepository?.isDeviceCalendarAccessGranted() != false
    if (!isCalendarGranted) {
      return emptyList<CalendarEvent>() to false
    }
    val userEvents = calendarRepository?.loadEvents().orEmpty()
    val showTodos = calendarRepository?.getShowTodos() ?: true
    val deviceEvents = if (context != null) {
      DeviceCalendarHelper.queryEventsForYears(
        context = context,
        years = years,
        repository = calendarRepository,
      )
    } else {
      emptyList()
    }

    val todoEvents = if (showTodos && todoRepository != null) {
      CalendarEngine.projectTodoTasksToCalendarEvents(
        tasks = todoRepository.loadTasks(),
        completedTasks = todoRepository.loadCompletedTasks(getTodayDateKey()),
        themeColorArgb = themePrimaryArgb,
      )
    } else {
      emptyList()
    }

    return (userEvents + deviceEvents + todoEvents) to showTodos
  }

  fun buildScheduleItemMetadata(event: CalendarEvent): String = buildScheduleItemMetadata(event, null)

  /**
   * Builds the `Time • Source • Recurrence • Location` metadata row. When [occurrence] is provided
   * its instance start/end times are shown (instead of the series master's first occurrence), and
   * custom recurrences surface their short label (e.g. "Every 2 weeks") via
   * [CalendarEvent.recurrenceShortLabel].
   */
  fun buildScheduleItemMetadata(
    event: CalendarEvent,
    occurrence: CalendarEventOccurrence?,
  ): String {
    val startMillis = occurrence?.instanceStartMillis ?: event.startMillis
    val endMillis = occurrence?.instanceEndMillis ?: event.endMillis
    return buildList {
      add(CalendarEngine.formatTimeRange(startMillis, endMillis, event.isAllDay))
      add(event.calendarSourceLabel)
      if (event.isRecurring) {
        event.recurrenceShortLabel.takeIf { it.isNotBlank() }?.let { add(it) }
      }
      if (event.location.isNotBlank()) {
        add(event.location)
      }
    }.joinToString(" • ")
  }

  fun resolveWidgetState(
    context: Context? = null,
    calendarRepository: CalendarRepository? = context?.let { SharedPreferencesCalendarRepository(it) },
    todoRepository: TodoListRepository? = context?.let { SharedPreferencesTodoListRepository(it) },
    focusedDayOverride: CalendarDay? = null,
    todayOverride: CalendarDay = CalendarDay.today(),
    nowMillis: Long = 0L,
  ): CalendarWidgetState {
    val today = todayOverride
    val rawFocusedDay = focusedDayOverride ?: loadFocusedDay(context, defaultDay = today)
    // Never focus on a past day in the Schedule widget
    val focusedDay = maxOf(rawFocusedDay, today)
    val isToday = focusedDay == today

    val palette = TodoListWidgets.resolveWidgetPalette(context)
    val yearsToLoad = buildSet {
      add(focusedDay.year)
      if (focusedDay.month >= 11) add(focusedDay.year + 1)
    }
    val (allEvents, showTodos) = collectAllEventsForYears(
      context = context,
      calendarRepository = calendarRepository,
      todoRepository = todoRepository,
      years = yearsToLoad,
      themePrimaryArgb = palette.primaryArgb,
    )

    val upcomingDaysMap = CalendarEngine.buildUpcomingScheduleDays(
      events = allEvents,
      anchorDay = focusedDay,
      today = today,
      nowMillis = nowMillis,
      showTodos = showTodos,
    )

    val focusedDayOccurrences = upcomingDaysMap[focusedDay]
      ?: CalendarEngine.filterUpcomingOccurrences(
        occurrences = CalendarEngine.occurrencesForDay(
          events = allEvents,
          day = focusedDay,
          showTodos = showTodos,
        ),
        today = today,
        nowMillis = nowMillis,
      )
    val allUpcomingOccurrences = upcomingDaysMap.values.flatten()
    val occurrences = if (focusedDayOccurrences.isNotEmpty()) {
      focusedDayOccurrences
    } else {
      allUpcomingOccurrences
    }

    val scheduleItems = buildList {
      upcomingDaysMap.forEach { (day, dayOccs) ->
        val dayIsToday = day == today
        if (dayOccs.isEmpty()) {
          add(
            CalendarWidgetScheduleItem(
              day = day,
              isToday = dayIsToday,
              showDateBadge = true,
              occurrence = null,
            )
          )
        } else {
          dayOccs.forEachIndexed { idx, occ ->
            add(
              CalendarWidgetScheduleItem(
                day = day,
                isToday = dayIsToday,
                showDateBadge = idx == 0,
                occurrence = occ,
              )
            )
          }
        }
      }
    }

    val headerTitle = if (isToday) {
      "Today • ${focusedDay.monthShortName} ${focusedDay.dayOfMonth}"
    } else {
      "${focusedDay.dayOfWeekShortLabel}, ${focusedDay.monthShortName} ${focusedDay.dayOfMonth}, ${focusedDay.year}"
    }
    val countLabel = when (val c = allUpcomingOccurrences.size) {
      0 -> "No upcoming events"
      1 -> "1 event scheduled"
      else -> "$c events scheduled"
    }
    val headerSubtitle = "${focusedDay.monthFullName} ${focusedDay.year} • $countLabel"

    return CalendarWidgetState(
      focusedDay = focusedDay,
      today = today,
      isToday = isToday,
      occurrences = occurrences,
      scheduleItems = scheduleItems,
      headerTitle = headerTitle,
      headerSubtitle = headerSubtitle,
      dayNumberText = focusedDay.dayOfMonth.toString(),
      dayOfWeekText = focusedDay.dayOfWeekShortLabel.uppercase(),
      agendaSummaryText = formatAgendaLines(occurrences),
      palette = palette,
    )
  }

  fun resolveMonthWidgetState(
    context: Context? = null,
    calendarRepository: CalendarRepository? = context?.let { SharedPreferencesCalendarRepository(it) },
    todoRepository: TodoListRepository? = context?.let { SharedPreferencesTodoListRepository(it) },
    focusedMonthDayOverride: CalendarDay? = null,
    todayOverride: CalendarDay = CalendarDay.today(),
    appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
  ): CalendarMonthWidgetState {
    val today = todayOverride
    val focusedDay = focusedMonthDayOverride
      ?: loadFocusedMonthDay(context, defaultDay = today, appWidgetId = appWidgetId)
    val year = focusedDay.year
    val month = focusedDay.month.coerceIn(1, 12)
    val isCurrentMonth = year == today.year && month == today.month

    val palette = TodoListWidgets.resolveWidgetPalette(context)
    val gridDays = CalendarEngine.buildMonthGridDays(year, month)
    val yearsInGrid = gridDays.map { it.year }.toSet()
    val (allEvents, showTodos) = collectAllEventsForYears(
      context = context,
      calendarRepository = calendarRepository,
      todoRepository = todoRepository,
      years = yearsInGrid,
      themePrimaryArgb = palette.primaryArgb,
    )

    val occurrencesByDay = CalendarEngine.occurrencesForDays(
      events = allEvents,
      days = gridDays,
      showTodos = showTodos,
    )

    val currentMonthDays = gridDays.filter { it.year == year && it.month == month }
    val totalMonthOccurrences = currentMonthDays.sumOf { d -> occurrencesByDay[d].orEmpty().size }
    val todayOccurrencesCount = occurrencesByDay[today].orEmpty().size

    val headerTitle = CalendarEngine.formatMonthYearTitle(year, month)
    val countText = when (totalMonthOccurrences) {
      0 -> "No events this month"
      1 -> "1 event this month"
      else -> "$totalMonthOccurrences events this month"
    }
    val headerSubtitle = if (isCurrentMonth) {
      val todayPart = when (todayOccurrencesCount) {
        0 -> "Today: Free"
        1 -> "Today: 1 event"
        else -> "Today: $todayOccurrencesCount events"
      }
      "$todayPart • $countText"
    } else {
      "Month View • $countText"
    }

    return CalendarMonthWidgetState(
      focusedMonthDay = if (isCurrentMonth) today else CalendarDay(year, month, 1),
      year = year,
      month = month,
      today = today,
      isCurrentMonth = isCurrentMonth,
      gridDays = gridDays,
      occurrencesByDay = occurrencesByDay,
      totalMonthOccurrences = totalMonthOccurrences,
      headerTitle = headerTitle,
      headerSubtitle = headerSubtitle,
      badgeDayNumberText = today.dayOfMonth.toString(),
      palette = palette,
    )
  }

  // ---------------------------------------------------------------------------
  // 4. Bitmap Rendering (Background & Month 6×7 Grid)
  // ---------------------------------------------------------------------------

  fun renderWidgetBackgroundBitmap(
    palette: ToolboxWidgetPalette,
    widthPx: Int = 520,
    heightPx: Int = 260,
    cornerRadiusPx: Float = 32f,
    borderWidthPx: Float = 2f,
  ): Bitmap? {
    return TodoListWidgets.renderWidgetBackgroundBitmap(
      palette = palette,
      widthPx = widthPx,
      heightPx = heightPx,
      cornerRadiusPx = cornerRadiusPx,
      borderWidthPx = borderWidthPx,
    )
  }

  private fun withAlpha(argb: Int, alphaFraction: Float): Int =
    ToolboxWidgetKit.withAlpha(argb, alphaFraction)

  private fun drawVerticalHexagon(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    paint: Paint,
  ) {
    val path = Path()
    for (i in 0 until 6) {
      val angleRad = Math.toRadians((60.0 * i) - 90.0)
      val x = cx + (radius * cos(angleRad)).toFloat()
      val y = cy + (radius * sin(angleRad)).toFloat()
      if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    canvas.drawPath(path, paint)
  }

  /**
   * Renders the 6×7 Sunday-aligned monthly calendar grid bitmap inside a `14.dp` rounded card
   * with weekday headers (`S M T W T F S`), circular/hexagonal Today highlight, and colored
   * Google Calendar event dots underneath each day with scheduled occurrences.
   */
  fun renderMonthGridBitmap(
    state: CalendarMonthWidgetState,
    widthPx: Int = 520,
    heightPx: Int = 340,
    cornerRadiusPx: Float = 28f,
    borderWidthPx: Float = 2f,
  ): Bitmap? {
    val safeW = widthPx.coerceIn(180, 1100)
    val safeH = heightPx.coerceIn(120, 1100)
    return try {
      val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      val palette = state.palette
      val w = safeW.toFloat()
      val h = safeH.toFloat()

      // 1. Inner 14.dp Card Fill & Border (chamfered octagon when Hexagonify is enabled)
      val cardRadius = min(cornerRadiusPx, min(w, h) * 0.5f)
      val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = palette.itemCardArgb
      }
      if (palette.hexagonIconButtons) {
        val chamfer = ToolboxWidgetKit.computeOctagonChamferPx(w, h, cardRadius)
        canvas.drawPath(ToolboxWidgetKit.buildOctagonRectPath(0f, 0f, w, h, chamfer), fillPaint)
        if (borderWidthPx > 0f) {
          val inset = max(borderWidthPx, 1f)
          val insetChamfer = (chamfer - inset * 0.58578644f).coerceIn(0f, min(w - inset * 2f, h - inset * 2f) * 0.5f)
          val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderWidthPx
            strokeJoin = Paint.Join.MITER
            color = palette.borderArgb
          }
          canvas.drawPath(
            ToolboxWidgetKit.buildOctagonRectPath(inset, inset, w - inset, h - inset, insetChamfer),
            borderPaint,
          )
        }
      } else {
        canvas.drawRoundRect(RectF(0f, 0f, w, h), cardRadius, cardRadius, fillPaint)

        if (borderWidthPx > 0f) {
          val inset = max(borderWidthPx, 1f)
          val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderWidthPx
            color = palette.borderArgb
          }
          val r = max(0f, cardRadius - inset * 0.5f)
          canvas.drawRoundRect(RectF(inset, inset, w - inset, h - inset), r, r, borderPaint)
        }
      }

      val padX = max(8f, w * 0.025f)
      val padY = max(6f, h * 0.03f)
      val innerW = (w - padX * 2f).coerceAtLeast(70f)
      val innerH = (h - padY * 2f).coerceAtLeast(70f)
      val colW = innerW / 7f

      // Header row takes ~14% of inner height; 6 weeks share the remaining 86%
      val headerH = (innerH * 0.14f).coerceIn(16f, 42f)
      val rowH = ((innerH - headerH) / 6f).coerceAtLeast(14f)

      // 2. Weekday Headers (S M T W T F S)
      val weekdayLabels = arrayOf("S", "M", "T", "W", "T", "F", "S")
      val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = min(headerH * 0.65f, colW * 0.42f).coerceIn(10f, 28f)
      }
      val headerFontMetrics = headerTextPaint.fontMetrics
      val headerBaselineY = padY + (headerH * 0.5f) - (headerFontMetrics.ascent + headerFontMetrics.descent) * 0.5f

      for (col in 0 until 7) {
        val cx = padX + col * colW + colW * 0.5f
        val isWeekend = col == 0 || col == 6
        headerTextPaint.color = if (isWeekend) palette.primaryArgb else palette.onSurfaceVariantArgb
        canvas.drawText(weekdayLabels[col], cx, headerBaselineY, headerTextPaint)
      }

      // Subtle divider below weekday header
      val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(palette.borderArgb, 0.55f)
        strokeWidth = max(1f, borderWidthPx * 0.65f)
      }
      canvas.drawLine(padX, padY + headerH, w - padX, padY + headerH, dividerPaint)

      // 3. 6 Weeks × 7 Days Grid
      val dayTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = min(rowH * 0.46f, colW * 0.42f).coerceIn(10f, 30f)
      }
      val badgeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = palette.primaryArgb
      }
      val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
      }

      val gridDays = state.gridDays
      for (index in 0 until min(42, gridDays.size)) {
        val day = gridDays[index]
        val row = index / 7
        val col = index % 7
        val cellLeft = padX + col * colW
        val cellTop = padY + headerH + row * rowH
        val cx = cellLeft + colW * 0.5f
        val numberCy = cellTop + rowH * 0.43f

        val isInFocusedMonth = day.year == state.year && day.month == state.month
        val isToday = day == state.today
        val dayOccurrences = state.occurrencesByDay[day].orEmpty()

        if (isToday) {
          val badgeRadius = min(colW, rowH) * 0.34f
          if (state.hexagonIconButtons) {
            drawVerticalHexagon(canvas, cx, numberCy, badgeRadius, badgeFillPaint)
          } else {
            canvas.drawCircle(cx, numberCy, badgeRadius, badgeFillPaint)
          }
        }

        dayTextPaint.typeface = Typeface.create(
          Typeface.DEFAULT,
          if (isToday || dayOccurrences.isNotEmpty()) Typeface.BOLD else Typeface.NORMAL,
        )
        dayTextPaint.color = when {
          isToday -> palette.onPrimaryArgb
          isInFocusedMonth -> palette.onSurfaceArgb
          else -> withAlpha(palette.onSurfaceVariantArgb, 0.42f)
        }

        val fm = dayTextPaint.fontMetrics
        val textBaseline = numberCy - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(day.dayOfMonth.toString(), cx, textBaseline, dayTextPaint)

        // Up to 3 colored event dots below the day number
        if (dayOccurrences.isNotEmpty()) {
          val previewDots = dayOccurrences.take(3)
          val dotRadius = min(colW, rowH).coerceAtLeast(14f) * 0.075f
          val dotSpacing = dotRadius * 2.7f
          val totalDotsWidth = (previewDots.size - 1) * dotSpacing
          val startDotX = cx - totalDotsWidth * 0.5f
          val dotY = cellTop + rowH * 0.82f

          previewDots.forEachIndexed { dotIdx, occ ->
            dotPaint.color = if (occ.event.isTodoTask) {
              palette.primaryArgb
            } else {
              occ.event.color.accentColor.toArgb()
            }
            canvas.drawCircle(startDotX + dotIdx * dotSpacing, dotY, dotRadius, dotPaint)
          }
        }
      }

      bitmap
    } catch (_: Throwable) {
      null
    }
  }

  // ---------------------------------------------------------------------------
  // 5. PendingIntents & RemoteViews Builders
  // ---------------------------------------------------------------------------

  fun buildOpenCalendarPendingIntent(
    context: Context,
    appWidgetId: Int,
    day: CalendarDay,
    openAddEvent: Boolean = false,
    viewMode: CalendarViewMode = CalendarViewMode.SCHEDULE,
    requestCodeBase: Int = if (openAddEvent) REQUEST_CODE_ADD_EVENT_BASE else REQUEST_CODE_OPEN_CALENDAR_BASE,
  ): PendingIntent {
    val intent = createCalendarWidgetIntent(
      context = context,
      dateKey = day.dateKey,
      openAddEvent = openAddEvent,
      viewModeName = viewMode.name,
    )
    return PendingIntent.getActivity(
      context,
      widgetPendingIntentRequestCode(appWidgetId, requestCodeBase),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  fun buildDayActionBroadcastPendingIntent(
    context: Context,
    appWidgetId: Int,
    action: String,
    requestCodeBase: Int,
    providerClass: Class<*> = CalendarWidgetProvider::class.java,
    mutable: Boolean = false,
  ): PendingIntent {
    val intent = Intent(context, providerClass).apply {
      this.action = action
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
      setPackage(context.packageName)
      // Distinct data URI per (widget, action) keeps broadcast PendingIntents from being merged.
      data = Uri.parse("toolbox-calendar-widget://$appWidgetId/$action/$requestCodeBase")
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
      widgetPendingIntentRequestCode(appWidgetId, requestCodeBase),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or mutabilityFlag,
    )
  }

  /**
   * Builds the [RemoteViews] for a single row in the Calendar Schedule widget's scrollable [ListView],
   * matching [GoogleCalendarScheduleAgendaView] and [CalendarEventListCard] in [CalendarScreen].
   */
  fun buildScheduleItemRemoteViews(
    context: Context,
    item: CalendarWidgetScheduleItem,
    palette: ToolboxWidgetPalette = TodoListWidgets.resolveWidgetPalette(context),
  ): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_calendar_schedule_item)
    val day = item.day
    val isToday = item.isToday

    // 1. Left Date Column (Weekday + Circular/Hexagonal Date Badge)
    if (item.showDateBadge) {
      views.setViewVisibility(R.id.widget_calendar_schedule_date_column, View.VISIBLE)
      views.setTextViewText(R.id.widget_calendar_schedule_day_of_week, day.dayOfWeekShortLabel.uppercase())
      views.setTextColor(
        R.id.widget_calendar_schedule_day_of_week,
        if (isToday) palette.primaryArgb else palette.onSurfaceVariantArgb,
      )
      views.setImageViewResource(
        R.id.widget_calendar_schedule_day_badge_bg,
        palette.iconButtonBackgroundRes,
      )
      views.setInt(
        R.id.widget_calendar_schedule_day_badge_bg,
        "setColorFilter",
        if (isToday) palette.primaryArgb else palette.itemCardArgb,
      )
      views.setTextViewText(R.id.widget_calendar_schedule_day_number, day.dayOfMonth.toString())
      views.setTextColor(
        R.id.widget_calendar_schedule_day_number,
        if (isToday) palette.onPrimaryArgb else palette.onSurfaceArgb,
      )
    } else {
      views.setViewVisibility(R.id.widget_calendar_schedule_date_column, View.INVISIBLE)
    }

    val openDayFillIn = Intent().apply {
      putExtra(EXTRA_DATE_KEY, day.dateKey)
      putExtra(EXTRA_ITEM_CLICK_ACTION, ITEM_CLICK_ACTION_OPEN_DAY)
    }
    views.setOnClickFillInIntent(R.id.widget_calendar_schedule_date_column, openDayFillIn)
    views.setOnClickFillInIntent(R.id.widget_calendar_schedule_day_badge, openDayFillIn)

    // 2. Right Event Card (or Empty Today Card)
    val occurrence = item.occurrence

    if (occurrence == null) {
      val defaultBorderArgb = MusicPlayerWidgets.colorToArgb(
        lerp(
          Color(palette.itemCardArgb),
          Color(palette.borderArgb or 0xFF000000.toInt()),
          0.5f,
        )
      )
      ToolboxWidgetKit.applyWidgetInnerCardBackground(
        views = views,
        fillViewId = R.id.widget_calendar_schedule_card_bg,
        borderViewId = R.id.widget_calendar_schedule_card_border,
        hexagonIconButtons = palette.hexagonIconButtons,
        fillArgb = palette.itemCardArgb,
        borderArgb = defaultBorderArgb,
      )
      views.setViewVisibility(R.id.widget_calendar_schedule_event_badge, View.GONE)
      views.setViewVisibility(R.id.widget_calendar_schedule_event_meta, View.GONE)
      views.setViewVisibility(R.id.widget_calendar_schedule_event_desc, View.GONE)
      views.setViewVisibility(R.id.widget_calendar_schedule_event_star, View.GONE)

      val emptyText = if (isToday) "No events scheduled for Today" else "No events scheduled"
      views.setTextViewText(R.id.widget_calendar_schedule_event_title, emptyText)
      views.setTextColor(R.id.widget_calendar_schedule_event_title, palette.onSurfaceVariantArgb)
      views.setInt(R.id.widget_calendar_schedule_event_title, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)

      views.setOnClickFillInIntent(R.id.widget_calendar_schedule_card_root, openDayFillIn)
      views.setOnClickFillInIntent(R.id.widget_calendar_schedule_card_content, openDayFillIn)
      views.setOnClickFillInIntent(R.id.widget_calendar_schedule_event_text_container, openDayFillIn)
      return views
    }

    val event = occurrence.event
    val eventAccentColor = if (event.isTodoTask) {
      Color(palette.primaryArgb)
    } else {
      event.color.accentColor
    }
    val cardBorderArgb = MusicPlayerWidgets.colorToArgb(
      lerp(
        Color(palette.itemCardArgb),
        eventAccentColor,
        0.45f,
      )
    )
    ToolboxWidgetKit.applyWidgetInnerCardBackground(
      views = views,
      fillViewId = R.id.widget_calendar_schedule_card_bg,
      borderViewId = R.id.widget_calendar_schedule_card_border,
      hexagonIconButtons = palette.hexagonIconButtons,
      fillArgb = palette.itemCardArgb,
      borderArgb = cardBorderArgb,
    )

    // Event Color & Source Badge (follows theme color for To Do tasks)
    val badgeBgArgb = if (event.isTodoTask) {
      if (event.isCompletedTask) {
        MusicPlayerWidgets.colorToArgb(
          lerp(
            Color(palette.itemCardArgb),
            Color(palette.primaryContainerArgb),
            0.65f,
          )
        )
      } else {
        palette.primaryContainerArgb
      }
    } else {
      event.color.containerColor(palette.isDarkTheme).toArgb()
    }
    val badgeBorderArgb = if (event.isTodoTask) {
      if (event.isCompletedTask) {
        MusicPlayerWidgets.colorToArgb(
          lerp(
            Color(palette.itemCardArgb),
            Color(palette.primaryArgb),
            0.65f,
          )
        )
      } else {
        palette.primaryArgb
      }
    } else {
      event.color.accentColor.toArgb()
    }
    val badgeIconTintArgb = if (event.isTodoTask) {
      palette.primaryArgb
    } else {
      event.color.contentColor(palette.isDarkTheme).toArgb()
    }

    views.setViewVisibility(R.id.widget_calendar_schedule_event_badge, View.VISIBLE)
    views.setImageViewResource(
      R.id.widget_calendar_schedule_event_badge_bg,
      palette.iconButtonBackgroundRes,
    )
    views.setInt(
      R.id.widget_calendar_schedule_event_badge_bg,
      "setColorFilter",
      badgeBgArgb,
    )
    views.setImageViewResource(
      R.id.widget_calendar_schedule_event_badge_border,
      palette.taskCheckUncheckedIconRes,
    )
    views.setInt(
      R.id.widget_calendar_schedule_event_badge_border,
      "setColorFilter",
      badgeBorderArgb,
    )
    val categoryIconRes = if (event.isTodoTask) {
      R.drawable.ic_todo_widget_checklist
    } else {
      R.drawable.ic_notification_calendar
    }
    views.setImageViewResource(R.id.widget_calendar_schedule_event_badge_icon, categoryIconRes)
    views.setInt(
      R.id.widget_calendar_schedule_event_badge_icon,
      "setColorFilter",
      badgeIconTintArgb,
    )

    // Event Title (with strikethrough for completed To Do tasks)
    views.setTextViewText(R.id.widget_calendar_schedule_event_title, event.title)
    views.setTextColor(R.id.widget_calendar_schedule_event_title, palette.onSurfaceArgb)
    val paintFlags = if (event.isCompletedTask) {
      Paint.ANTI_ALIAS_FLAG or Paint.STRIKE_THRU_TEXT_FLAG
    } else {
      Paint.ANTI_ALIAS_FLAG
    }
    views.setInt(R.id.widget_calendar_schedule_event_title, "setPaintFlags", paintFlags)

    // Metadata Row (Time • Category • Recurrence • Location)
    val metaText = buildScheduleItemMetadata(event, occurrence)
    views.setViewVisibility(R.id.widget_calendar_schedule_event_meta, View.VISIBLE)
    views.setTextViewText(R.id.widget_calendar_schedule_event_meta, metaText)
    views.setTextColor(R.id.widget_calendar_schedule_event_meta, palette.onSurfaceVariantArgb)

    // Optional Third Row (Subtasks for To Do tasks; Description for regular calendar events)
    val thirdLineText = if (event.isTodoTask) {
      event.todoSubtasksSummary
    } else {
      event.description.replace("\n", " ")
    }
    if (thirdLineText.isNotBlank()) {
      views.setViewVisibility(R.id.widget_calendar_schedule_event_desc, View.VISIBLE)
      views.setTextViewText(
        R.id.widget_calendar_schedule_event_desc,
        thirdLineText,
      )
      views.setTextColor(
        R.id.widget_calendar_schedule_event_desc,
        withAlpha(palette.onSurfaceVariantArgb, 0.8f),
      )
    } else {
      views.setViewVisibility(R.id.widget_calendar_schedule_event_desc, View.GONE)
    }

    // Star Favorite Toggle Button (for user-created events)
    if (!event.isReadOnlyBuiltIn) {
      views.setViewVisibility(R.id.widget_calendar_schedule_event_star, View.VISIBLE)
      views.setImageViewResource(
        R.id.widget_calendar_schedule_event_star,
        if (event.isFavorite) R.drawable.ic_media_favorite_on else R.drawable.ic_media_favorite_off,
      )
      views.setInt(
        R.id.widget_calendar_schedule_event_star,
        "setColorFilter",
        if (event.isFavorite) palette.primaryArgb else palette.onSurfaceVariantArgb,
      )
      val starFillIn = Intent().apply {
        putExtra(EXTRA_EVENT_ID, event.id)
        putExtra(EXTRA_DATE_KEY, day.dateKey)
        putExtra(EXTRA_ITEM_CLICK_ACTION, ITEM_CLICK_ACTION_TOGGLE_FAVORITE)
      }
      views.setOnClickFillInIntent(R.id.widget_calendar_schedule_event_star, starFillIn)
    } else {
      views.setViewVisibility(R.id.widget_calendar_schedule_event_star, View.GONE)
    }

    // Click Event Card -> Opens Calendar in Schedule view and inspects the event
    val openEventFillIn = Intent().apply {
      putExtra(EXTRA_EVENT_ID, event.id)
      putExtra(EXTRA_DATE_KEY, day.dateKey)
      putExtra(EXTRA_ITEM_CLICK_ACTION, ITEM_CLICK_ACTION_OPEN_EVENT)
    }
    views.setOnClickFillInIntent(R.id.widget_calendar_schedule_card_root, openEventFillIn)
    views.setOnClickFillInIntent(R.id.widget_calendar_schedule_card_content, openEventFillIn)
    views.setOnClickFillInIntent(R.id.widget_calendar_schedule_event_badge, openEventFillIn)
    views.setOnClickFillInIntent(R.id.widget_calendar_schedule_event_text_container, openEventFillIn)

    return views
  }

  fun buildWidgetRemoteViews(
    context: Context,
    appWidgetId: Int,
    state: CalendarWidgetState = resolveWidgetState(context),
    options: Bundle? = null,
  ): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_calendar)
    val palette = state.palette
    val density = try {
      context.resources.displayMetrics.density.coerceIn(1f, 4f)
    } catch (_: Throwable) {
      2f
    }

    val (widthDp, heightDp) = MusicPlayerWidgets.resolveWidgetSizeDp(
      context = context,
      options = options,
      defaultWidthDp = 280f,
      defaultHeightDp = 180f,
    )
    val rawWidthPx = (widthDp * density).coerceAtLeast(160f)
    val rawHeightPx = (heightDp * density).coerceAtLeast(110f)
    val maxDimPx = 1000f
    val maxRaw = max(rawWidthPx, rawHeightPx)
    val scaleFactor = if (maxRaw > maxDimPx) maxDimPx / maxRaw else 1f
    val bgWidthPx = (rawWidthPx * scaleFactor).roundToInt().coerceAtLeast(160)
    val bgHeightPx = (rawHeightPx * scaleFactor).roundToInt().coerceAtLeast(110)

    renderWidgetBackgroundBitmap(
      palette = palette,
      widthPx = bgWidthPx,
      heightPx = bgHeightPx,
      cornerRadiusPx = WIDGET_CORNER_RADIUS_DP * density * scaleFactor,
      borderWidthPx = max(1f, 1f * density * scaleFactor),
    )?.let { bgBmp ->
      views.setImageViewBitmap(R.id.widget_calendar_background, bgBmp)
    }
    ToolboxWidgetKit.applyWidgetRootBackground(views, palette.hexagonIconButtons)

    // Header date badge (circle or vertical-sided hexagon when Hexagonify is enabled)
    views.setImageViewResource(R.id.widget_calendar_date_badge_bg, state.iconButtonBackgroundRes)
    views.setInt(
      R.id.widget_calendar_date_badge_bg,
      "setColorFilter",
      if (state.isToday) palette.primaryArgb else palette.primaryContainerArgb,
    )
    views.setTextViewText(R.id.widget_calendar_date_badge_number, state.dayNumberText)
    views.setTextColor(
      R.id.widget_calendar_date_badge_number,
      if (state.isToday) palette.onPrimaryArgb else palette.onPrimaryContainerArgb,
    )

    // Header title & subtitle
    views.setTextViewText(R.id.widget_calendar_title, state.headerTitle)
    views.setTextColor(R.id.widget_calendar_title, palette.onSurfaceArgb)
    views.setTextViewText(R.id.widget_calendar_subtitle, state.headerSubtitle)
    views.setTextColor(R.id.widget_calendar_subtitle, palette.onSurfaceVariantArgb)

    // Add event button
    views.setImageViewResource(R.id.widget_calendar_add_button_bg, state.iconButtonBackgroundRes)
    views.setInt(R.id.widget_calendar_add_button_bg, "setColorFilter", palette.primaryContainerArgb)
    views.setInt(R.id.widget_calendar_add_button_icon, "setColorFilter", palette.onPrimaryContainerArgb)

    // Empty state view styling
    views.setImageViewResource(R.id.widget_calendar_empty_badge_bg, state.iconButtonBackgroundRes)
    views.setInt(R.id.widget_calendar_empty_badge_bg, "setColorFilter", palette.primaryContainerArgb)
    views.setInt(R.id.widget_calendar_empty_badge_icon, "setColorFilter", palette.primaryArgb)
    views.setTextColor(R.id.widget_calendar_empty_title, palette.onSurfaceArgb)
    views.setTextViewText(R.id.widget_calendar_agenda_list, state.agendaSummaryText)
    views.setTextColor(R.id.widget_calendar_agenda_list, palette.onSurfaceVariantArgb)

    // Scrollable Schedule ListView adapter & empty view
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      Api31CalendarScheduleCollectionAdapter.setRemoteCollectionAdapter(
        context = context,
        views = views,
        listViewId = R.id.widget_calendar_schedule_list_view,
        items = state.scheduleItems,
        palette = palette,
      )
    } else {
      val serviceIntent = Intent(context, CalendarScheduleWidgetRemoteViewsService::class.java).apply {
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
      }
      @Suppress("DEPRECATION")
      views.setRemoteAdapter(R.id.widget_calendar_schedule_list_view, serviceIntent)
    }
    views.setEmptyView(R.id.widget_calendar_schedule_list_view, R.id.widget_calendar_empty_view)

    val itemTemplatePendingIntent = buildDayActionBroadcastPendingIntent(
      context = context,
      appWidgetId = appWidgetId,
      action = ACTION_WIDGET_ITEM_CLICK,
      requestCodeBase = REQUEST_CODE_ITEM_TEMPLATE_BASE,
      providerClass = CalendarWidgetProvider::class.java,
      mutable = true,
    )
    views.setPendingIntentTemplate(R.id.widget_calendar_schedule_list_view, itemTemplatePendingIntent)

    // Click PendingIntents (opens Calendar in SCHEDULE view)
    val openDayIntent = buildOpenCalendarPendingIntent(
      context = context,
      appWidgetId = appWidgetId,
      day = state.focusedDay,
      openAddEvent = false,
      viewMode = CalendarViewMode.SCHEDULE,
      requestCodeBase = REQUEST_CODE_OPEN_CALENDAR_BASE,
    )
    val addEventIntent = buildOpenCalendarPendingIntent(
      context = context,
      appWidgetId = appWidgetId,
      day = state.focusedDay,
      openAddEvent = true,
      viewMode = CalendarViewMode.SCHEDULE,
      requestCodeBase = REQUEST_CODE_ADD_EVENT_BASE,
    )
    val todayIntent = buildDayActionBroadcastPendingIntent(
      context = context,
      appWidgetId = appWidgetId,
      action = ACTION_WIDGET_TODAY,
      requestCodeBase = REQUEST_CODE_TODAY_BASE,
      providerClass = CalendarWidgetProvider::class.java,
    )

    views.setOnClickPendingIntent(R.id.widget_calendar_date_badge, todayIntent)
    views.setOnClickPendingIntent(R.id.widget_calendar_header_text_container, openDayIntent)
    views.setOnClickPendingIntent(R.id.widget_calendar_empty_view, openDayIntent)
    views.setOnClickPendingIntent(R.id.widget_calendar_add_button, addEventIntent)
    views.setOnClickPendingIntent(R.id.widget_calendar_add_button_icon, addEventIntent)

    return views
  }

  fun buildMonthWidgetRemoteViews(
    context: Context,
    appWidgetId: Int,
    state: CalendarMonthWidgetState = resolveMonthWidgetState(context),
    options: Bundle? = null,
  ): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_calendar_month)
    val palette = state.palette
    val density = try {
      context.resources.displayMetrics.density.coerceIn(1f, 4f)
    } catch (_: Throwable) {
      2f
    }

    val (widthDp, heightDp) = MusicPlayerWidgets.resolveWidgetSizeDp(
      context = context,
      options = options,
      defaultWidthDp = 280f,
      defaultHeightDp = 230f,
    )
    val rawWidthPx = (widthDp * density).coerceAtLeast(200f)
    val rawHeightPx = (heightDp * density).coerceAtLeast(160f)
    val maxDimPx = 1000f
    val maxRaw = max(rawWidthPx, rawHeightPx)
    val scaleFactor = if (maxRaw > maxDimPx) maxDimPx / maxRaw else 1f
    val bgWidthPx = (rawWidthPx * scaleFactor).roundToInt().coerceAtLeast(200)
    val bgHeightPx = (rawHeightPx * scaleFactor).roundToInt().coerceAtLeast(160)

    renderWidgetBackgroundBitmap(
      palette = palette,
      widthPx = bgWidthPx,
      heightPx = bgHeightPx,
      cornerRadiusPx = WIDGET_CORNER_RADIUS_DP * density * scaleFactor,
      borderWidthPx = max(1f, 1f * density * scaleFactor),
    )?.let { bgBmp ->
      views.setImageViewBitmap(R.id.widget_calendar_month_background, bgBmp)
    }
    ToolboxWidgetKit.applyWidgetRootBackground(views, palette.hexagonIconButtons)

    // Header date badge (shows Today's date number; primary when viewing current month)
    views.setImageViewResource(R.id.widget_calendar_month_date_badge_bg, state.iconButtonBackgroundRes)
    views.setInt(
      R.id.widget_calendar_month_date_badge_bg,
      "setColorFilter",
      if (state.isCurrentMonth) palette.primaryArgb else palette.primaryContainerArgb,
    )
    views.setTextViewText(R.id.widget_calendar_month_date_badge_number, state.badgeDayNumberText)
    views.setTextColor(
      R.id.widget_calendar_month_date_badge_number,
      if (state.isCurrentMonth) palette.onPrimaryArgb else palette.onPrimaryContainerArgb,
    )

    // Header title & subtitle
    views.setTextViewText(R.id.widget_calendar_month_title, state.headerTitle)
    views.setTextColor(R.id.widget_calendar_month_title, palette.onSurfaceArgb)
    views.setTextViewText(R.id.widget_calendar_month_subtitle, state.headerSubtitle)
    views.setTextColor(R.id.widget_calendar_month_subtitle, palette.onSurfaceVariantArgb)

    // Navigation & Add event buttons
    views.setInt(R.id.widget_calendar_month_prev_month, "setColorFilter", palette.onSurfaceVariantArgb)
    views.setInt(R.id.widget_calendar_month_next_month, "setColorFilter", palette.onSurfaceVariantArgb)
    views.setImageViewResource(R.id.widget_calendar_month_add_button_bg, state.iconButtonBackgroundRes)
    views.setInt(R.id.widget_calendar_month_add_button_bg, "setColorFilter", palette.primaryContainerArgb)
    views.setInt(R.id.widget_calendar_month_add_button_icon, "setColorFilter", palette.onPrimaryContainerArgb)

    // Render 6x7 Month Grid Card Bitmap
    val gridWidthPx = (bgWidthPx - (20f * density * scaleFactor)).roundToInt().coerceAtLeast(160)
    val gridHeightPx = (bgHeightPx - (64f * density * scaleFactor)).roundToInt().coerceAtLeast(110)
    renderMonthGridBitmap(
      state = state,
      widthPx = gridWidthPx,
      heightPx = gridHeightPx,
      cornerRadiusPx = 14f * density * scaleFactor,
      borderWidthPx = max(1f, 1f * density * scaleFactor),
    )?.let { gridBmp ->
      views.setImageViewBitmap(R.id.widget_calendar_month_grid_image, gridBmp)
    }

    // Click PendingIntents (opens Calendar in MONTH view)
    val openMonthIntent = buildOpenCalendarPendingIntent(
      context = context,
      appWidgetId = appWidgetId,
      day = state.focusedMonthDay,
      openAddEvent = false,
      viewMode = CalendarViewMode.MONTH,
      requestCodeBase = REQUEST_CODE_OPEN_MONTH_CALENDAR_BASE,
    )
    val addEventIntent = buildOpenCalendarPendingIntent(
      context = context,
      appWidgetId = appWidgetId,
      day = state.focusedMonthDay,
      openAddEvent = true,
      viewMode = CalendarViewMode.MONTH,
      requestCodeBase = REQUEST_CODE_MONTH_ADD_EVENT_BASE,
    )
    val prevMonthIntent = buildDayActionBroadcastPendingIntent(
      context = context,
      appWidgetId = appWidgetId,
      action = ACTION_MONTH_WIDGET_PREV_MONTH,
      requestCodeBase = REQUEST_CODE_PREV_MONTH_BASE,
      providerClass = CalendarMonthWidgetProvider::class.java,
    )
    val nextMonthIntent = buildDayActionBroadcastPendingIntent(
      context = context,
      appWidgetId = appWidgetId,
      action = ACTION_MONTH_WIDGET_NEXT_MONTH,
      requestCodeBase = REQUEST_CODE_NEXT_MONTH_BASE,
      providerClass = CalendarMonthWidgetProvider::class.java,
    )
    val todayMonthIntent = buildDayActionBroadcastPendingIntent(
      context = context,
      appWidgetId = appWidgetId,
      action = ACTION_MONTH_WIDGET_TODAY,
      requestCodeBase = REQUEST_CODE_MONTH_TODAY_BASE,
      providerClass = CalendarMonthWidgetProvider::class.java,
    )

    views.setOnClickPendingIntent(R.id.widget_calendar_month_date_badge, todayMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_calendar_month_header_text_container, openMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_calendar_month_grid_card, openMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_calendar_month_grid_image, openMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_calendar_month_prev_month, prevMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_calendar_month_next_month, nextMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_calendar_month_add_button, addEventIntent)
    views.setOnClickPendingIntent(R.id.widget_calendar_month_add_button_icon, addEventIntent)

    return views
  }

  // ---------------------------------------------------------------------------
  // 6. Action Dispatch & Widget Updates
  // ---------------------------------------------------------------------------

  fun toggleEventFavoriteFromWidget(
    context: Context?,
    eventId: String?,
    calendarRepository: CalendarRepository? = context?.let { SharedPreferencesCalendarRepository(it) },
  ): Boolean {
    if (eventId.isNullOrBlank()) return false
    val repo = calendarRepository ?: return false
    // Handle device calendar instance IDs ("device_cal_<calId>_ev_<evId>_<startMillis>")
    if (eventId.startsWith("device_cal_")) {
      val match = Regex("^device_cal_(\\d+)_ev_(\\d+)_").find(eventId)
      if (match != null) {
        val calId = match.groupValues[1]
        val devEvId = match.groupValues[2]
        val favKey = "device_ev_${calId}_$devEvId"
        val existingKeys = repo.getFavoriteEventKeys()
        val updatedKeys = if (favKey in existingKeys) existingKeys - favKey else existingKeys + favKey
        repo.setFavoriteEventKeys(updatedKeys)
        if (context != null) {
          updateAllWidgets(context)
        }
        return true
      }
    }
    val currentEvents = repo.loadEvents()
    val target = currentEvents.firstOrNull { it.id == eventId } ?: return false
    if (target.isReadOnlyBuiltIn) return false
    val updated = currentEvents.map { ev ->
      if (ev.id == eventId) ev.copy(isFavorite = !ev.isFavorite) else ev
    }
    repo.saveEvents(updated)
    if (context != null) {
      updateAllWidgets(context)
    }
    return true
  }

  fun handleWidgetAction(
    context: Context?,
    intent: Intent?,
    calendarRepository: CalendarRepository? = context?.let { SharedPreferencesCalendarRepository(it) },
  ): Boolean {
    val action = intent?.action
    if (action == ACTION_WIDGET_ITEM_CLICK) {
      val clickAction = intent.getStringExtra(EXTRA_ITEM_CLICK_ACTION) ?: ITEM_CLICK_ACTION_OPEN_DAY
      val eventId = intent.getStringExtra(EXTRA_EVENT_ID)?.takeIf { it.isNotBlank() }
      val dateKey = intent.getStringExtra(EXTRA_DATE_KEY)?.takeIf { it.isNotBlank() }
      val targetDay = CalendarDay.fromDateKeyOrNull(dateKey)
      return when (clickAction) {
        ITEM_CLICK_ACTION_TOGGLE_FAVORITE -> {
          toggleEventFavoriteFromWidget(
            context = context,
            eventId = eventId,
            calendarRepository = calendarRepository,
          )
        }
        ITEM_CLICK_ACTION_OPEN_EVENT -> {
          CalendarEngine.requestNavigation(
            targetDay = targetDay,
            openAddEvent = false,
            openEventId = eventId,
            viewMode = CalendarViewMode.SCHEDULE,
          )
          if (context != null) {
            try {
              context.startActivity(
                createCalendarWidgetIntent(
                  context = context,
                  dateKey = dateKey,
                  openAddEvent = false,
                  viewModeName = CalendarViewMode.SCHEDULE.name,
                  openEventId = eventId,
                )
              )
            } catch (_: Throwable) {}
          }
          true
        }
        else -> {
          CalendarEngine.requestNavigation(
            targetDay = targetDay,
            openAddEvent = false,
            viewMode = CalendarViewMode.SCHEDULE,
          )
          if (context != null) {
            try {
              context.startActivity(
                createCalendarWidgetIntent(
                  context = context,
                  dateKey = dateKey,
                  openAddEvent = false,
                  viewModeName = CalendarViewMode.SCHEDULE.name,
                )
              )
            } catch (_: Throwable) {}
          }
          true
        }
      }
    }
    return handleWidgetAction(
      context = context,
      action = action,
      appWidgetId = intent?.getIntExtra(
        AppWidgetManager.EXTRA_APPWIDGET_ID,
        AppWidgetManager.INVALID_APPWIDGET_ID,
      ) ?: AppWidgetManager.INVALID_APPWIDGET_ID,
    )
  }

  fun handleWidgetAction(
    context: Context?,
    action: String?,
    appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
  ): Boolean {
    if (action.isNullOrBlank()) return false
    return when (action) {
      ACTION_WIDGET_REFRESH, ACTION_MONTH_WIDGET_REFRESH -> {
        if (context != null) updateAllWidgets(context)
        true
      }
      ACTION_WIDGET_PREV_DAY -> {
        stepFocusedDay(context, deltaDays = -1)
        if (context != null) updateAllWidgets(context)
        true
      }
      ACTION_WIDGET_NEXT_DAY -> {
        stepFocusedDay(context, deltaDays = 1)
        if (context != null) updateAllWidgets(context)
        true
      }
      ACTION_WIDGET_TODAY -> {
        resetFocusedDayToToday(context)
        if (context != null) updateAllWidgets(context)
        true
      }
      ACTION_MONTH_WIDGET_PREV_MONTH -> {
        stepFocusedMonth(context, deltaMonths = -1, appWidgetId = appWidgetId)
        if (context != null) updateAllWidgets(context)
        true
      }
      ACTION_MONTH_WIDGET_NEXT_MONTH -> {
        stepFocusedMonth(context, deltaMonths = 1, appWidgetId = appWidgetId)
        if (context != null) updateAllWidgets(context)
        true
      }
      ACTION_MONTH_WIDGET_TODAY -> {
        resetFocusedMonthToToday(context, appWidgetId = appWidgetId)
        if (context != null) updateAllWidgets(context)
        true
      }
      else -> false
    }
  }

  fun updateAllWidgets(context: Context?) {
    val appCtx = context?.applicationContext ?: context ?: return
    try {
      val manager = AppWidgetManager.getInstance(appCtx) ?: return
      val scheduleComponent = ComponentName(appCtx, CalendarWidgetProvider::class.java)
      val scheduleIds = try {
        manager.getAppWidgetIds(scheduleComponent) ?: IntArray(0)
      } catch (_: Throwable) {
        IntArray(0)
      }
      if (scheduleIds.isNotEmpty()) {
        updateCalendarWidgets(appCtx, manager, scheduleIds)
      }

      val monthComponent = ComponentName(appCtx, CalendarMonthWidgetProvider::class.java)
      val monthIds = try {
        manager.getAppWidgetIds(monthComponent) ?: IntArray(0)
      } catch (_: Throwable) {
        IntArray(0)
      }
      if (monthIds.isNotEmpty()) {
        updateCalendarMonthWidgets(appCtx, manager, monthIds)
      }
    } catch (_: Throwable) {}
  }

  fun updateCalendarWidgets(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    state: CalendarWidgetState = resolveWidgetState(context, nowMillis = System.currentTimeMillis()),
  ) {
    for (appWidgetId in appWidgetIds) {
      try {
        val options = try {
          appWidgetManager.getAppWidgetOptions(appWidgetId)
        } catch (_: Throwable) {
          null
        }
        val views = buildWidgetRemoteViews(
          context = context,
          appWidgetId = appWidgetId,
          state = state,
          options = options,
        )
        appWidgetManager.updateAppWidget(appWidgetId, views)
      } catch (_: Throwable) {}
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      try {
        @Suppress("DEPRECATION")
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_calendar_schedule_list_view)
      } catch (_: Throwable) {}
    }
  }

  internal fun computeScheduleItemId(
    item: CalendarWidgetScheduleItem?,
    position: Int,
    palette: ToolboxWidgetPalette,
  ): Long {
    val itemHash = item?.itemId?.hashCode()?.toLong() ?: position.toLong()
    return (itemHash shl 32) xor (palette.hashCode().toLong() and 0xFFFFFFFFL)
  }

  fun updateCalendarMonthWidgets(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    state: CalendarMonthWidgetState? = null,
  ) {
    for (appWidgetId in appWidgetIds) {
      try {
        // Each Month widget instance keeps its own focused month unless a shared state is forced.
        val widgetState = state ?: resolveMonthWidgetState(context, appWidgetId = appWidgetId)
        val options = try {
          appWidgetManager.getAppWidgetOptions(appWidgetId)
        } catch (_: Throwable) {
          null
        }
        val views = buildMonthWidgetRemoteViews(
          context = context,
          appWidgetId = appWidgetId,
          state = widgetState,
          options = options,
        )
        appWidgetManager.updateAppWidget(appWidgetId, views)
      } catch (_: Throwable) {}
    }
  }
}

/**
 * Calendar Schedule Home Screen AppWidget displaying the scrollable Google Calendar Schedule view
 * (left weekday + date badge column and right color-coded 14.dp event cards, excluding past events),
 * Today badge reset, and `+` quick add event trigger.
 */
class CalendarWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    CalendarWidgets.updateCalendarWidgets(
      context = context,
      appWidgetManager = appWidgetManager,
      appWidgetIds = appWidgetIds,
    )
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    val state = CalendarWidgets.resolveWidgetState(context, nowMillis = System.currentTimeMillis())
    val views = CalendarWidgets.buildWidgetRemoteViews(
      context = context,
      appWidgetId = appWidgetId,
      state = state,
      options = newOptions,
    )
    appWidgetManager.updateAppWidget(appWidgetId, views)
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    CalendarWidgets.handleWidgetAction(context, intent)
  }
}

/**
 * [RemoteViewsService] that powers the scrollable Google Calendar Schedule [ListView] inside
 * [CalendarWidgetProvider].
 */
class CalendarScheduleWidgetRemoteViewsService : RemoteViewsService() {
  override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
    return CalendarScheduleWidgetRemoteViewsFactory(applicationContext)
  }
}

internal class CalendarScheduleWidgetRemoteViewsFactory(
  private val context: Context,
) : RemoteViewsService.RemoteViewsFactory {

  private var scheduleItems: List<CalendarWidgetScheduleItem> = emptyList()
  private var palette: ToolboxWidgetPalette = TodoListWidgets.resolveWidgetPalette(context)

  override fun onCreate() {
    reloadSchedule()
  }

  override fun onDataSetChanged() {
    reloadSchedule()
  }

  private fun reloadSchedule() {
    try {
      val state = CalendarWidgets.resolveWidgetState(
        context = context,
        nowMillis = System.currentTimeMillis(),
      )
      scheduleItems = state.scheduleItems
      palette = state.palette
    } catch (_: Throwable) {
      scheduleItems = emptyList()
    }
  }

  override fun onDestroy() {
    scheduleItems = emptyList()
  }

  override fun getCount(): Int = scheduleItems.size

  override fun getViewAt(position: Int): RemoteViews? {
    val item = scheduleItems.getOrNull(position) ?: return null
    return CalendarWidgets.buildScheduleItemRemoteViews(
      context = context,
      item = item,
      palette = palette,
    )
  }

  override fun getLoadingView(): RemoteViews? = null

  override fun getViewTypeCount(): Int = 1

  override fun getItemId(position: Int): Long {
    return CalendarWidgets.computeScheduleItemId(
      item = scheduleItems.getOrNull(position),
      position = position,
      palette = palette,
    )
  }

  override fun hasStableIds(): Boolean = true
}

@RequiresApi(Build.VERSION_CODES.S)
private object Api31CalendarScheduleCollectionAdapter {
  fun setRemoteCollectionAdapter(
    context: Context,
    views: RemoteViews,
    listViewId: Int,
    items: List<CalendarWidgetScheduleItem>,
    palette: ToolboxWidgetPalette,
  ) {
    val builder = RemoteViews.RemoteCollectionItems.Builder()
      .setHasStableIds(true)
      .setViewTypeCount(1)
    items.forEachIndexed { index, item ->
      val itemViews = CalendarWidgets.buildScheduleItemRemoteViews(
        context = context,
        item = item,
        palette = palette,
      )
      val itemId = CalendarWidgets.computeScheduleItemId(
        item = item,
        position = index,
        palette = palette,
      )
      builder.addItem(itemId, itemViews)
    }
    views.setRemoteAdapter(listViewId, builder.build())
  }
}

/**
 * Calendar Month Home Screen AppWidget displaying the 6×7 Sunday-aligned monthly grid with weekday
 * headers, Today badge highlight, colored event indicator dots, `<` / `>` month stepper, Today reset,
 * and `+` quick add event trigger.
 */
class CalendarMonthWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    CalendarWidgets.updateCalendarMonthWidgets(
      context = context,
      appWidgetManager = appWidgetManager,
      appWidgetIds = appWidgetIds,
    )
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    val state = CalendarWidgets.resolveMonthWidgetState(context, appWidgetId = appWidgetId)
    val views = CalendarWidgets.buildMonthWidgetRemoteViews(
      context = context,
      appWidgetId = appWidgetId,
      state = state,
      options = newOptions,
    )
    appWidgetManager.updateAppWidget(appWidgetId, views)
  }

  override fun onDeleted(context: Context, appWidgetIds: IntArray) {
    super.onDeleted(context, appWidgetIds)
    CalendarWidgets.clearMonthWidgetState(context, appWidgetIds)
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    CalendarWidgets.handleWidgetAction(context, intent)
  }
}
