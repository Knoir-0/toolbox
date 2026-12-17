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
import android.provider.CalendarContract
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.knoir.toolbox.R
import dev.knoir.toolbox.ui.main.AppPermission
import dev.knoir.toolbox.ui.main.NavigationPreferencesBridge
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.createCalendarWidgetIntent
import dev.knoir.toolbox.ui.main.createToolShortcutBitmap
import dev.knoir.toolbox.ui.main.resolveShortcutBackgroundColor
import dev.knoir.toolbox.ui.main.resolveShortcutForegroundColor

/**
 * Resolved reminder alarm entry for an upcoming device calendar event instance.
 */
data class ScheduledCalendarReminderAlarm(
  val alarmKey: String,
  val requestCode: Int,
  val eventId: String,
  val deviceEventId: Long,
  val calendarId: Long,
  val title: String,
  val location: String,
  val startMillis: Long,
  val endMillis: Long,
  val isAllDay: Boolean,
  val reminderMinutesBefore: Int,
  val triggerAtMillis: Long,
  val calendarName: String,
)

/**
 * Helper for posting Toolbox heads-up notifications for device calendar event reminders.
 *
 * Uses a two-pronged Calendar client strategy when the user enables **Event Notifications**:
 * 1. Listens for Android's system [CalendarContract.ACTION_EVENT_REMINDER] broadcasts via
 *    [CalendarProviderReminderReceiver] and queries [CalendarContract.CalendarAlerts].
 * 2. Schedules prompt [AlarmManager] reminders via [CalendarAlarmReceiver] for upcoming
 *    [CalendarContract.Instances] in enabled device calendars, so alerts fire reliably even on
 *    devices where no stock calendar app wakes up provider reminders.
 *
 * Both paths share a persisted deduplication key set (`deviceEventId_startMillis_triggerAtMillis`)
 * so the user never receives duplicate Toolbox notifications for the same reminder occurrence.
 */
object CalendarNotificationHelper {

  const val CHANNEL_ID = "calendar_event_reminders_channel"
  const val CHANNEL_NAME = "Calendar Event Reminders"
  const val ACTION_CALENDAR_EVENT_ALARM = "dev.knoir.toolbox.ACTION_CALENDAR_EVENT_ALARM"
  const val ACTION_CALENDAR_NOTIFICATION_SNOOZE = "dev.knoir.toolbox.ACTION_CALENDAR_NOTIFICATION_SNOOZE"

  const val EXTRA_ALARM_KEY = "extra_calendar_alarm_key"
  const val EXTRA_EVENT_ID = "extra_calendar_event_id"
  const val EXTRA_DEVICE_EVENT_ID = "extra_calendar_device_event_id"
  const val EXTRA_CALENDAR_ID = "extra_calendar_id"
  const val EXTRA_EVENT_TITLE = "extra_calendar_event_title"
  const val EXTRA_EVENT_LOCATION = "extra_calendar_event_location"
  const val EXTRA_EVENT_START_MILLIS = "extra_calendar_event_start_millis"
  const val EXTRA_EVENT_END_MILLIS = "extra_calendar_event_end_millis"
  const val EXTRA_EVENT_ALL_DAY = "extra_calendar_event_all_day"
  const val EXTRA_REMINDER_MINUTES = "extra_calendar_reminder_minutes"
  const val EXTRA_TRIGGER_AT_MILLIS = "extra_calendar_trigger_at_millis"
  const val EXTRA_CALENDAR_NAME = "extra_calendar_name"
  const val EXTRA_NOTIFICATION_ID = "extra_calendar_notification_id"
  const val EXTRA_IS_SNOOZED = "extra_calendar_is_snoozed"

  const val ACTION_LABEL_SNOOZE = "Snooze 10 min"
  const val SNOOZE_DURATION_MILLIS = 10 * 60_000L
  const val LOOKAHEAD_WINDOW_MILLIS = 30L * 24L * 60L * 60L * 1000L
  const val PAST_GRACE_WINDOW_MILLIS = 60_000L
  const val MAX_SCHEDULED_EVENT_ALARMS = 64
  const val MAX_NOTIFIED_KEYS = 200

