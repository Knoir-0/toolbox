package dev.knoir.toolbox.ui.tools

import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.ToolboxDataRepositories
import dev.knoir.toolbox.ui.main.exportDataToJson
import dev.knoir.toolbox.ui.main.importDataFromJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CalendarEngineTest {

  @Test
  fun daysInMonth_andIsLeapYear_computesCorrectDayCounts() {
    assertTrue(CalendarEngine.isLeapYear(2024))
    assertFalse(CalendarEngine.isLeapYear(2025))
    assertFalse(CalendarEngine.isLeapYear(1900))
    assertTrue(CalendarEngine.isLeapYear(2000))

    assertEquals(29, CalendarEngine.daysInMonth(2024, 2))
    assertEquals(28, CalendarEngine.daysInMonth(2026, 2))
    assertEquals(30, CalendarEngine.daysInMonth(2026, 11))
    assertEquals(31, CalendarEngine.daysInMonth(2026, 12))
  }

  @Test
  fun buildMonthGridDays_returns42SundayAlignedCells() {
    // November 2026 starts on Sunday (Nov 1, 2026)
    val gridNov2026 = CalendarEngine.buildMonthGridDays(2026, 11)
    assertEquals(42, gridNov2026.size)
    assertEquals(CalendarDay(2026, 11, 1), gridNov2026.first())
    assertEquals(Calendar.SUNDAY, gridNov2026.first().dayOfWeek)
    assertEquals(Calendar.SATURDAY, gridNov2026.last().dayOfWeek)

    // December 2026 starts on Tuesday (Dec 1, 2026) -> grid starts on Sunday Nov 29, 2026
    val gridDec2026 = CalendarEngine.buildMonthGridDays(2026, 12)
    assertEquals(42, gridDec2026.size)
    assertEquals(CalendarDay(2026, 11, 29), gridDec2026.first())
    assertEquals(Calendar.SUNDAY, gridDec2026.first().dayOfWeek)
  }

  @Test
  fun calendarViewMode_orderedAsScheduleMonthWeekDay_andDefaultsToSchedule() {
    assertEquals(
      listOf(
        CalendarViewMode.SCHEDULE,
        CalendarViewMode.MONTH,
        CalendarViewMode.WEEK,
        CalendarViewMode.DAY,
      ),
      CalendarViewMode.entries,
    )
    assertEquals(CalendarViewMode.SCHEDULE, CalendarViewMode.fromNameOrDefault(null))
    assertEquals(CalendarViewMode.SCHEDULE, CalendarViewMode.fromNameOrDefault(""))
    assertEquals(CalendarViewMode.SCHEDULE, CalendarViewMode.fromNameOrDefault("THREE_DAY"))
    assertEquals(CalendarViewMode.MONTH, CalendarViewMode.fromNameOrDefault("month"))
    assertEquals(CalendarViewMode.WEEK, CalendarViewMode.fromNameOrDefault("WEEK"))
    assertEquals(CalendarViewMode.DAY, CalendarViewMode.fromNameOrDefault("Day"))
    assertEquals(CalendarViewMode.SCHEDULE, InMemoryCalendarRepository().getViewMode())
  }

  @Test
  fun buildWeekDays_andConsecutiveDays_returnsExpectedRanges() {
    val mondayNov23 = CalendarDay(2026, 11, 23)
    val week = CalendarEngine.buildWeekDays(mondayNov23)
    assertEquals(7, week.size)
    assertEquals(CalendarDay(2026, 11, 22), week.first()) // Sunday
    assertEquals(CalendarDay(2026, 11, 28), week.last()) // Saturday

    val threeDays = CalendarEngine.buildConsecutiveDays(mondayNov23, 3)
    assertEquals(
      listOf(
        CalendarDay(2026, 11, 23),
        CalendarDay(2026, 11, 24),
        CalendarDay(2026, 11, 25),
      ),
      threeDays,
    )
  }

  @Test
  fun recurrenceExpansion_dailyWeeklyWeekdaysMonthlyYearly() {
    val startDay = CalendarDay(2026, 11, 23) // Monday
    val baseEvent = CalendarEvent(
      id = "rec_test",
      title = "Standup",
      startMillis = startDay.withTime(9, 30),
      endMillis = startDay.withTime(10, 0),
    )

    // 1. NONE -> only occurs on startDay
    assertNotNull(CalendarEngine.occurrenceForDay(baseEvent, startDay))
    assertNull(CalendarEngine.occurrenceForDay(baseEvent, startDay.plusDays(1)))

    // 2. DAILY -> occurs every day on or after startDay, never before
    val dailyEvent = baseEvent.copy(recurrence = CalendarRecurrence.DAILY)
    assertNull(CalendarEngine.occurrenceForDay(dailyEvent, startDay.plusDays(-1)))
    assertNotNull(CalendarEngine.occurrenceForDay(dailyEvent, startDay.plusDays(1)))
    assertNotNull(CalendarEngine.occurrenceForDay(dailyEvent, startDay.plusDays(40)))

    // 3. WEEKLY -> occurs every +7 days
    val weeklyEvent = baseEvent.copy(recurrence = CalendarRecurrence.WEEKLY)
    assertNull(CalendarEngine.occurrenceForDay(weeklyEvent, startDay.plusDays(3)))
    assertNotNull(CalendarEngine.occurrenceForDay(weeklyEvent, startDay.plusDays(7)))
    assertNotNull(CalendarEngine.occurrenceForDay(weeklyEvent, startDay.plusDays(14)))

    // 4. WEEKDAYS -> Mon..Fri only
    val weekdaysEvent = baseEvent.copy(recurrence = CalendarRecurrence.WEEKDAYS)
    assertNotNull(CalendarEngine.occurrenceForDay(weekdaysEvent, CalendarDay(2026, 11, 24))) // Tue
    assertNull(CalendarEngine.occurrenceForDay(weekdaysEvent, CalendarDay(2026, 11, 28))) // Sat
    assertNull(CalendarEngine.occurrenceForDay(weekdaysEvent, CalendarDay(2026, 11, 29))) // Sun
    assertNotNull(CalendarEngine.occurrenceForDay(weekdaysEvent, CalendarDay(2026, 11, 30))) // Mon

    // 5. MONTHLY -> same dayOfMonth in future months
    val monthlyEvent = baseEvent.copy(recurrence = CalendarRecurrence.MONTHLY)
    assertNotNull(CalendarEngine.occurrenceForDay(monthlyEvent, CalendarDay(2026, 12, 23)))
    assertNotNull(CalendarEngine.occurrenceForDay(monthlyEvent, CalendarDay(2027, 1, 23)))
    assertNull(CalendarEngine.occurrenceForDay(monthlyEvent, CalendarDay(2026, 12, 24)))

    // 6. YEARLY -> same month and dayOfMonth in future years
    val yearlyEvent = baseEvent.copy(recurrence = CalendarRecurrence.YEARLY)
    assertNotNull(CalendarEngine.occurrenceForDay(yearlyEvent, CalendarDay(2027, 11, 23)))
    assertNull(CalendarEngine.occurrenceForDay(yearlyEvent, CalendarDay(2027, 10, 23)))
  }

  @Test
  fun deviceCalendarAccessGate_blocksWidgetsAndSearchUntilGranted() {
    val day = CalendarDay(2026, 11, 23)
    val event = CalendarEvent(
      id = "locked_ev_1",
      title = "Confidential Sync",
      startMillis = day.withTime(11, 0),
      endMillis = day.withTime(12, 0),
      deviceCalendarId = 10L,
      deviceEventId = 100L,
      deviceCalendarName = "Work",
      isPreExpandedInstance = true,
    )
    val task = TodoItem(
      id = "locked_todo_1",
      title = "Pay invoice",
      scheduledAtMillis = day.withTime(13, 0),
    )
    val lockedRepo = InMemoryCalendarRepository(
      initialEvents = listOf(event),
      initialDeviceCalendarAccessGranted = false,
    )
    val todoRepo = InMemoryTodoListRepository(initialTasks = listOf(task))

    // 1. Before user grants access, Calendar widgets and Universal Search expose 0 calendar events
    val lockedScheduleState = CalendarWidgets.resolveWidgetState(
      context = null,
      calendarRepository = lockedRepo,
      todoRepository = todoRepo,
      focusedDayOverride = day,
      todayOverride = day,
    )
    assertTrue(lockedScheduleState.occurrences.isEmpty())

    val lockedMonthState = CalendarWidgets.resolveMonthWidgetState(
      context = null,
      calendarRepository = lockedRepo,
      todoRepository = todoRepo,
      focusedMonthDayOverride = day,
      todayOverride = day,
    )
    assertEquals(0, lockedMonthState.totalMonthOccurrences)

    val lockedSearchResults = SearchEngine.search(
      query = "Confidential Sync",
      dataSources = SearchDataSources(
        calendarRepository = lockedRepo,
        deviceCalendarEvents = listOf(event),
      ),
    )
    assertTrue(lockedSearchResults.none { it.resultType == SearchResultType.CALENDAR_EVENT })

    // 2. Once the user grants access, events and To Do tasks become visible
    lockedRepo.setDeviceCalendarAccessGranted(true)
    val unlockedScheduleState = CalendarWidgets.resolveWidgetState(
      context = null,
      calendarRepository = lockedRepo,
      todoRepository = todoRepo,
      focusedDayOverride = day,
      todayOverride = day,
    )
    assertEquals(2, unlockedScheduleState.occurrences.size)

    val unlockedSearchResults = SearchEngine.search(
      query = "Confidential Sync",
      dataSources = SearchDataSources(
        calendarRepository = lockedRepo,
        deviceCalendarEvents = listOf(event),
      ),
    )
    assertTrue(unlockedSearchResults.any { it.resultType == SearchResultType.CALENDAR_EVENT })
  }

  @Test
  fun projectTodoTasksToCalendarEvents_mapsScheduledTasksAndFollowsThemeColor() {
    val day = CalendarDay(2026, 11, 23)
    val activeTask = TodoItem(
      id = "task_123",
      title = "Submit Q4 tax estimate",
      notes = "Include form 1040-ES",
      subtasks = listOf(
        TodoSubTask(id = "sub_1", title = "Gather 1099s", isCompleted = true),
        TodoSubTask(id = "sub_2", title = "Pay online", isCompleted = false),
      ),
      scheduledAtMillis = day.withTime(14, 0),
      recurrenceRule = TodoRecurrenceRule.WEEKLY,
    )
    val simpleTaskNoSubtasks = TodoItem(
      id = "task_simple",
      title = "Water plants",
      scheduledAtMillis = day.withTime(9, 0),
    )
    val rangedTask = TodoItem(
      id = "task_ranged",
      title = "Deep work block",
      scheduledAtMillis = day.withTime(10, 0),
      scheduledEndMillis = day.withTime(11, 30),
    )
    val completedTask = TodoItem(
      id = "task_456",
      title = "Review receipts",
      notes = "Done",
      scheduledAtMillis = day.withTime(16, 0),
    )
    // Theme primary set to a warm Tomato-red (#D50000) -> both active & completed To Do tasks follow theme color
    val tomatoThemeArgb = 0xFFD50000.toInt()
    val projected = CalendarEngine.projectTodoTasksToCalendarEvents(
      tasks = listOf(activeTask, simpleTaskNoSubtasks, rangedTask),
      completedTasks = listOf(completedTask),
      themeColorArgb = tomatoThemeArgb,
    )
    assertEquals(4, projected.size)

    val activeEvent = projected[0]
    assertEquals("Submit Q4 tax estimate", activeEvent.title)
    assertTrue(activeEvent.isTodoTask)
    assertEquals("To Do Tasks", activeEvent.calendarSourceLabel)
    assertEquals("", activeEvent.location)
    assertEquals(activeEvent.startMillis, activeEvent.endMillis)
    assertEquals("2:00 PM • To Do Tasks • Weekly", CalendarWidgets.buildScheduleItemMetadata(activeEvent))
    assertEquals("✓ Gather 1099s • ○ Pay online", activeEvent.todoSubtasksSummary)
    assertEquals(CalendarEventColor.TOMATO, activeEvent.color)
    assertEquals(CalendarRecurrence.WEEKLY, activeEvent.recurrence)
    assertEquals("task_123", activeEvent.linkedTodoTaskId)

    val simpleEvent = projected[1]
    assertEquals("", simpleEvent.location)
    assertEquals("", simpleEvent.description)
    assertEquals("", simpleEvent.todoSubtasksSummary)
    val simpleOcc = CalendarEngine.occurrenceForDay(simpleEvent, day)
    assertNotNull(simpleOcc)
    assertEquals("9:00 AM • To Do Tasks", CalendarWidgets.buildScheduleItemMetadata(simpleEvent, simpleOcc))
    // Uncompleted To Do task scheduled earlier today stays visible in Schedule view
    assertFalse(simpleOcc!!.isPast(today = day, nowMillis = day.withTime(12, 0)))

    val rangedEvent = projected[2]
    assertEquals("10:00 AM – 11:30 AM • To Do Tasks", CalendarWidgets.buildScheduleItemMetadata(rangedEvent))

    val completedEvent = projected[3]
    assertTrue(completedEvent.isTodoTask)
    assertTrue(completedEvent.isCompletedTask)
    assertEquals("", completedEvent.location)
    assertEquals(CalendarEventColor.TOMATO, completedEvent.color)

    // Filtering showTodos = false hides To Do tasks while keeping device calendar events
    val deviceEv = CalendarEvent(
      id = "dev_ev_1",
      title = "Dentist",
      startMillis = day.withTime(10, 0),
      endMillis = day.withTime(11, 0),
      deviceCalendarId = 5L,
      deviceEventId = 50L,
      deviceCalendarName = "Personal",
      isPreExpandedInstance = true,
    )
    val withTodos = CalendarEngine.occurrencesForDay(
      events = listOf(deviceEv) + projected,
      day = day,
      showTodos = true,
      enabledDeviceCalendarIds = setOf(5L),
    )
    assertEquals(5, withTodos.size)

    val withoutTodos = CalendarEngine.occurrencesForDay(
      events = listOf(deviceEv) + projected,
      day = day,
      showTodos = false,
      enabledDeviceCalendarIds = setOf(5L),
    )
    assertEquals(1, withoutTodos.size)
    assertEquals("Dentist", withoutTodos.single().event.title)
  }

  @Test
  fun exportAndImportIcs_roundTripsEventsWithColorsCalendarNamesAndRecurrence() {
    val day = CalendarDay(2026, 11, 24)
    val original = listOf(
      CalendarEvent(
        id = "ics_1",
        title = "Architecture Review",
        description = "Discuss device calendar sync",
        location = "Building 4",
        startMillis = day.withTime(13, 30),
        endMillis = day.withTime(15, 0),
        isAllDay = false,
        color = CalendarEventColor.BLUEBERRY,
        recurrence = CalendarRecurrence.BIWEEKLY,
        deviceCalendarName = "Work",
      ),
      CalendarEvent(
        id = "ics_2",
        title = "Company Offsite",
        description = "All-day retreat",
        location = "Austin, TX",
        startMillis = day.toStartOfDayMillis(),
        endMillis = day.toEndOfDayMillis(),
        isAllDay = true,
        color = CalendarEventColor.TANGERINE,
        recurrence = CalendarRecurrence.YEARLY,
        deviceCalendarName = "Travel",
      ),
    )

    val icsText = CalendarEngine.exportEventsToIcs(original)
    assertTrue(icsText.contains("BEGIN:VCALENDAR"))
    assertTrue(icsText.contains("SUMMARY:Architecture Review"))
    assertTrue(icsText.contains("RRULE:FREQ=WEEKLY;INTERVAL=2"))

    val imported = CalendarEngine.importEventsFromIcs(icsText)
    assertEquals(2, imported.size)
    assertEquals("Architecture Review", imported[0].title)
    assertEquals("Building 4", imported[0].location)
    assertEquals("Work", imported[0].calendarSourceLabel)
    assertEquals(CalendarEventColor.BLUEBERRY, imported[0].color)
    assertEquals(CalendarRecurrence.BIWEEKLY, imported[0].recurrence)
    assertFalse(imported[0].isAllDay)

    assertEquals("Company Offsite", imported[1].title)
    assertTrue(imported[1].isAllDay)
    assertEquals("Travel", imported[1].calendarSourceLabel)
    assertEquals(CalendarEventColor.TANGERINE, imported[1].color)
    assertEquals(CalendarRecurrence.YEARLY, imported[1].recurrence)
  }

  @Test
  fun dataBackupAndSearchIntegration_persistsViewPreferencesAndFindsDeviceCalendarEvents() {
    val day = CalendarDay(2026, 11, 23)
    val event = CalendarEvent(
      id = "ev_dentist",
      title = "Dental Cleaning Appointment",
      description = "Dr. Smith Family Dentistry",
      location = "Main Street Clinic",
      startMillis = day.withTime(11, 0),
      endMillis = day.withTime(12, 0),
      color = CalendarEventColor.SAGE,
      isFavorite = true,
      deviceCalendarId = 1L,
      deviceEventId = 77L,
      deviceCalendarName = "Health",
    )
    val sourceRepo = InMemoryCalendarRepository(
      initialEvents = listOf(event),
      initialViewMode = CalendarViewMode.WEEK,
    )

    // Universal Search Engine integration (with no built-in internal holidays)
    val searchResults = SearchEngine.search(
      query = "Dental Cleaning",
      dataSources = SearchDataSources(calendarRepository = sourceRepo),
    )
    assertTrue(
      searchResults.any {
        it.tool == Tool.CALENDAR &&
          it.resultType == SearchResultType.CALENDAR_EVENT &&
          it.title == "Dental Cleaning Appointment"
      }
    )
    val holidayResults = SearchEngine.search(
      query = "New Year's Day",
      dataSources = SearchDataSources(calendarRepository = sourceRepo),
    )
    assertTrue(holidayResults.none { it.resultType == SearchResultType.CALENDAR_EVENT })

    // Full app JSON data backup & restore round-trip
    val json = exportDataToJson(ToolboxDataRepositories(calendarRepository = sourceRepo))
    val targetRepo = InMemoryCalendarRepository()
    assertTrue(importDataFromJson(json, ToolboxDataRepositories(calendarRepository = targetRepo)))
    assertEquals(CalendarViewMode.WEEK, targetRepo.getViewMode())
  }

  @Test
  fun calendarWidgets_resolvesDailyStateAndStepsDays() {
    CalendarWidgets.clearInMemoryStateForTesting()
    val today = CalendarDay(2026, 11, 23)
    val yesterday = CalendarDay(2026, 11, 22)
    val tomorrow = CalendarDay(2026, 11, 24)
    val pastDayEvent = CalendarEvent(
      id = "w_past_day",
      title = "Yesterday Dinner",
      startMillis = yesterday.withTime(19, 0),
      endMillis = yesterday.withTime(20, 0),
    )
    val pastTodayEvent = CalendarEvent(
      id = "w_past_today",
      title = "Early Workout",
      startMillis = today.withTime(6, 0),
      endMillis = today.withTime(7, 0),
    )
    val upcomingTodayEvent = CalendarEvent(
      id = "w_1",
      title = "Morning Coffee",
      startMillis = today.withTime(8, 30),
      endMillis = today.withTime(9, 0),
    )
    val tomorrowEvent = CalendarEvent(
      id = "w_2",
      title = "Design Sprint",
      startMillis = tomorrow.withTime(10, 0),
      endMillis = tomorrow.withTime(11, 0),
    )
    val repo = InMemoryCalendarRepository(
      initialEvents = listOf(pastDayEvent, pastTodayEvent, upcomingTodayEvent, tomorrowEvent),
    )

    val state = CalendarWidgets.resolveWidgetState(
      context = null,
      calendarRepository = repo,
      focusedDayOverride = today,
      todayOverride = today,
      nowMillis = today.withTime(8, 0),
    )
    assertTrue(state.isToday)
    assertEquals("23", state.dayNumberText)
    assertTrue(state.headerTitle.contains("Today"))
    assertTrue(state.agendaSummaryText.contains("Morning Coffee"))
    assertFalse(state.agendaSummaryText.contains("Yesterday Dinner"))
    assertFalse(state.agendaSummaryText.contains("Early Workout"))
    assertEquals(2, state.scheduleItems.size)
    assertEquals("Morning Coffee", state.scheduleItems[0].occurrence?.event?.title)
    assertEquals("Design Sprint", state.scheduleItems[1].occurrence?.event?.title)

    // Step forward and reset to Today
    CalendarWidgets.saveFocusedDay(null, today)
    assertEquals(CalendarDay(2026, 11, 24), CalendarWidgets.stepFocusedDay(null, 1))
    assertEquals(CalendarDay(2026, 11, 23), CalendarWidgets.stepFocusedDay(null, -1))
    CalendarWidgets.clearInMemoryStateForTesting()
  }

  @Test
  fun calendarMonthWidgets_resolvesMonthlyGridAndStepsMonths() {
    CalendarWidgets.clearInMemoryStateForTesting()
    val today = CalendarDay(2026, 11, 23)
    val event1 = CalendarEvent(
      id = "m_1",
      title = "Design Review",
      startMillis = today.withTime(10, 0),
      endMillis = today.withTime(11, 0),
    )
    val event2 = CalendarEvent(
      id = "m_2",
      title = "Team Dinner",
      startMillis = CalendarDay(2026, 11, 27).withTime(18, 0),
      endMillis = CalendarDay(2026, 11, 27).withTime(20, 0),
    )
    val repo = InMemoryCalendarRepository(
      initialEvents = listOf(event1, event2),
    )

    val monthState = CalendarWidgets.resolveMonthWidgetState(
      context = null,
      calendarRepository = repo,
      focusedMonthDayOverride = today,
      todayOverride = today,
    )
    assertTrue(monthState.isCurrentMonth)
    assertEquals(2026, monthState.year)
    assertEquals(11, monthState.month)
    assertEquals(42, monthState.gridDays.size)
    assertEquals("November 2026", monthState.headerTitle)
    assertEquals("23", monthState.badgeDayNumberText)
    assertEquals(2, monthState.totalMonthOccurrences)
    assertEquals(1, monthState.occurrencesByDay[today]?.size)
    assertEquals(1, monthState.occurrencesByDay[CalendarDay(2026, 11, 27)]?.size)
    assertTrue(monthState.headerSubtitle.contains("Today: 1 event"))
    assertTrue(monthState.headerSubtitle.contains("2 events this month"))

    // Step months forward/backward and reset to Today
    CalendarWidgets.saveFocusedMonthDay(null, today)
    val nextMonth = CalendarWidgets.stepFocusedMonth(null, 1)
    assertEquals(2026, nextMonth.year)
    assertEquals(12, nextMonth.month)

    val prevMonth = CalendarWidgets.stepFocusedMonth(null, -2)
    assertEquals(2026, prevMonth.year)
    assertEquals(10, prevMonth.month)

    val resetMonth = CalendarWidgets.resetFocusedMonthToToday(null, today)
    assertEquals(today, resetMonth)
    CalendarWidgets.clearInMemoryStateForTesting()
  }

  @Test
  fun recurringEventReminder_advancesTriggerAndConsumesAlarmOnce() {
    val startDay = CalendarDay(2026, 11, 20)
    val startMs = startDay.withTime(10, 0)
    val endMs = startDay.withTime(11, 0)
    val recurringEvent = CalendarEvent(
      id = "rec_alarm_1",
      title = "Daily Standup",
      startMillis = startMs,
      endMillis = endMs,
      recurrence = CalendarRecurrence.DAILY,
      reminderMinutesBefore = 30,
    )

    // 1. At initial day before 9:30 AM, trigger is 9:30 AM on Nov 20
    val firstTrigger = startDay.withTime(9, 30)
    assertEquals(firstTrigger, recurringEvent.triggerAlarmAtMillis(nowMillis = startDay.withTime(8, 0)))

    // 2. Consume the first alarm via CalendarEngine.consumeScheduledEventAlarm
    val repo = InMemoryCalendarRepository(initialEvents = listOf(recurringEvent))
    val consumedFirst = CalendarEngine.consumeScheduledEventAlarm(
      repository = repo,
      eventId = recurringEvent.id,
      triggerMillis = firstTrigger,
      nowMillis = firstTrigger,
    )
    assertNotNull(consumedFirst)
    assertEquals(firstTrigger, consumedFirst?.notifiedTriggerMillis)

    // Duplicate alarm firing for the same triggerMillis returns null (idempotent guard)
    val duplicateFirst = CalendarEngine.consumeScheduledEventAlarm(
      repository = repo,
      eventId = recurringEvent.id,
      triggerMillis = firstTrigger,
      nowMillis = firstTrigger,
    )
    assertNull(duplicateFirst)

    // 3. After first occurrence is notified, triggerAlarmAtMillis advances to Nov 21 at 9:30 AM
    val nextDay = CalendarDay(2026, 11, 21)
    val secondTrigger = nextDay.withTime(9, 30)
    val updatedEvent = repo.loadEvents().first()
    assertEquals(secondTrigger, updatedEvent.triggerAlarmAtMillis(nowMillis = firstTrigger + 1_000L))
  }

  @Test
  fun deviceCalendarUtcAllDayAndRruleHelpers_roundTripWithoutTimezoneDayShift() {
    val targetDay = CalendarDay(2026, 11, 27)
    val multiEndDay = CalendarDay(2026, 11, 29)

    // Single-day UTC midnight [2026-11-27T00:00Z, 2026-11-28T00:00Z) -> stays Nov 27 in local time
    val (singleUtcStart, singleUtcEnd) = CalendarEngine.localAllDayToUtcRangeMillis(targetDay)
    assertEquals(86_400_000L, singleUtcEnd - singleUtcStart)
    val (localStart, localEnd) = CalendarEngine.utcAllDayRangeToLocalMillis(singleUtcStart, singleUtcEnd)
    assertEquals(targetDay, CalendarDay.fromMillis(localStart))
    assertEquals(targetDay, CalendarDay.fromMillis(localEnd))
    assertEquals("P1D", CalendarEngine.formatRfc5545Duration(localStart, localEnd, isAllDay = true))

    // Multi-day all-day [2026-11-27 .. 2026-11-29] (3 days -> P3D)
    val (multiUtcStart, multiUtcEnd) = CalendarEngine.localAllDayToUtcRangeMillis(targetDay, multiEndDay)
    val (multiLocalStart, multiLocalEnd) = CalendarEngine.utcAllDayRangeToLocalMillis(multiUtcStart, multiUtcEnd)
    assertEquals(targetDay, CalendarDay.fromMillis(multiLocalStart))
    assertEquals(multiEndDay, CalendarDay.fromMillis(multiLocalEnd - 1L))
    assertEquals("P3D", CalendarEngine.formatRfc5545Duration(multiLocalStart, multiLocalEnd, isAllDay = true))

    // Timed RFC 5545 duration (90 minutes -> PT5400S)
    assertEquals(
      "PT5400S",
      CalendarEngine.formatRfc5545Duration(
        targetDay.withTime(10, 0),
        targetDay.withTime(11, 30),
        isAllDay = false,
      ),
    )

    // RRULE round-trip for all recurrence rules
    CalendarRecurrence.entries.forEach { rec ->
      val rrule = CalendarEngine.toRruleString(rec)
      assertEquals(rec, CalendarEngine.fromRruleString(rrule))
    }
  }

  @Test
  fun deviceCalendarPickerFilter_andPreExpandedInstances_filterIndependentlyAndAvoidDuplicateExpansion() {
    val calPersonal = DeviceCalendarInfo(
      id = 10L,
      displayName = "alex@gmail.com",
      accountName = "alex@gmail.com",
      colorArgb = 0xFF039BE5.toInt(),
      isVisible = true,
      isPrimary = true,
      accessLevel = android.provider.CalendarContract.Calendars.CAL_ACCESS_OWNER,
    )
    val calWork = DeviceCalendarInfo(
      id = 20L,
      displayName = "Engineering Team",
      accountName = "alex@company.com",
      colorArgb = 0xFF3F51B5.toInt(),
      isVisible = true,
      isPrimary = false,
      accessLevel = android.provider.CalendarContract.Calendars.CAL_ACCESS_EDITOR,
    )
    val calReadOnly = DeviceCalendarInfo(
      id = 30L,
      displayName = "Public Holidays",
      accountName = "holidays@group.v.calendar.google.com",
      colorArgb = 0xFF0B8043.toInt(),
      isVisible = false,
      isPrimary = false,
      accessLevel = android.provider.CalendarContract.Calendars.CAL_ACCESS_READ,
    )
    val calendars = listOf(calPersonal, calWork, calReadOnly)

    assertTrue(calPersonal.isWritable)
    assertTrue(calWork.isWritable)
    assertFalse(calReadOnly.isWritable)
    assertEquals(CalendarEventColor.PEACOCK, calPersonal.closestSwatch)
    assertEquals(CalendarEventColor.BLUEBERRY, calWork.closestSwatch)
    assertEquals(CalendarEventColor.BASIL, calReadOnly.closestSwatch)

    // Default active IDs pick system-visible calendars (10L, 20L)
    val defaultEnabled = CalendarEngine.resolveActiveDeviceCalendarIds(calendars, storedEnabledIds = null)
    assertEquals(setOf(10L, 20L), defaultEnabled)

    // Explicit picker selection overrides system visibility
    val customEnabled = CalendarEngine.resolveActiveDeviceCalendarIds(calendars, storedEnabledIds = setOf(20L, 30L))
    assertEquals(setOf(20L, 30L), customEnabled)

    // Default target resolution picks primary writable device calendar (10L) or explicit preferred calendar (20L)
    val writable = calendars.filter { it.isWritable }
    assertEquals(
      10L,
      CalendarEngine.resolveDefaultTargetDeviceCalendarId(
        preferredId = null,
        writableCalendars = writable,
        enabledDeviceCalendarIds = defaultEnabled,
        syncEnabled = true,
      ),
    )
    assertEquals(
      20L,
      CalendarEngine.resolveDefaultTargetDeviceCalendarId(
        preferredId = 20L,
        writableCalendars = writable,
        enabledDeviceCalendarIds = defaultEnabled,
        syncEnabled = true,
      ),
    )

    // Pre-expanded recurring instances from CalendarContract.Instances must NOT double-expand onto later days
    val day1 = CalendarDay(2026, 11, 23)
    val day2 = CalendarDay(2026, 11, 24)
    val inst1 = CalendarEvent(
      id = "device_cal_20_ev_99_${day1.withTime(9, 0)}",
      title = "Eng Standup",
      startMillis = day1.withTime(9, 0),
      endMillis = day1.withTime(9, 30),
      color = CalendarEventColor.BLUEBERRY,
      recurrence = CalendarRecurrence.DAILY,
      deviceCalendarId = 20L,
      deviceEventId = 99L,
      deviceCalendarName = "Engineering Team",
      deviceAccountName = "alex@company.com",
      isPreExpandedInstance = true,
    )
    val inst2 = inst1.copy(
      id = "device_cal_20_ev_99_${day2.withTime(9, 0)}",
      startMillis = day2.withTime(9, 0),
      endMillis = day2.withTime(9, 30),
    )
    val allInstances = listOf(inst1, inst2)

    // Even when To Do tasks are unchecked (showTodos = false), enabled device calendar 20L still renders!
    val day2Occs = CalendarEngine.occurrencesForDay(
      events = allInstances,
      day = day2,
      showTodos = false,
      enabledDeviceCalendarIds = setOf(20L),
    )
    assertEquals(1, day2Occs.size)
    assertEquals(inst2.id, day2Occs.first().event.id)

    // Unchecking calendar 20L hides its occurrences
    val hiddenOccs = CalendarEngine.occurrencesForDay(
      events = allInstances,
      day = day2,
      showTodos = true,
      enabledDeviceCalendarIds = setOf(10L),
    )
    assertTrue(hiddenOccs.isEmpty())

    // Search deduplicates recurring device instances & filters by deviceCalendarIdFilter
    val searchMatches = CalendarEngine.searchEvents(
      events = allInstances,
      query = "Engineering",
      deviceCalendarIdFilter = 20L,
    )
    assertEquals(1, searchMatches.size)
    assertEquals("Eng Standup", searchMatches.first().title)

    // Widget favorite toggle supports device calendar instance IDs
    val repo = InMemoryCalendarRepository()
    assertTrue(CalendarWidgets.toggleEventFavoriteFromWidget(null, inst1.id, repo))
    assertTrue("device_ev_20_99" in repo.getFavoriteEventKeys())
    assertTrue(CalendarWidgets.toggleEventFavoriteFromWidget(null, inst2.id, repo))
    assertFalse("device_ev_20_99" in repo.getFavoriteEventKeys())
  }

  @Test
  fun customRecurrence_supportsMultiWeekdayIntervalsMonthlyModesUntilDateAndOccurrenceCounts() {
    // 1. Every 2 weeks on Mon, Wed, Fri ending after 5 occurrences (starting Wed Nov 25, 2026)
    val startWed = CalendarDay(2026, 11, 25) // Wednesday
    val customWeeklyRule = CustomRecurrenceRule(
      interval = 2,
      frequency = CustomRecurrenceFrequency.WEEK,
      daysOfWeek = setOf(Calendar.MONDAY, Calendar.WEDNESDAY, Calendar.FRIDAY),
      endMode = RecurrenceEndMode.AFTER_OCCURRENCES,
      maxOccurrences = 5,
    )
    val customWeeklyEvent = CalendarEvent(
      id = "ev_custom_weekly",
      title = "PT Rehab Session",
      startMillis = startWed.withTime(16, 0),
      endMillis = startWed.withTime(17, 0),
      customRecurrence = customWeeklyRule,
    )

    // Week 0 (Nov 22..28): Wed Nov 25 (#1), Fri Nov 27 (#2); Mon Nov 23 is before startWed -> null
    assertNull(CalendarEngine.occurrenceForDay(customWeeklyEvent, CalendarDay(2026, 11, 23)))
    assertNotNull(CalendarEngine.occurrenceForDay(customWeeklyEvent, CalendarDay(2026, 11, 25)))
    assertNotNull(CalendarEngine.occurrenceForDay(customWeeklyEvent, CalendarDay(2026, 11, 27)))

    // Week 1 (Nov 29..Dec 5): skipped because interval == 2
    assertNull(CalendarEngine.occurrenceForDay(customWeeklyEvent, CalendarDay(2026, 11, 30)))
    assertNull(CalendarEngine.occurrenceForDay(customWeeklyEvent, CalendarDay(2026, 12, 2)))
    assertNull(CalendarEngine.occurrenceForDay(customWeeklyEvent, CalendarDay(2026, 12, 4)))

    // Week 2 (Dec 6..12): Mon Dec 7 (#3), Wed Dec 9 (#4), Fri Dec 11 (#5) -> hits maxOccurrences = 5!
    assertNotNull(CalendarEngine.occurrenceForDay(customWeeklyEvent, CalendarDay(2026, 12, 7)))
    assertNotNull(CalendarEngine.occurrenceForDay(customWeeklyEvent, CalendarDay(2026, 12, 9)))
    assertNotNull(CalendarEngine.occurrenceForDay(customWeeklyEvent, CalendarDay(2026, 12, 11)))

    // Week 4 (Dec 20..26): Mon Dec 21 would be #6 -> null because maxOccurrences == 5!
    assertNull(CalendarEngine.occurrenceForDay(customWeeklyEvent, CalendarDay(2026, 12, 21)))

    // 2. End On Date (On Dec 28, 2026): Every 3 days starting Nov 28, 2026 until Dec 4, 2026
    val satNov28 = CalendarDay(2026, 11, 28)
    val untilRule = CustomRecurrenceRule(
      interval = 3,
      frequency = CustomRecurrenceFrequency.DAY,
      endMode = RecurrenceEndMode.ON_DATE,
      endDateKey = "2026-12-04",
    )
    val untilEvent = CalendarEvent(
      id = "ev_until",
      title = "Medication Check",
      startMillis = satNov28.withTime(9, 0),
      endMillis = satNov28.withTime(9, 30),
      customRecurrence = untilRule,
    )
    assertNotNull(CalendarEngine.occurrenceForDay(untilEvent, CalendarDay(2026, 11, 28)))
    assertNotNull(CalendarEngine.occurrenceForDay(untilEvent, CalendarDay(2026, 12, 1)))
    assertNotNull(CalendarEngine.occurrenceForDay(untilEvent, CalendarDay(2026, 12, 4))) // Inclusive end date
    assertNull(CalendarEngine.occurrenceForDay(untilEvent, CalendarDay(2026, 12, 7))) // Past end date

    // 3. Monthly on the 4th Saturday (Nov 28, 2026 -> Dec 26, 2026 -> Jan 23, 2027)
    val nthMonthlyRule = CustomRecurrenceRule(
      interval = 1,
      frequency = CustomRecurrenceFrequency.MONTH,
      monthlyMode = CustomRecurrenceMonthlyMode.NTH_WEEKDAY,
      monthlyOrdinal = 4,
      monthlyDayOfWeek = Calendar.SATURDAY,
      endMode = RecurrenceEndMode.NEVER,
    )
    val nthMonthlyEvent = CalendarEvent(
      id = "ev_nth_sat",
      title = "Repair Cafe",
      startMillis = satNov28.withTime(10, 0),
      endMillis = satNov28.withTime(13, 0),
      customRecurrence = nthMonthlyRule,
    )
    assertNotNull(CalendarEngine.occurrenceForDay(nthMonthlyEvent, CalendarDay(2026, 11, 28)))
    assertNotNull(CalendarEngine.occurrenceForDay(nthMonthlyEvent, CalendarDay(2026, 12, 26)))
    assertNull(CalendarEngine.occurrenceForDay(nthMonthlyEvent, CalendarDay(2026, 12, 28)))
    assertNotNull(CalendarEngine.occurrenceForDay(nthMonthlyEvent, CalendarDay(2027, 1, 23)))

    // 4. JSON + ICS + RRULE round-trip preserves custom recurrence fields
    val jsonRoundTripped = CalendarEvent.fromJson(customWeeklyEvent.toJson())
    assertEquals(customWeeklyRule, jsonRoundTripped.customRecurrence)
    assertTrue(jsonRoundTripped.recurrenceLabel.contains("Every 2 weeks on Mon, Wed, Fri"))
    assertTrue(jsonRoundTripped.recurrenceLabel.contains("5 occurrences"))

    val icsExported = CalendarEngine.exportEventsToIcs(listOf(customWeeklyEvent, untilEvent))
    assertTrue(icsExported.contains("RRULE:FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,WE,FR;COUNT=5"))
    assertTrue(icsExported.contains("RRULE:FREQ=DAILY;INTERVAL=3;UNTIL=20261204T235959Z"))

    val icsImported = CalendarEngine.importEventsFromIcs(icsExported)
    assertEquals(2, icsImported.size)
    assertEquals(customWeeklyRule, icsImported[0].customRecurrence)
    assertEquals(untilRule, icsImported[1].customRecurrence)
  }

  @Test
  fun icsRfc5545_handlesUtcZ_multiDayAllDay_dstSpringForward_foldedLines_andLeapYearAlarms() {
    val savedTz = java.util.TimeZone.getDefault()
    try {
      java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("America/Chicago"))

      // 1. Multi-day all-day round-trip (Nov 24 -> Nov 28 = 5 days, DTEND;VALUE=DATE:20261129)
      val fiveDayVacation = CalendarEvent(
        id = "vac_5d",
        title = "Thanksgiving Trip",
        startMillis = CalendarDay(2026, 11, 24).toStartOfDayMillis(),
        endMillis = CalendarDay(2026, 11, 28).toEndOfDayMillis(),
        isAllDay = true,
      )
      val exportedVacationIcs = CalendarEngine.exportEventsToIcs(listOf(fiveDayVacation))
      assertTrue(exportedVacationIcs.contains("DTSTART;VALUE=DATE:20261124"))
      assertTrue(exportedVacationIcs.contains("DTEND;VALUE=DATE:20261129"))
      val importedVacation = CalendarEngine.importEventsFromIcs(exportedVacationIcs).single()
      assertEquals(CalendarDay(2026, 11, 24), importedVacation.startDay)
      assertEquals(CalendarDay(2026, 11, 28), importedVacation.endDay)

      // 2. UTC Z timestamp (15:00Z == 09:00 CST), folded DESCRIPTION, \\n vs \N, and DST 2026-03-08 all-day without DTEND
      val externalIcs = """
        BEGIN:VCALENDAR
        VERSION:2.0
        BEGIN:VEVENT
        UID:utc-test-1
        SUMMARY:Global Sync
        DESCRIPTION:Folded first part 
         second part\\nliteral and\Nnewline
        DTSTART:20261128T150000Z
        DTEND:20261128T160000Z
        END:VEVENT
        BEGIN:VEVENT
        UID:dst-allday-1
        SUMMARY:Spring Forward Day
        DTSTART;VALUE=DATE:20260308
        END:VEVENT
        END:VCALENDAR
      """.trimIndent()
      val parsed = CalendarEngine.importEventsFromIcs(externalIcs)
      assertEquals(2, parsed.size)
      val utcEv = parsed[0]
      val cal = Calendar.getInstance().apply { timeInMillis = utcEv.startMillis }
      assertEquals(9, cal.get(Calendar.HOUR_OF_DAY))
      assertEquals("Folded first part second part\\nliteral and\nnewline", utcEv.description)

      val dstEv = parsed[1]
      assertTrue(dstEv.isAllDay)
      assertEquals(CalendarDay(2026, 3, 8), dstEv.startDay)
      assertEquals(CalendarDay(2026, 3, 8), dstEv.endDay)

      // 3. Leap-year Feb 29 YEARLY reminder finds Feb 29, 2028 (> 730 days ahead)
      val leapBirthday = CalendarEvent(
        id = "leap_bday",
        title = "Leap Day Anniversary",
        startMillis = CalendarDay(2024, 2, 29).withTime(9, 0),
        endMillis = CalendarDay(2024, 2, 29).withTime(10, 0),
        recurrence = CalendarRecurrence.YEARLY,
        reminderMinutesBefore = 0,
      )
      val nextLeapAlarm = leapBirthday.triggerAlarmAtMillis(nowMillis = CalendarDay(2025, 3, 1).withTime(12, 0))
      assertNotNull("Expected Feb 29, 2028 alarm to be found past 2-year horizon", nextLeapAlarm)
      assertEquals(CalendarDay(2028, 2, 29), CalendarDay.fromMillis(nextLeapAlarm!!))

      // 4. DatePicker UTC midnight in UTC+9 (Asia/Tokyo) must land on exact calendar date
      java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Tokyo"))
      val utcPickerMillis = CalendarEngine.calendarDayToDatePickerUtcMillis(CalendarDay(2026, 11, 28))
      val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcPickerMillis
      }
      assertEquals(2026, utcCal.get(Calendar.YEAR))
      assertEquals(Calendar.NOVEMBER, utcCal.get(Calendar.MONTH))
      assertEquals(28, utcCal.get(Calendar.DAY_OF_MONTH))

      // 5. Custom recurrence badge appears in CalendarWidgets schedule metadata
      val customEvent = CalendarEvent(
        id = "cust_meta",
        title = "Biweekly Review",
        startMillis = CalendarDay(2026, 11, 28).withTime(10, 0),
        endMillis = CalendarDay(2026, 11, 28).withTime(11, 0),
        recurrence = CalendarRecurrence.NONE,
        customRecurrence = CustomRecurrenceRule(interval = 2, frequency = CustomRecurrenceFrequency.WEEK),
      )
      val metaText = CalendarWidgets.buildScheduleItemMetadata(customEvent)
      assertTrue("Expected custom recurrence label in metadata: $metaText", metaText.contains("wk", ignoreCase = true) || metaText.contains("week", ignoreCase = true))
    } finally {
      java.util.TimeZone.setDefault(savedTz)
    }
  }

  @Test
  fun calendarEventColors_roundTripAll11SwatchesAcrossClassicModernLocalAndResetToCalendarDefault() {
    // 1. Every swatch's modern UI hex and classic Google SyncAdapter hex maps back to itself 1-to-1
    CalendarEventColor.entries.forEach { swatch ->
      assertEquals(
        "Modern hex for $swatch should map to itself",
        swatch,
        CalendarEventColor.closestToArgb(swatch.argb),
      )
      assertEquals(
        "Classic SyncAdapter hex for $swatch should map to itself",
        swatch,
        CalendarEventColor.closestToArgb(swatch.classicArgb),
      )
      assertEquals(
        swatch,
        CalendarEventColor.resolveDeviceInstanceColor(
          displayColorArgb = 0xFF5484ED.toInt(),
          eventColorKey = swatch.googleColorKey,
          accountType = "com.google",
        ),
      )
    }

    // 2. Classic Google Calendar Colors table ("1".."11") round-trips every single swatch losslessly
    val googleClassicEntries = CalendarEventColor.entries.map { swatch ->
      DeviceCalendarHelper.AccountEventColorEntry(
        colorKey = swatch.googleColorKey,
        colorArgb = swatch.classicArgb,
      )
    }
    CalendarEventColor.entries.forEach { desired ->
      val picked = DeviceCalendarHelper.pickBestAccountEventColor(
        entries = googleClassicEntries,
        accountType = "com.google",
        desiredSwatch = desired,
      )
      assertNotNull(picked)
      assertEquals(desired.googleColorKey, picked!!.colorKey)
      val readBack = CalendarEventColor.resolveDeviceInstanceColor(
        displayColorArgb = picked.colorArgb,
        eventColorKey = picked.colorKey,
        accountType = "com.google",
      )
      assertEquals("Google Calendar round-trip failed for $desired", desired, readBack)
    }

    // 3. Non-Google CalDAV account with arbitrary keys ("caldav_0"..) and classic pastel colors still round-trips all 11
    val caldavClassicEntries = CalendarEventColor.entries.mapIndexed { idx, swatch ->
      DeviceCalendarHelper.AccountEventColorEntry(
        colorKey = "caldav_$idx",
        colorArgb = swatch.classicArgb,
      )
    }
    CalendarEventColor.entries.forEach { desired ->
      val picked = DeviceCalendarHelper.pickBestAccountEventColor(
        entries = caldavClassicEntries,
        accountType = "at.bitfire.davdroid",
        desiredSwatch = desired,
      )
      assertNotNull(picked)
      assertEquals(
        "CalDAV color round-trip failed for $desired",
        desired,
        CalendarEventColor.closestToArgb(picked!!.colorArgb),
      )
    }

    // 4. Updating an event back to the calendar's default swatch explicitly clears EVENT_COLOR_KEY and EVENT_COLOR
    val peacockCalendar = DeviceCalendarInfo(
      id = 1L,
      displayName = "Personal",
      accountName = "user@gmail.com",
      accountType = "com.google",
      colorArgb = CalendarEventColor.PEACOCK.argb,
    )
    val resetOnUpdate = DeviceCalendarHelper.computeEventColorMutation(
      eventColor = CalendarEventColor.PEACOCK,
      targetCalendar = peacockCalendar,
      matchedAccountColor = null,
      isUpdate = true,
      colorWriteMode = DeviceCalendarHelper.ColorWriteMode.FULL,
    )
    assertEquals("", resetOnUpdate.eventColorKey)
    assertTrue(resetOnUpdate.clearEventColorToNull)
    assertNull(resetOnUpdate.eventColorArgb)

    val defaultOnInsert = DeviceCalendarHelper.computeEventColorMutation(
      eventColor = CalendarEventColor.PEACOCK,
      targetCalendar = peacockCalendar,
      matchedAccountColor = null,
      isUpdate = false,
      colorWriteMode = DeviceCalendarHelper.ColorWriteMode.FULL,
    )
    assertNull(defaultOnInsert.eventColorKey)
    assertFalse(defaultOnInsert.clearEventColorToNull)
    assertNull(defaultOnInsert.eventColorArgb)

    // 5. Local/on-device calendar with no Colors table writes EVENT_COLOR directly
    val localCalendar = DeviceCalendarInfo(
      id = 2L,
      displayName = "On-device",
      colorArgb = CalendarEventColor.PEACOCK.argb,
    )
    val localGrapeUpdate = DeviceCalendarHelper.computeEventColorMutation(
      eventColor = CalendarEventColor.GRAPE,
      targetCalendar = localCalendar,
      matchedAccountColor = null,
      isUpdate = true,
      colorWriteMode = DeviceCalendarHelper.ColorWriteMode.FULL,
    )
    assertEquals("", localGrapeUpdate.eventColorKey)
    assertFalse(localGrapeUpdate.clearEventColorToNull)
    assertEquals(CalendarEventColor.GRAPE.argb, localGrapeUpdate.eventColorArgb)

    // 6. Restrictive provider override preserves user swatch until provider color changes externally
    val override = DeviceEventColorOverride(
      color = CalendarEventColor.GRAPE,
      providerDisplayColorArgb = 0xFF0078D4.toInt(),
    )
    assertEquals(
      CalendarEventColor.GRAPE,
      DeviceCalendarHelper.resolveEffectiveInstanceSwatch(
        providerSwatch = CalendarEventColor.PEACOCK,
        displayColorArgb = 0xFF0078D4.toInt(),
        override = override,
      ),
    )
    assertEquals(
      CalendarEventColor.TOMATO,
      DeviceCalendarHelper.resolveEffectiveInstanceSwatch(
        providerSwatch = CalendarEventColor.TOMATO,
        displayColorArgb = 0xFFD50000.toInt(),
        override = override,
      ),
    )
  }

  @Test
  fun calendarNotificationHelper_computesUpcomingAlarmsDeduplicatesAndFormats() {
    val now = CalendarDay(2026, 12, 17).withTime(9, 0)
    val soonEvent = CalendarEvent(
      id = "device_cal_1_ev_101_${CalendarDay(2026, 12, 17).withTime(10, 0)}",
      title = "Team Standup",
      location = "Room 4B",
      startMillis = CalendarDay(2026, 12, 17).withTime(10, 0),
      endMillis = CalendarDay(2026, 12, 17).withTime(10, 30),
      reminderMinutesBefore = 30,
      deviceCalendarId = 1L,
      deviceEventId = 101L,
      deviceCalendarName = "Work",
    )
    val laterEvent = CalendarEvent(
      id = "device_cal_1_ev_102_${CalendarDay(2026, 12, 17).withTime(14, 0)}",
      title = "Dentist",
      startMillis = CalendarDay(2026, 12, 17).withTime(14, 0),
      endMillis = CalendarDay(2026, 12, 17).withTime(15, 0),
      reminderMinutesBefore = 60,
      deviceCalendarId = 1L,
      deviceEventId = 102L,
      deviceCalendarName = "Personal",
    )
    val noReminderEvent = soonEvent.copy(
      id = "device_cal_1_ev_103_${soonEvent.startMillis}",
      deviceEventId = 103L,
      reminderMinutesBefore = CalendarReminderOption.NONE.minutesBefore,
    )
    val disabledCalEvent = soonEvent.copy(
      id = "device_cal_2_ev_104_${soonEvent.startMillis}",
      deviceCalendarId = 2L,
      deviceEventId = 104L,
    )
    val todoEvent = CalendarEvent(
      id = "todo_1",
      title = "Buy milk",
      startMillis = CalendarDay(2026, 12, 17).withTime(11, 0),
      endMillis = CalendarDay(2026, 12, 17).withTime(11, 30),
      reminderMinutesBefore = 10,
      linkedTodoTaskId = "task_1",
    )

    val soonTrigger = soonEvent.startMillis - 30 * 60_000L
    val laterTrigger = laterEvent.startMillis - 60 * 60_000L

    // 1. Filters out disabled calendars, NONE reminders, and To Do tasks; sorts by soonest trigger
    val alarms = CalendarNotificationHelper.computeUpcomingReminderAlarms(
      events = listOf(laterEvent, noReminderEvent, disabledCalEvent, todoEvent, soonEvent),
      enabledCalendarIds = setOf(1L),
      notifiedKeys = emptySet(),
      nowMillis = now,
    )
    assertEquals(2, alarms.size)
    assertEquals(101L, alarms[0].deviceEventId)
    assertEquals(soonTrigger, alarms[0].triggerAtMillis)
    assertEquals(102L, alarms[1].deviceEventId)
    assertEquals(laterTrigger, alarms[1].triggerAtMillis)

    // 2. Deduplicates occurrences already marked as notified
    val dedupKey = CalendarNotificationHelper.buildDedupKey(101L, soonEvent.startMillis, soonTrigger)
    val afterDedup = CalendarNotificationHelper.computeUpcomingReminderAlarms(
      events = listOf(soonEvent, laterEvent),
      enabledCalendarIds = setOf(1L),
      notifiedKeys = setOf(dedupKey),
      nowMillis = now,
    )
    assertEquals(1, afterDedup.size)
    assertEquals(102L, afterDedup[0].deviceEventId)

    // 3. Prunes notified keys to maxEntries keeping the newest entries
    val manyKeys = (1..250).map { "key_$it" }
    val pruned = CalendarNotificationHelper.pruneNotifiedKeys(manyKeys, maxEntries = 200)
    assertEquals(200, pruned.size)
    assertEquals("key_51", pruned.first())
    assertEquals("key_250", pruned.last())

    // 4. Formats notification body and summary cleanly
    val body = CalendarNotificationHelper.formatNotificationBody(
      startMillis = soonEvent.startMillis,
      endMillis = soonEvent.endMillis,
      isAllDay = false,
      location = "Room 4B",
    )
    assertTrue("Expected location in notification body: $body", body.contains("Room 4B"))
    assertEquals(
      "Work • In 30 min",
      CalendarNotificationHelper.formatNotificationSummary("Work", 30, isSnoozed = false),
    )
    assertEquals(
      "Work • Starting now",
      CalendarNotificationHelper.formatNotificationSummary("Work", 0, isSnoozed = false),
    )
    assertEquals(
      "Work • In 1 hour",
      CalendarNotificationHelper.formatNotificationSummary("Work", 60, isSnoozed = false),
    )
    assertEquals(
      "Work • Snoozed",
      CalendarNotificationHelper.formatNotificationSummary("Work", 30, isSnoozed = true),
    )

    // 5. Repository defaults eventNotificationsEnabled to false and persists updates
    val repo = InMemoryCalendarRepository()
    assertFalse(repo.getEventNotificationsEnabled())
    repo.setEventNotificationsEnabled(true)
    assertTrue(repo.getEventNotificationsEnabled())
  }
}