  fun buildDedupKey(deviceEventId: Long, startMillis: Long, triggerAtMillis: Long): String {
    return "${deviceEventId}_${startMillis}_$triggerAtMillis"
  }

  fun pruneNotifiedKeys(keys: List<String>, maxEntries: Int = MAX_NOTIFIED_KEYS): List<String> {
    if (keys.size <= maxEntries) return keys
    return keys.takeLast(maxEntries)
  }

  /**
   * Computes the soonest upcoming [ScheduledCalendarReminderAlarm] entries for [events],
   * filtering out events without reminders, disabled calendars, already-notified occurrences,
   * and expired alarms.
   */
  fun computeUpcomingReminderAlarms(
    events: List<CalendarEvent>,
    enabledCalendarIds: Set<Long>?,
    notifiedKeys: Set<String>,
    nowMillis: Long = System.currentTimeMillis(),
    maxAlarms: Int = MAX_SCHEDULED_EVENT_ALARMS,
  ): List<ScheduledCalendarReminderAlarm> {
    if (maxAlarms <= 0) return emptyList()
    return events
      .asSequence()
      .filter { it.isDeviceCalendarEvent && it.deviceEventId != null && it.deviceCalendarId != null }
      .filter { it.reminderMinutesBefore >= 0 }
      .filter { ev -> enabledCalendarIds == null || ev.deviceCalendarId in enabledCalendarIds }
      .filter { it.endMillis > nowMillis }
      .mapNotNull { ev ->
        val deviceEventId = ev.deviceEventId ?: return@mapNotNull null
        val calendarId = ev.deviceCalendarId ?: return@mapNotNull null
        val triggerAt = ev.startMillis - ev.reminderMinutesBefore * 60_000L
        if (triggerAt < nowMillis - PAST_GRACE_WINDOW_MILLIS) return@mapNotNull null
        val dedupKey = buildDedupKey(deviceEventId, ev.startMillis, triggerAt)
        if (dedupKey in notifiedKeys) return@mapNotNull null
        ScheduledCalendarReminderAlarm(
          alarmKey = dedupKey,
          requestCode = dedupKey.hashCode(),
          eventId = ev.id,
          deviceEventId = deviceEventId,
          calendarId = calendarId,
          title = ev.title.ifBlank { "(No title)" },
          location = ev.location.trim(),
          startMillis = ev.startMillis,
          endMillis = ev.endMillis,
          isAllDay = ev.isAllDay,
          reminderMinutesBefore = ev.reminderMinutesBefore,
          triggerAtMillis = triggerAt,
          calendarName = ev.calendarSourceLabel,
        )
      }
      .distinctBy { it.alarmKey }
      .sortedWith(compareBy<ScheduledCalendarReminderAlarm> { it.triggerAtMillis }.thenBy { it.startMillis })
      .take(maxAlarms)
      .toList()
  }

  fun formatNotificationBody(
    startMillis: Long,
    endMillis: Long,
    isAllDay: Boolean,
    location: String,
  ): String {
    val timeText = CalendarEngine.formatTimeRange(startMillis, endMillis, isAllDay)
    val cleanLocation = location.trim()
    return if (cleanLocation.isNotEmpty()) {
      "$timeText • $cleanLocation"
    } else {
      timeText
    }
  }

  fun formatNotificationSummary(
    calendarName: String,
    reminderMinutesBefore: Int,
    isSnoozed: Boolean = false,
  ): String {
    val cleanName = calendarName.trim().ifEmpty { "Calendar" }
    if (isSnoozed) return "$cleanName • Snoozed"
    val leadLabel = when {
      reminderMinutesBefore < 0 -> null
      reminderMinutesBefore == 0 -> "Starting now"
      reminderMinutesBefore < 60 -> "In $reminderMinutesBefore min"
      reminderMinutesBefore == 60 -> "In 1 hour"
      reminderMinutesBefore % 1440 == 0 -> {
        val days = reminderMinutesBefore / 1440
        if (days == 1) "In 1 day" else "In $days days"
      }
      reminderMinutesBefore % 60 == 0 -> "In ${reminderMinutesBefore / 60} hours"
      else -> "In $reminderMinutesBefore min"
    }
    return if (leadLabel != null) "$cleanName • $leadLabel" else cleanName
  }

  fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          CHANNEL_NAME,
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "Notifications for upcoming calendar event reminders"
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

  private fun loadNotifiedKeysList(context: Context): List<String> {
    val prefs = context.getSharedPreferences(CALENDAR_PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_CALENDAR_NOTIFIED_EVENT_KEYS, null) ?: return emptyList()
    if (raw.isBlank()) return emptyList()
    return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
  }

  private fun isAlreadyNotified(context: Context, dedupKey: String): Boolean {
    return dedupKey in loadNotifiedKeysList(context)
  }

  private fun markAsNotified(context: Context, dedupKey: String) {
    val prefs = context.getSharedPreferences(CALENDAR_PREFS_NAME, Context.MODE_PRIVATE)
    val current = loadNotifiedKeysList(context).filterNot { it == dedupKey } + dedupKey
    val pruned = pruneNotifiedKeys(current)
    prefs.edit().putString(KEY_CALENDAR_NOTIFIED_EVENT_KEYS, pruned.joinToString(",")).apply()
  }

  private fun loadTrackedAlarmRequestCodes(context: Context): Set<Int> {
    val prefs = context.getSharedPreferences(CALENDAR_PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_CALENDAR_SCHEDULED_ALARM_IDS, null) ?: return emptySet()
    if (raw.isBlank()) return emptySet()
    return raw.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
  }

  private fun saveTrackedAlarmRequestCodes(context: Context, codes: Set<Int>) {
    val prefs = context.getSharedPreferences(CALENDAR_PREFS_NAME, Context.MODE_PRIVATE)
    if (codes.isEmpty()) {
      prefs.edit().remove(KEY_CALENDAR_SCHEDULED_ALARM_IDS).apply()
    } else {
      prefs.edit().putString(KEY_CALENDAR_SCHEDULED_ALARM_IDS, codes.joinToString(",")).apply()
    }
  }

  fun showEventNotification(
    context: Context,
    alarm: ScheduledCalendarReminderAlarm,
    isSnoozed: Boolean = false,
  ) {
    ensureNotificationChannel(context)
    if (!hasNotificationPermission(context)) return

    val notificationId = alarm.requestCode
    val dateKey = CalendarDay.fromMillis(alarm.startMillis).dateKey
    val launchIntent = createCalendarWidgetIntent(
      context = context,
      dateKey = dateKey,
      openEventId = alarm.eventId,
    )
    val pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    val contentPendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      launchIntent,
      pendingIntentFlags,
    )

    val backgroundColor = resolveShortcutBackgroundColor(context = context)
    val foregroundColor = resolveShortcutForegroundColor(backgroundColor)
    val calendarIconBitmap = try {
      createToolShortcutBitmap(
        imageVector = Tool.CALENDAR.icon,
        backgroundColor = backgroundColor,
        foregroundColor = foregroundColor,
      )
    } catch (_: Exception) {
      null
    }

    val bodyText = formatNotificationBody(
      startMillis = alarm.startMillis,
      endMillis = alarm.endMillis,
      isAllDay = alarm.isAllDay,
      location = alarm.location,
    )
    val summaryText = formatNotificationSummary(
      calendarName = alarm.calendarName,
      reminderMinutesBefore = alarm.reminderMinutesBefore,
      isSnoozed = isSnoozed,
    )

    val snoozeIntent = Intent(context, CalendarAlarmReceiver::class.java).apply {
      action = ACTION_CALENDAR_NOTIFICATION_SNOOZE
      putExtra(EXTRA_ALARM_KEY, alarm.alarmKey)
      putExtra(EXTRA_EVENT_ID, alarm.eventId)
      putExtra(EXTRA_DEVICE_EVENT_ID, alarm.deviceEventId)
      putExtra(EXTRA_CALENDAR_ID, alarm.calendarId)
      putExtra(EXTRA_EVENT_TITLE, alarm.title)
      putExtra(EXTRA_EVENT_LOCATION, alarm.location)
      putExtra(EXTRA_EVENT_START_MILLIS, alarm.startMillis)
      putExtra(EXTRA_EVENT_END_MILLIS, alarm.endMillis)
      putExtra(EXTRA_EVENT_ALL_DAY, alarm.isAllDay)
      putExtra(EXTRA_REMINDER_MINUTES, alarm.reminderMinutesBefore)
      putExtra(EXTRA_TRIGGER_AT_MILLIS, alarm.triggerAtMillis)
      putExtra(EXTRA_CALENDAR_NAME, alarm.calendarName)
      putExtra(EXTRA_NOTIFICATION_ID, notificationId)
    }
    val snoozePendingIntent = PendingIntent.getBroadcast(
      context,
      (notificationId * 31) xor 7,
      snoozeIntent,
      pendingIntentFlags,
    )

    val bigTextStyle = NotificationCompat.BigTextStyle()
      .setBigContentTitle(alarm.title)
      .bigText(bodyText)
      .setSummaryText(summaryText)

    val builder = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_calendar)
      .setColor(backgroundColor.toArgb())
      .setContentTitle(alarm.title)
      .setContentText(bodyText)
      .setSubText(summaryText)
      .setStyle(bigTextStyle)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_EVENT)
      .setDefaults(NotificationCompat.DEFAULT_ALL)
      .setAutoCancel(true)
      .setWhen(alarm.startMillis)
      .setShowWhen(true)
      .setContentIntent(contentPendingIntent)
      .addAction(
        NotificationCompat.Action.Builder(
          R.drawable.ic_notification_calendar,
          ACTION_LABEL_SNOOZE,
          snoozePendingIntent,
        ).build()
      )

    if (calendarIconBitmap != null) {
      builder.setLargeIcon(calendarIconBitmap)
    }

    try {
      NotificationManagerCompat.from(context).notify(notificationId, builder.build())
      NavigationPreferencesBridge.activeRepository?.recordPermissionUsage(
        AppPermission.POST_NOTIFICATIONS,
        Tool.CALENDAR,
      )
    } catch (_: SecurityException) {
      // Permission might have been revoked
    }
  }

  private fun scheduleAlarmPendingIntent(
    context: Context,
    alarmManager: AlarmManager,
    triggerAtMillis: Long,
    pendingIntent: PendingIntent,
  ): Boolean {
    val safeTrigger = maxOf(System.currentTimeMillis() + 500L, triggerAtMillis)
    return try {
      val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        alarmManager.canScheduleExactAlarms()
      } else {
        true
      }
      if (canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
        NavigationPreferencesBridge.activeRepository?.recordPermissionUsage(
          AppPermission.SCHEDULE_EXACT_ALARM,
          Tool.CALENDAR,
        )
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
      } else {
        alarmManager.setExact(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
      }
      true
    } catch (_: SecurityException) {
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
          alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
        } else {
          alarmManager.set(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
        }
        true
      } catch (_: Throwable) {
        false
      }
    } catch (_: Throwable) {
      false
    }
  }

  private fun buildAlarmIntent(
    context: Context,
    alarm: ScheduledCalendarReminderAlarm,
    isSnoozed: Boolean = false,
  ): Intent {
    return Intent(context, CalendarAlarmReceiver::class.java).apply {
      action = ACTION_CALENDAR_EVENT_ALARM
      putExtra(EXTRA_ALARM_KEY, alarm.alarmKey)
      putExtra(EXTRA_EVENT_ID, alarm.eventId)
      putExtra(EXTRA_DEVICE_EVENT_ID, alarm.deviceEventId)
      putExtra(EXTRA_CALENDAR_ID, alarm.calendarId)
      putExtra(EXTRA_EVENT_TITLE, alarm.title)
      putExtra(EXTRA_EVENT_LOCATION, alarm.location)
      putExtra(EXTRA_EVENT_START_MILLIS, alarm.startMillis)
      putExtra(EXTRA_EVENT_END_MILLIS, alarm.endMillis)
      putExtra(EXTRA_EVENT_ALL_DAY, alarm.isAllDay)
      putExtra(EXTRA_REMINDER_MINUTES, alarm.reminderMinutesBefore)
      putExtra(EXTRA_TRIGGER_AT_MILLIS, alarm.triggerAtMillis)
      putExtra(EXTRA_CALENDAR_NAME, alarm.calendarName)
      putExtra(EXTRA_IS_SNOOZED, isSnoozed)
    }
  }

  private fun cancelAlarmByRequestCode(context: Context, requestCode: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, CalendarAlarmReceiver::class.java).apply {
      action = ACTION_CALENDAR_EVENT_ALARM
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pendingIntent != null) {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  fun cancelAllEventAlarms(context: Context) {
    val tracked = loadTrackedAlarmRequestCodes(context)
    tracked.forEach { code ->
      cancelAlarmByRequestCode(context, code)
    }
    saveTrackedAlarmRequestCodes(context, emptySet())
  }

  fun scheduleSnoozeAlarm(
    context: Context,
    alarm: ScheduledCalendarReminderAlarm,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val snoozeTrigger = nowMillis + SNOOZE_DURATION_MILLIS
    val snoozedAlarm = alarm.copy(
      alarmKey = "snooze_${alarm.deviceEventId}_${alarm.startMillis}_$snoozeTrigger",
      requestCode = ("snooze_${alarm.deviceEventId}_${alarm.startMillis}").hashCode(),
      triggerAtMillis = snoozeTrigger,
    )
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      snoozedAlarm.requestCode,
      buildAlarmIntent(context, snoozedAlarm, isSnoozed = true),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    if (scheduleAlarmPendingIntent(context, alarmManager, snoozeTrigger, pendingIntent)) {
      val tracked = loadTrackedAlarmRequestCodes(context) + snoozedAlarm.requestCode
      saveTrackedAlarmRequestCodes(context, tracked)
    }
  }

  /**
   * Synchronizes [AlarmManager] reminders for upcoming device calendar event instances
   * over the next [LOOKAHEAD_WINDOW_MILLIS] (30 days) whenever **Event Notifications** is enabled.
   */
  fun syncEventAlarms(
    context: Context,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val appCtx = context.applicationContext ?: context
    val repo = SharedPreferencesCalendarRepository(appCtx)
    if (
      !repo.getEventNotificationsEnabled() ||
      !repo.getSyncDeviceCalendars() ||
      !DeviceCalendarHelper.hasReadPermission(appCtx)
    ) {
      cancelAllEventAlarms(appCtx)
      return
    }

    ensureNotificationChannel(appCtx)

    val calendars = DeviceCalendarHelper.queryDeviceCalendars(appCtx, recordUsage = false)
    if (calendars.isEmpty()) {
      cancelAllEventAlarms(appCtx)
      return
    }
    val storedEnabledIds = repo.getEnabledDeviceCalendarIds()
    val effectiveEnabledIds = CalendarEngine.resolveActiveDeviceCalendarIds(
      availableCalendars = calendars,
      storedEnabledIds = storedEnabledIds,
    )
    if (effectiveEnabledIds.isEmpty()) {
      cancelAllEventAlarms(appCtx)
      return
    }

    val upcomingEvents = DeviceCalendarHelper.queryEventsInRange(
      context = appCtx,
      rangeStartMillis = nowMillis,
      rangeEndMillis = nowMillis + LOOKAHEAD_WINDOW_MILLIS,
      enabledCalendarIds = effectiveEnabledIds,
      calendarsById = calendars.associateBy { it.id },
      favoriteKeys = repo.getFavoriteEventKeys(),
      colorOverrides = repo.getDeviceEventColorOverrides(),
      recordUsage = false,
    )

    val notifiedKeys = loadNotifiedKeysList(appCtx).toSet()
    val upcomingAlarms = computeUpcomingReminderAlarms(
      events = upcomingEvents,
      enabledCalendarIds = effectiveEnabledIds,
      notifiedKeys = notifiedKeys,
      nowMillis = nowMillis,
    )

    val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val newCodes = upcomingAlarms.map { it.requestCode }.toSet()
    val previousCodes = loadTrackedAlarmRequestCodes(appCtx)
    (previousCodes - newCodes).forEach { staleCode ->
      cancelAlarmByRequestCode(appCtx, staleCode)
    }

    val scheduledCodes = mutableSetOf<Int>()
    upcomingAlarms.forEach { alarm ->
      val pendingIntent = PendingIntent.getBroadcast(
        appCtx,
        alarm.requestCode,
        buildAlarmIntent(appCtx, alarm, isSnoozed = false),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      if (scheduleAlarmPendingIntent(appCtx, alarmManager, alarm.triggerAtMillis, pendingIntent)) {
        scheduledCodes.add(alarm.requestCode)
      }
    }
    saveTrackedAlarmRequestCodes(appCtx, scheduledCodes)
  }

  /**
   * Handles a fired [ACTION_CALENDAR_EVENT_ALARM] broadcast from [AlarmManager].
   */
  fun handleScheduledAlarmBroadcast(context: Context, intent: Intent) {
    val appCtx = context.applicationContext ?: context
    val repo = SharedPreferencesCalendarRepository(appCtx)
    if (!repo.getEventNotificationsEnabled() || !hasNotificationPermission(appCtx)) return

    val alarm = extractAlarmFromIntent(intent) ?: return
    val isSnoozed = intent.getBooleanExtra(EXTRA_IS_SNOOZED, false)

    if (!isSnoozed) {
      if (isAlreadyNotified(appCtx, alarm.alarmKey)) return
      markAsNotified(appCtx, alarm.alarmKey)
    }

    showEventNotification(appCtx, alarm, isSnoozed = isSnoozed)
    CalendarWidgets.updateAllWidgets(appCtx)
    syncEventAlarms(appCtx)
  }

  /**
   * Handles an Android system [CalendarContract.ACTION_EVENT_REMINDER] broadcast by querying
   * [CalendarContract.CalendarAlerts] for the triggered [alarmTimeMillis] and posting
   * deduplicated Toolbox notifications for enabled calendars.
   */
  fun handleProviderEventReminder(
    context: Context,
    alarmTimeMillis: Long?,
  ) {
    val appCtx = context.applicationContext ?: context
    val repo = SharedPreferencesCalendarRepository(appCtx)
    if (
      !repo.getEventNotificationsEnabled() ||
      !repo.getSyncDeviceCalendars() ||
      !hasNotificationPermission(appCtx) ||
      !DeviceCalendarHelper.hasReadPermission(appCtx)
    ) {
      return
    }

    val calendars = DeviceCalendarHelper.queryDeviceCalendars(appCtx, recordUsage = false)
    val calendarsById = calendars.associateBy { it.id }
    val enabledIds = CalendarEngine.resolveActiveDeviceCalendarIds(
      availableCalendars = calendars,
      storedEnabledIds = repo.getEnabledDeviceCalendarIds(),
    )
    if (enabledIds.isEmpty()) return

    val projection = arrayOf(
      CalendarContract.CalendarAlerts.EVENT_ID,
      CalendarContract.CalendarAlerts.BEGIN,
      CalendarContract.CalendarAlerts.END,
      CalendarContract.CalendarAlerts.ALARM_TIME,
      CalendarContract.CalendarAlerts.MINUTES,
      CalendarContract.CalendarAlerts.TITLE,
      CalendarContract.CalendarAlerts.EVENT_LOCATION,
      CalendarContract.CalendarAlerts.ALL_DAY,
      CalendarContract.CalendarAlerts.CALENDAR_ID,
    )

    val selection: String
    val selectionArgs: Array<String>
    if (alarmTimeMillis != null && alarmTimeMillis > 0L) {
      selection = "${CalendarContract.CalendarAlerts.ALARM_TIME} = ?"
      selectionArgs = arrayOf(alarmTimeMillis.toString())
    } else {
      val now = System.currentTimeMillis()
      selection = "${CalendarContract.CalendarAlerts.ALARM_TIME} >= ? AND ${CalendarContract.CalendarAlerts.ALARM_TIME} <= ?"
      selectionArgs = arrayOf((now - 5 * 60_000L).toString(), (now + 60_000L).toString())
    }

    try {
      appCtx.contentResolver.query(
        CalendarContract.CalendarAlerts.CONTENT_URI,
        projection,
        selection,
        selectionArgs,
        null,
      )?.use { cursor ->
        val evIdIdx = cursor.getColumnIndex(CalendarContract.CalendarAlerts.EVENT_ID)
        val beginIdx = cursor.getColumnIndex(CalendarContract.CalendarAlerts.BEGIN)
        val endIdx = cursor.getColumnIndex(CalendarContract.CalendarAlerts.END)
        val alarmTimeIdx = cursor.getColumnIndex(CalendarContract.CalendarAlerts.ALARM_TIME)
        val minutesIdx = cursor.getColumnIndex(CalendarContract.CalendarAlerts.MINUTES)
        val titleIdx = cursor.getColumnIndex(CalendarContract.CalendarAlerts.TITLE)
        val locIdx = cursor.getColumnIndex(CalendarContract.CalendarAlerts.EVENT_LOCATION)
        val allDayIdx = cursor.getColumnIndex(CalendarContract.CalendarAlerts.ALL_DAY)
        val calIdIdx = cursor.getColumnIndex(CalendarContract.CalendarAlerts.CALENDAR_ID)

        while (cursor.moveToNext()) {
          if (evIdIdx < 0 || beginIdx < 0 || calIdIdx < 0) continue
          val calendarId = cursor.getLong(calIdIdx)
          if (calendarId !in enabledIds) continue

          val deviceEventId = cursor.getLong(evIdIdx)
          val beginMillis = cursor.getLong(beginIdx)
          val endMillis = if (endIdx >= 0 && !cursor.isNull(endIdx)) cursor.getLong(endIdx) else beginMillis + 3_600_000L
          val resolvedAlarmTime = if (alarmTimeIdx >= 0 && !cursor.isNull(alarmTimeIdx)) {
            cursor.getLong(alarmTimeIdx)
          } else {
            alarmTimeMillis ?: beginMillis
          }
          val minutesBefore = if (minutesIdx >= 0 && !cursor.isNull(minutesIdx)) {
            cursor.getInt(minutesIdx)
          } else {
            ((beginMillis - resolvedAlarmTime) / 60_000L).toInt().coerceAtLeast(0)
          }
          val title = if (titleIdx >= 0 && !cursor.isNull(titleIdx)) {
            cursor.getString(titleIdx).orEmpty().trim()
          } else {
            ""
          }
          val location = if (locIdx >= 0 && !cursor.isNull(locIdx)) {
            cursor.getString(locIdx).orEmpty().trim()
          } else {
            ""
          }
          val isAllDay = allDayIdx >= 0 && !cursor.isNull(allDayIdx) && cursor.getInt(allDayIdx) != 0

          val dedupKey = buildDedupKey(deviceEventId, beginMillis, resolvedAlarmTime)
          if (isAlreadyNotified(appCtx, dedupKey)) continue
          markAsNotified(appCtx, dedupKey)

          val alarm = ScheduledCalendarReminderAlarm(
            alarmKey = dedupKey,
            requestCode = dedupKey.hashCode(),
            eventId = "device_cal_${calendarId}_ev_${deviceEventId}_$beginMillis",
            deviceEventId = deviceEventId,
            calendarId = calendarId,
            title = title.ifBlank { "(No title)" },
            location = location,
            startMillis = beginMillis,
            endMillis = endMillis,
            isAllDay = isAllDay,
            reminderMinutesBefore = minutesBefore,
            triggerAtMillis = resolvedAlarmTime,
            calendarName = calendarsById[calendarId]?.displayName ?: "Device Calendar",
          )
          showEventNotification(appCtx, alarm, isSnoozed = false)
        }
      }
    } catch (_: Throwable) {
      // CalendarAlerts query may fail if permission was revoked or provider is unavailable
    }
  }

  fun extractAlarmFromIntent(intent: Intent): ScheduledCalendarReminderAlarm? {
    val alarmKey = intent.getStringExtra(EXTRA_ALARM_KEY)?.takeIf { it.isNotBlank() } ?: return null
    val eventId = intent.getStringExtra(EXTRA_EVENT_ID)?.takeIf { it.isNotBlank() } ?: return null
    val deviceEventId = intent.getLongExtra(EXTRA_DEVICE_EVENT_ID, -1L)
    if (deviceEventId <= 0L) return null
    val calendarId = intent.getLongExtra(EXTRA_CALENDAR_ID, -1L)
    val startMillis = intent.getLongExtra(EXTRA_EVENT_START_MILLIS, -1L)
    if (startMillis <= 0L) return null
    val endMillis = intent.getLongExtra(EXTRA_EVENT_END_MILLIS, startMillis + 3_600_000L)
    return ScheduledCalendarReminderAlarm(
      alarmKey = alarmKey,
      requestCode = alarmKey.hashCode(),
      eventId = eventId,
      deviceEventId = deviceEventId,
      calendarId = calendarId,
      title = intent.getStringExtra(EXTRA_EVENT_TITLE).orEmpty().ifBlank { "(No title)" },
      location = intent.getStringExtra(EXTRA_EVENT_LOCATION).orEmpty(),
      startMillis = startMillis,
      endMillis = endMillis,
      isAllDay = intent.getBooleanExtra(EXTRA_EVENT_ALL_DAY, false),
      reminderMinutesBefore = intent.getIntExtra(EXTRA_REMINDER_MINUTES, 0),
      triggerAtMillis = intent.getLongExtra(EXTRA_TRIGGER_AT_MILLIS, startMillis),
      calendarName = intent.getStringExtra(EXTRA_CALENDAR_NAME).orEmpty().ifBlank { "Calendar" },
    )
  }
}

/**
 * Internal BroadcastReceiver (`exported="false"`) that fires Toolbox-scheduled calendar event
 * reminder alarms, handles the notification "Snooze 10 min" action, and resyncs alarms & widgets
 * on device boot, time/timezone changes, or app updates.
 */
class CalendarAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return

    when (action) {
      Intent.ACTION_BOOT_COMPLETED,
      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_TIMEZONE_CHANGED,
      Intent.ACTION_MY_PACKAGE_REPLACED,
      -> {
        CalendarNotificationHelper.syncEventAlarms(context)
        CalendarWidgets.updateAllWidgets(context)
        if (action == Intent.ACTION_BOOT_COMPLETED) {
          NavigationPreferencesBridge.activeRepository?.recordPermissionUsage(
            AppPermission.RECEIVE_BOOT_COMPLETED,
            Tool.CALENDAR,
          )
        }
      }

      CalendarNotificationHelper.ACTION_CALENDAR_EVENT_ALARM -> {
        CalendarNotificationHelper.handleScheduledAlarmBroadcast(context, intent)
      }

      CalendarNotificationHelper.ACTION_CALENDAR_NOTIFICATION_SNOOZE -> {
        val notificationId = intent.getIntExtra(CalendarNotificationHelper.EXTRA_NOTIFICATION_ID, 0)
        if (notificationId != 0) {
          runCatching { NotificationManagerCompat.from(context).cancel(notificationId) }
        }
        val alarm = CalendarNotificationHelper.extractAlarmFromIntent(intent) ?: return
        CalendarNotificationHelper.scheduleSnoozeAlarm(context, alarm)
      }
    }
  }
}

/**
 * Exported BroadcastReceiver that listens for Android's system
 * [CalendarContract.ACTION_EVENT_REMINDER] broadcasts (`content://com.android.calendar/<alarmTime>`)
 * so Toolbox can post calendar event notifications as a Calendar client when enabled by the user.
 */
class CalendarProviderReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    if (intent?.action != CalendarContract.ACTION_EVENT_REMINDER) return
    val alarmTimeMillis = intent.data?.lastPathSegment?.toLongOrNull()
    CalendarNotificationHelper.handleProviderEventReminder(context, alarmTimeMillis)
  }
}
