package com.example.toolbox.ui.tools

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.toolbox.ui.theme.Button
import com.example.toolbox.ui.theme.CircleShape
import com.example.toolbox.ui.theme.TextButton
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Frequency units supported by the shared Google Calendar-inspired Custom Recurrence scheduler.
 */
enum class CustomRecurrenceFrequency(
  val singularLabel: String,
  val pluralLabel: String,
  val shortSingular: String,
  val shortPlural: String,
) {
  MINUTE("minute", "minutes", "min", "mins"),
  HOUR("hour", "hours", "hr", "hrs"),
  DAY("day", "days", "day", "days"),
  WEEK("week", "weeks", "wk", "wks"),
  MONTH("month", "months", "mo", "mos"),
  YEAR("year", "years", "yr", "yrs"),
  ;

  fun labelForInterval(interval: Int): String =
    if (interval == 1) singularLabel else pluralLabel

  fun shortLabelForInterval(interval: Int): String =
    if (interval == 1) shortSingular else shortPlural

  companion object {
    val CALENDAR_UNITS: List<CustomRecurrenceFrequency> = listOf(DAY, WEEK, MONTH, YEAR)
    val TODO_UNITS: List<CustomRecurrenceFrequency> = listOf(MINUTE, HOUR, DAY, WEEK, MONTH, YEAR)

    fun fromNameOrDefault(
      name: String?,
      default: CustomRecurrenceFrequency = WEEK,
    ): CustomRecurrenceFrequency {
      if (name.isNullOrBlank()) return default
      return entries.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) } ?: default
    }
  }
}

/**
 * Monthly recurrence pattern when [CustomRecurrenceFrequency.MONTH] is selected.
 */
enum class CustomRecurrenceMonthlyMode {
  DAY_OF_MONTH,
  NTH_WEEKDAY,
  ;

  companion object {
    fun fromNameOrDefault(name: String?): CustomRecurrenceMonthlyMode {
      if (name.isNullOrBlank()) return DAY_OF_MONTH
      return entries.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) } ?: DAY_OF_MONTH
    }
  }
}

/**
 * Termination mode for a custom recurrence schedule ("Ends: Never / On <date> / After <N> occurrences").
 */
enum class RecurrenceEndMode {
  NEVER,
  ON_DATE,
  AFTER_OCCURRENCES,
  ;

  companion object {
    fun fromNameOrDefault(name: String?): RecurrenceEndMode {
      if (name.isNullOrBlank()) return NEVER
      return entries.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) } ?: NEVER
    }
  }
}

/**
 * Immutable custom recurrence configuration shared between Calendar and To Do.
 *
 * - [interval]: Repeat step (`>= 1`, e.g. every `1` week, every `2` weeks, every `3` days).
 * - [frequency]: Repeat unit (`MINUTE`, `HOUR`, `DAY`, `WEEK`, `MONTH`, `YEAR`).
 * - [daysOfWeek]: Selected `Calendar.SUNDAY` (`1`) .. `Calendar.SATURDAY` (`7`) constants when [frequency] == [CustomRecurrenceFrequency.WEEK].
 * - [monthlyMode]: Same day of month vs. Nth/last weekday of month when [frequency] == [CustomRecurrenceFrequency.MONTH].
 * - [monthlyOrdinal]: `1..5` for 1st..5th weekday of month, or `-1` for last weekday of month.
 * - [monthlyDayOfWeek]: `Calendar.SUNDAY..Calendar.SATURDAY` when [monthlyMode] == [CustomRecurrenceMonthlyMode.NTH_WEEKDAY].
 * - [endMode]: `NEVER`, `ON_DATE` ([endDateKey]), or `AFTER_OCCURRENCES` ([maxOccurrences]).
 */
@Immutable
data class CustomRecurrenceRule(
  val interval: Int = 1,
  val frequency: CustomRecurrenceFrequency = CustomRecurrenceFrequency.WEEK,
  val daysOfWeek: Set<Int> = emptySet(),
  val monthlyMode: CustomRecurrenceMonthlyMode = CustomRecurrenceMonthlyMode.DAY_OF_MONTH,
  val monthlyOrdinal: Int? = null,
  val monthlyDayOfWeek: Int? = null,
  val endMode: RecurrenceEndMode = RecurrenceEndMode.NEVER,
  val endDateKey: String? = null,
  val maxOccurrences: Int? = null,
  val monthlyDayOfMonth: Int? = null,
) {
  val safeInterval: Int
    get() = interval.coerceIn(1, 999)

  val normalizedDaysOfWeek: List<Int>
    get() = daysOfWeek.filter { it in Calendar.SUNDAY..Calendar.SATURDAY }.distinct().sorted()

  val endDay: CalendarDay?
    get() = if (endMode == RecurrenceEndMode.ON_DATE) {
      CalendarDay.fromDateKeyOrNull(endDateKey)
    } else {
      null
    }

  val safeMaxOccurrences: Int?
    get() = if (endMode == RecurrenceEndMode.AFTER_OCCURRENCES) {
      (maxOccurrences ?: 1).coerceIn(1, 999)
    } else {
      null
    }

  fun formatLabel(anchorDay: CalendarDay? = null): String {
    val step = safeInterval
    val base = when (frequency) {
      CustomRecurrenceFrequency.MINUTE ->
        if (step == 1) "Every minute" else "Every $step minutes"
      CustomRecurrenceFrequency.HOUR ->
        if (step == 1) "Hourly" else "Every $step hours"
      CustomRecurrenceFrequency.DAY ->
        if (step == 1) "Every day" else "Every $step days"
      CustomRecurrenceFrequency.WEEK -> {
        val activeDays = normalizedDaysOfWeek.ifEmpty {
          listOfNotNull(anchorDay?.dayOfWeek)
        }
        val isWeekdays = activeDays == CustomRecurrenceEngine.WEEKDAY_DAYS_LIST
        val isEveryDay = activeDays.size == 7
        when {
          step == 1 && isWeekdays -> "Every weekday (Mon–Fri)"
          step == 1 && isEveryDay -> "Every day"
          activeDays.isEmpty() -> if (step == 1) "Every week" else "Every $step weeks"
          else -> {
            val dayNames = activeDays.joinToString(", ") { CustomRecurrenceEngine.dayOfWeekShortName(it) }
            val prefix = if (step == 1) "Every week" else "Every $step weeks"
            "$prefix on $dayNames"
          }
        }
      }
      CustomRecurrenceFrequency.MONTH -> {
        val prefix = if (step == 1) "Every month" else "Every $step months"
        when (monthlyMode) {
          CustomRecurrenceMonthlyMode.NTH_WEEKDAY -> {
            val ord = monthlyOrdinal ?: anchorDay?.let { CustomRecurrenceEngine.weekdayOrdinalInMonth(it) } ?: 1
            val dow = monthlyDayOfWeek ?: anchorDay?.dayOfWeek ?: Calendar.MONDAY
            "$prefix on the ${CustomRecurrenceEngine.ordinalWord(ord)} ${CustomRecurrenceEngine.dayOfWeekFullName(dow)}"
          }
          CustomRecurrenceMonthlyMode.DAY_OF_MONTH -> {
            when {
              monthlyDayOfMonth == -1 -> "$prefix on the last day"
              monthlyDayOfMonth != null && monthlyDayOfMonth > 0 -> "$prefix on day $monthlyDayOfMonth"
              anchorDay != null -> "$prefix on day ${anchorDay.dayOfMonth}"
              else -> prefix
            }
          }
        }
      }
      CustomRecurrenceFrequency.YEAR ->
        if (step == 1) "Every year" else "Every $step years"
    }

    val endSuffix = formatEndSuffix()
    return if (endSuffix.isEmpty()) base else "$base; $endSuffix"
  }

  fun formatShortLabel(anchorDay: CalendarDay? = null): String {
    val step = safeInterval
    val base = when (frequency) {
      CustomRecurrenceFrequency.MINUTE ->
        if (step == 1) "Every 1 min" else "Every $step mins"
      CustomRecurrenceFrequency.HOUR ->
        if (step == 1) "Hourly" else "Every $step hrs"
      CustomRecurrenceFrequency.DAY ->
        if (step == 1) "Daily" else "Every $step days"
      CustomRecurrenceFrequency.WEEK -> {
        val activeDays = normalizedDaysOfWeek
        val isWeekdays = activeDays == CustomRecurrenceEngine.WEEKDAY_DAYS_LIST
        when {
          step == 1 && isWeekdays -> "Weekdays"
          activeDays.isEmpty() || (activeDays.size == 1 && anchorDay != null && activeDays.first() == anchorDay.dayOfWeek) ->
            if (step == 1) "Weekly" else "Every $step wks"
          else -> {
            val dayNames = activeDays.joinToString(", ") { CustomRecurrenceEngine.dayOfWeekShortName(it) }
            if (step == 1) "Weekly ($dayNames)" else "Every $step wks ($dayNames)"
          }
        }
      }
      CustomRecurrenceFrequency.MONTH -> {
        val prefix = if (step == 1) "Monthly" else "Every $step mos"
        if (monthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY) {
          val ord = monthlyOrdinal ?: anchorDay?.let { CustomRecurrenceEngine.weekdayOrdinalInMonth(it) } ?: 1
          val dow = monthlyDayOfWeek ?: anchorDay?.dayOfWeek ?: Calendar.MONDAY
          "$prefix (${CustomRecurrenceEngine.ordinalShort(ord)} ${CustomRecurrenceEngine.dayOfWeekShortName(dow)})"
        } else {
          prefix
        }
      }
      CustomRecurrenceFrequency.YEAR ->
        if (step == 1) "Yearly" else "Every $step yrs"
    }

    return when (endMode) {
      RecurrenceEndMode.NEVER -> base
      RecurrenceEndMode.ON_DATE -> {
        val d = endDay
        if (d != null) "$base • until ${d.monthShortName} ${d.dayOfMonth}" else base
      }
      RecurrenceEndMode.AFTER_OCCURRENCES -> {
        val count = safeMaxOccurrences ?: 1
        "$base • ${count}×"
      }
    }
  }

  private fun formatEndSuffix(): String {
    return when (endMode) {
      RecurrenceEndMode.NEVER -> ""
      RecurrenceEndMode.ON_DATE -> {
        val d = endDay ?: return ""
        "until ${d.monthShortName} ${d.dayOfMonth}, ${d.year}"
      }
      RecurrenceEndMode.AFTER_OCCURRENCES -> {
        val count = safeMaxOccurrences ?: 1
        if (count == 1) "1 occurrence" else "$count occurrences"
      }
    }
  }

  fun toJson(): JSONObject = JSONObject().apply {
    put("interval", safeInterval)
    put("frequency", frequency.name)
    if (normalizedDaysOfWeek.isNotEmpty()) {
      val arr = JSONArray()
      normalizedDaysOfWeek.forEach { arr.put(it) }
      put("daysOfWeek", arr)
    }
    put("monthlyMode", monthlyMode.name)
    if (monthlyOrdinal != null) {
      put("monthlyOrdinal", monthlyOrdinal)
    }
    if (monthlyDayOfWeek != null) {
      put("monthlyDayOfWeek", monthlyDayOfWeek)
    }
    if (monthlyDayOfMonth != null) {
      put("monthlyDayOfMonth", monthlyDayOfMonth)
    }
    put("endMode", endMode.name)
    if (!endDateKey.isNullOrBlank()) {
      put("endDateKey", endDateKey)
    }
    if (maxOccurrences != null) {
      put("maxOccurrences", maxOccurrences.coerceAtLeast(1))
    }
  }

  companion object {
    fun fromJson(json: JSONObject?): CustomRecurrenceRule? {
      if (json == null) return null
      val interval = json.optInt("interval", 1).coerceIn(1, 999)
      val frequency = CustomRecurrenceFrequency.fromNameOrDefault(json.optString("frequency", ""))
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
      val monthlyDayOfMonth = if (json.has("monthlyDayOfMonth") && !json.isNull("monthlyDayOfMonth")) {
        json.optInt("monthlyDayOfMonth").takeIf { it in -31..31 && it != 0 }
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
        json.optInt("maxOccurrences", 1).coerceIn(1, 999)
      } else {
        null
      }
      return CustomRecurrenceRule(
        interval = interval,
        frequency = frequency,
        daysOfWeek = days,
        monthlyMode = monthlyMode,
        monthlyOrdinal = monthlyOrdinal,
        monthlyDayOfWeek = monthlyDayOfWeek,
        endMode = endMode,
        endDateKey = endDateKey,
        maxOccurrences = maxOccurrences,
        monthlyDayOfMonth = monthlyDayOfMonth,
      )
    }

    fun defaultForDay(anchorDay: CalendarDay): CustomRecurrenceRule {
      return CustomRecurrenceRule(
        interval = 1,
        frequency = CustomRecurrenceFrequency.WEEK,
        daysOfWeek = setOf(anchorDay.dayOfWeek),
        endMode = RecurrenceEndMode.NEVER,
      )
    }

    fun fromCalendarPreset(
      preset: CalendarRecurrence,
      anchorDay: CalendarDay,
    ): CustomRecurrenceRule {
      return when (preset) {
        CalendarRecurrence.NONE -> defaultForDay(anchorDay)
        CalendarRecurrence.DAILY -> CustomRecurrenceRule(
          interval = 1,
          frequency = CustomRecurrenceFrequency.DAY,
        )
        CalendarRecurrence.WEEKLY -> CustomRecurrenceRule(
          interval = 1,
          frequency = CustomRecurrenceFrequency.WEEK,
          daysOfWeek = setOf(anchorDay.dayOfWeek),
        )
        CalendarRecurrence.BIWEEKLY -> CustomRecurrenceRule(
          interval = 2,
          frequency = CustomRecurrenceFrequency.WEEK,
          daysOfWeek = setOf(anchorDay.dayOfWeek),
        )
        CalendarRecurrence.WEEKDAYS -> CustomRecurrenceRule(
          interval = 1,
          frequency = CustomRecurrenceFrequency.WEEK,
          daysOfWeek = CustomRecurrenceEngine.WEEKDAY_DAYS_SET,
        )
        CalendarRecurrence.MONTHLY -> CustomRecurrenceRule(
          interval = 1,
          frequency = CustomRecurrenceFrequency.MONTH,
          monthlyMode = CustomRecurrenceMonthlyMode.DAY_OF_MONTH,
        )
        CalendarRecurrence.YEARLY -> CustomRecurrenceRule(
          interval = 1,
          frequency = CustomRecurrenceFrequency.YEAR,
        )
      }
    }
  }
}

/**
 * Pure calculation, formatting, and RFC 5545 `RRULE` engine for [CustomRecurrenceRule].
 */
object CustomRecurrenceEngine {

  val ALL_WEEK_DAYS_IN_ORDER: List<Int> = listOf(
    Calendar.SUNDAY,
    Calendar.MONDAY,
    Calendar.TUESDAY,
    Calendar.WEDNESDAY,
    Calendar.THURSDAY,
    Calendar.FRIDAY,
    Calendar.SATURDAY,
  )

  val WEEKDAY_DAYS_LIST: List<Int> = listOf(
    Calendar.MONDAY,
    Calendar.TUESDAY,
    Calendar.WEDNESDAY,
    Calendar.THURSDAY,
    Calendar.FRIDAY,
  )

  val WEEKDAY_DAYS_SET: Set<Int> = WEEKDAY_DAYS_LIST.toSet()

  fun dayOfWeekSingleLetter(dayOfWeek: Int): String = when (dayOfWeek) {
    Calendar.SUNDAY -> "S"
    Calendar.MONDAY -> "M"
    Calendar.TUESDAY -> "T"
    Calendar.WEDNESDAY -> "W"
    Calendar.THURSDAY -> "T"
    Calendar.FRIDAY -> "F"
    Calendar.SATURDAY -> "S"
    else -> "D"
  }

  fun dayOfWeekShortName(dayOfWeek: Int): String = when (dayOfWeek) {
    Calendar.SUNDAY -> "Sun"
    Calendar.MONDAY -> "Mon"
    Calendar.TUESDAY -> "Tue"
    Calendar.WEDNESDAY -> "Wed"
    Calendar.THURSDAY -> "Thu"
    Calendar.FRIDAY -> "Fri"
    Calendar.SATURDAY -> "Sat"
    else -> "Day"
  }

  fun dayOfWeekFullName(dayOfWeek: Int): String = when (dayOfWeek) {
    Calendar.SUNDAY -> "Sunday"
    Calendar.MONDAY -> "Monday"
    Calendar.TUESDAY -> "Tuesday"
    Calendar.WEDNESDAY -> "Wednesday"
    Calendar.THURSDAY -> "Thursday"
    Calendar.FRIDAY -> "Friday"
    Calendar.SATURDAY -> "Saturday"
    else -> "Day"
  }

  fun dayOfWeekToRruleCode(dayOfWeek: Int): String = when (dayOfWeek) {
    Calendar.SUNDAY -> "SU"
    Calendar.MONDAY -> "MO"
    Calendar.TUESDAY -> "TU"
    Calendar.WEDNESDAY -> "WE"
    Calendar.THURSDAY -> "TH"
    Calendar.FRIDAY -> "FR"
    Calendar.SATURDAY -> "SA"
    else -> "MO"
  }

  fun rruleCodeToDayOfWeek(code: String): Int? = when (code.trim().uppercase(Locale.ROOT)) {
    "SU" -> Calendar.SUNDAY
    "MO" -> Calendar.MONDAY
    "TU" -> Calendar.TUESDAY
    "WE" -> Calendar.WEDNESDAY
    "TH" -> Calendar.THURSDAY
    "FR" -> Calendar.FRIDAY
    "SA" -> Calendar.SATURDAY
    else -> null
  }

  /**
   * Returns 1-based weekday ordinal within [day]'s month (`1` = 1st, `2` = 2nd, `3` = 3rd, `4` = 4th, `5` = 5th).
   */
  fun weekdayOrdinalInMonth(day: CalendarDay): Int =
    ((day.dayOfMonth - 1) / 7) + 1

  fun isLastWeekdayOfMonth(day: CalendarDay): Boolean {
    val maxDay = CalendarEngine.daysInMonth(day.year, day.month)
    return day.dayOfMonth + 7 > maxDay
  }

  fun ordinalWord(ordinal: Int): String = when (ordinal) {
    -1 -> "last"
    1 -> "first"
    2 -> "second"
    3 -> "third"
    4 -> "fourth"
    5 -> "fifth"
    else -> "${ordinal}th"
  }

  fun ordinalShort(ordinal: Int): String = when (ordinal) {
    -1 -> "last"
    1 -> "1st"
    2 -> "2nd"
    3 -> "3rd"
    4 -> "4th"
    5 -> "5th"
    else -> "${ordinal}th"
  }

  fun formatEndDateButtonText(day: CalendarDay): String =
    "${day.monthShortName} ${day.dayOfMonth}, ${day.year}"

  /**
   * Finds the first [CalendarDay] on or after [anchorDay] that satisfies [rule]'s weekday/monthly pattern
   * (ignoring `ON_DATE` / `AFTER_OCCURRENCES` caps).
   */
  fun firstMatchingDayOnOrAfter(
    anchorDay: CalendarDay,
    rule: CustomRecurrenceRule,
  ): CalendarDay {
    return when (rule.frequency) {
      CustomRecurrenceFrequency.MINUTE,
      CustomRecurrenceFrequency.HOUR,
      CustomRecurrenceFrequency.DAY,
      CustomRecurrenceFrequency.YEAR,
      -> anchorDay
      CustomRecurrenceFrequency.WEEK -> {
        val activeDays = rule.normalizedDaysOfWeek.ifEmpty { listOf(anchorDay.dayOfWeek) }
        if (anchorDay.dayOfWeek in activeDays) {
          anchorDay
        } else {
          (1..7).map { anchorDay.plusDays(it) }.first { it.dayOfWeek in activeDays }
        }
      }
      CustomRecurrenceFrequency.MONTH -> {
        if (rule.monthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY) {
          val ord = rule.monthlyOrdinal ?: weekdayOrdinalInMonth(anchorDay)
          val dow = rule.monthlyDayOfWeek ?: anchorDay.dayOfWeek
          val inAnchorMonth = resolveMonthlyWeekdayDay(anchorDay.year, anchorDay.month, dow, ord)
          if (inAnchorMonth != null && inAnchorMonth >= anchorDay.dayOfMonth) {
            CalendarDay(anchorDay.year, anchorDay.month, inAnchorMonth)
          } else {
            var probe = CalendarDay(anchorDay.year, anchorDay.month, 1).plusMonths(rule.safeInterval)
            repeat(12) {
              val d = resolveMonthlyWeekdayDay(probe.year, probe.month, dow, ord)
              if (d != null) return CalendarDay(probe.year, probe.month, d)
              probe = CalendarDay(probe.year, probe.month, 1).plusMonths(rule.safeInterval)
            }
            anchorDay
          }
        } else if (rule.monthlyDayOfMonth != null) {
          val inAnchorMonth = resolveMonthlyDayOfMonth(
            anchorDay.year,
            anchorDay.month,
            anchorDay.dayOfMonth,
            rule.monthlyDayOfMonth,
          )
          if (inAnchorMonth != null && inAnchorMonth >= anchorDay.dayOfMonth) {
            CalendarDay(anchorDay.year, anchorDay.month, inAnchorMonth)
          } else {
            var probe = CalendarDay(anchorDay.year, anchorDay.month, 1).plusMonths(rule.safeInterval)
            repeat(48) {
              val d = resolveMonthlyDayOfMonth(
                probe.year,
                probe.month,
                anchorDay.dayOfMonth,
                rule.monthlyDayOfMonth,
              )
              if (d != null) return CalendarDay(probe.year, probe.month, d)
              probe = CalendarDay(probe.year, probe.month, 1).plusMonths(rule.safeInterval)
            }
            anchorDay
          }
        } else {
          anchorDay
        }
      }
    }
  }

  fun resolveMonthlyDayOfMonth(
    year: Int,
    month: Int,
    fallbackDayOfMonth: Int,
    monthlyDayOfMonth: Int? = null,
  ): Int? {
    val maxDay = CalendarEngine.daysInMonth(year, month)
    val raw = monthlyDayOfMonth ?: fallbackDayOfMonth
    return when {
      raw > 0 -> raw.takeIf { it in 1..maxDay }
      raw < 0 -> (maxDay + 1 + raw).takeIf { it in 1..maxDay }
      else -> null
    }
  }

  fun resolveMonthlyWeekdayDay(
    year: Int,
    month: Int,
    dayOfWeek: Int,
    ordinal: Int,
  ): Int? {
    return if (ordinal == -1) {
      CalendarEngine.lastDayOfWeekInMonth(year, month, dayOfWeek)
    } else {
      CalendarEngine.nthDayOfWeekInMonth(year, month, dayOfWeek, ordinal.coerceIn(1, 5))
    }
  }

  /**
   * Determines whether [candidateStartDay] is a valid occurrence start day for an event starting on
   * [eventStartDay] under [rule] (accounting for interval, weekday selection, monthly pattern,
   * `ON_DATE` end date, and `AFTER_OCCURRENCES` count limit).
   */
  fun matchesOccurrenceStartDay(
    eventStartDay: CalendarDay,
    candidateStartDay: CalendarDay,
    rule: CustomRecurrenceRule,
  ): Boolean {
    if (candidateStartDay < eventStartDay) return false
    val untilDay = rule.endDay
    if (untilDay != null && candidateStartDay > untilDay) return false

    val step = rule.safeInterval
    val maxCount = rule.safeMaxOccurrences

    return when (rule.frequency) {
      CustomRecurrenceFrequency.MINUTE,
      CustomRecurrenceFrequency.HOUR,
      CustomRecurrenceFrequency.DAY,
      -> {
        val diffDays = CalendarEngine.daysBetween(eventStartDay, candidateStartDay)
        if (diffDays < 0 || diffDays % step != 0) return false
        val occNumber = (diffDays / step) + 1
        maxCount == null || occNumber <= maxCount
      }

      CustomRecurrenceFrequency.WEEK -> {
        val activeDays = rule.normalizedDaysOfWeek.ifEmpty { listOf(eventStartDay.dayOfWeek) }
        if (candidateStartDay.dayOfWeek !in activeDays) return false

        val firstMatch = firstMatchingDayOnOrAfter(eventStartDay, rule)
        if (candidateStartDay < firstMatch) return false

        val firstWeekSunday = sundayOfWeek(firstMatch)
        val candWeekSunday = sundayOfWeek(candidateStartDay)
        val weeksDiff = CalendarEngine.daysBetween(firstWeekSunday, candWeekSunday) / 7
        if (weeksDiff < 0 || weeksDiff % step != 0) return false

        if (maxCount == null) return true

        val cycleIndex = weeksDiff / step
        val occNumber = if (cycleIndex == 0) {
          activeDays.count { dow ->
            val d = firstWeekSunday.plusDays(dow - Calendar.SUNDAY)
            d >= firstMatch && d <= candidateStartDay
          }
        } else {
          val firstCycleCount = activeDays.count { dow ->
            firstWeekSunday.plusDays(dow - Calendar.SUNDAY) >= firstMatch
          }
          val middleCyclesCount = (cycleIndex - 1) * activeDays.size
          val currentCycleCount = activeDays.count { dow -> dow <= candidateStartDay.dayOfWeek }
          firstCycleCount + middleCyclesCount + currentCycleCount
        }
        occNumber in 1..maxCount
      }

      CustomRecurrenceFrequency.MONTH -> {
        val firstMatch = firstMatchingDayOnOrAfter(eventStartDay, rule)
        if (candidateStartDay < firstMatch) return false

        val monthsDiff = (candidateStartDay.year - firstMatch.year) * 12 +
          (candidateStartDay.month - firstMatch.month)
        if (monthsDiff < 0 || monthsDiff % step != 0) return false

        val matchesMonthDay = when (rule.monthlyMode) {
          CustomRecurrenceMonthlyMode.DAY_OF_MONTH ->
            resolveMonthlyDayOfMonth(
              candidateStartDay.year,
              candidateStartDay.month,
              eventStartDay.dayOfMonth,
              rule.monthlyDayOfMonth,
            ) == candidateStartDay.dayOfMonth
          CustomRecurrenceMonthlyMode.NTH_WEEKDAY -> {
            val ord = rule.monthlyOrdinal ?: weekdayOrdinalInMonth(eventStartDay)
            val dow = rule.monthlyDayOfWeek ?: eventStartDay.dayOfWeek
            resolveMonthlyWeekdayDay(candidateStartDay.year, candidateStartDay.month, dow, ord) ==
              candidateStartDay.dayOfMonth
          }
        }
        if (!matchesMonthDay) return false
        if (maxCount == null) return true

        val cycleIndex = monthsDiff / step
        val effectiveDom = rule.monthlyDayOfMonth ?: eventStartDay.dayOfMonth
        val occNumber = when {
          rule.monthlyMode == CustomRecurrenceMonthlyMode.DAY_OF_MONTH && effectiveDom in -28..28 && effectiveDom != 0 ->
            cycleIndex + 1
          rule.monthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY &&
            ((rule.monthlyOrdinal ?: weekdayOrdinalInMonth(eventStartDay)) in -1..4) ->
            cycleIndex + 1
          else -> {
            var validCount = 0
            for (c in 0..cycleIndex) {
              val totalMonths = (firstMatch.year * 12 + (firstMatch.month - 1)) + c * step
              val y = totalMonths / 12
              val m = totalMonths % 12 + 1
              val valid = if (rule.monthlyMode == CustomRecurrenceMonthlyMode.DAY_OF_MONTH) {
                resolveMonthlyDayOfMonth(y, m, eventStartDay.dayOfMonth, rule.monthlyDayOfMonth) != null
              } else {
                val ord = rule.monthlyOrdinal ?: weekdayOrdinalInMonth(eventStartDay)
                val dow = rule.monthlyDayOfWeek ?: eventStartDay.dayOfWeek
                resolveMonthlyWeekdayDay(y, m, dow, ord) != null
              }
              if (valid) {
                validCount++
                if (validCount > maxCount) break
              }
            }
            validCount
          }
        }
        occNumber in 1..maxCount
      }

      CustomRecurrenceFrequency.YEAR -> {
        val yearsDiff = candidateStartDay.year - eventStartDay.year
        if (yearsDiff < 0 || yearsDiff % step != 0) return false
        if (candidateStartDay.month != eventStartDay.month ||
          candidateStartDay.dayOfMonth != eventStartDay.dayOfMonth
        ) {
          return false
        }
        if (maxCount == null) return true

        val cycleIndex = yearsDiff / step
        val occNumber = if (eventStartDay.month == 2 && eventStartDay.dayOfMonth == 29) {
          var leapCount = 0
          for (c in 0..cycleIndex) {
            if (CalendarEngine.isLeapYear(eventStartDay.year + c * step)) {
              leapCount++
              if (leapCount > maxCount) break
            }
          }
          leapCount
        } else {
          cycleIndex + 1
        }
        occNumber in 1..maxCount
      }
    }
  }

  private fun sundayOfWeek(day: CalendarDay): CalendarDay {
    val offset = (day.dayOfWeek - Calendar.SUNDAY).coerceIn(0, 6)
    return day.plusDays(-offset)
  }

  /**
   * Serializes [rule] into a standard RFC 5545 `RRULE` string for `.ics` export and Android `CalendarContract`.
   */
  fun toRruleString(
    rule: CustomRecurrenceRule,
    startDay: CalendarDay,
  ): String {
    val parts = mutableListOf<String>()
    val freqStr = when (rule.frequency) {
      CustomRecurrenceFrequency.MINUTE -> "MINUTELY"
      CustomRecurrenceFrequency.HOUR -> "HOURLY"
      CustomRecurrenceFrequency.DAY -> "DAILY"
      CustomRecurrenceFrequency.WEEK -> "WEEKLY"
      CustomRecurrenceFrequency.MONTH -> "MONTHLY"
      CustomRecurrenceFrequency.YEAR -> "YEARLY"
    }
    parts.add("FREQ=$freqStr")

    if (rule.safeInterval > 1) {
      parts.add("INTERVAL=${rule.safeInterval}")
    }

    if (rule.frequency == CustomRecurrenceFrequency.WEEK) {
      val days = rule.normalizedDaysOfWeek.ifEmpty { listOf(startDay.dayOfWeek) }
      val codes = days.joinToString(",") { dayOfWeekToRruleCode(it) }
      parts.add("BYDAY=$codes")
    } else if (rule.frequency == CustomRecurrenceFrequency.MONTH) {
      if (rule.monthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY) {
        val ord = rule.monthlyOrdinal ?: weekdayOrdinalInMonth(startDay)
        val dow = rule.monthlyDayOfWeek ?: startDay.dayOfWeek
        parts.add("BYDAY=$ord${dayOfWeekToRruleCode(dow)}")
      } else {
        parts.add("BYMONTHDAY=${rule.monthlyDayOfMonth ?: startDay.dayOfMonth}")
      }
    }

    when (rule.endMode) {
      RecurrenceEndMode.NEVER -> Unit
      RecurrenceEndMode.ON_DATE -> {
        rule.endDay?.let { untilDay ->
          val utcEndStr = String.format(
            Locale.US,
            "%04d%02d%02dT235959Z",
            untilDay.year,
            untilDay.month,
            untilDay.dayOfMonth,
          )
          parts.add("UNTIL=$utcEndStr")
        }
      }
      RecurrenceEndMode.AFTER_OCCURRENCES -> {
        rule.safeMaxOccurrences?.let { count ->
          parts.add("COUNT=$count")
        }
      }
    }
    return parts.joinToString(";")
  }

  /**
   * Parses an RFC 5545 `RRULE` string into either a built-in [CalendarRecurrence] preset (when exact)
   * or a rich [CustomRecurrenceRule] preserving intervals, weekdays, monthly rules, `UNTIL`, and `COUNT`.
   */
  fun parseRrule(
    rrule: String?,
    startDay: CalendarDay,
  ): Pair<CalendarRecurrence, CustomRecurrenceRule?> {
    if (rrule.isNullOrBlank()) return CalendarRecurrence.NONE to null
    val tokens = rrule.trim().removePrefix("RRULE:").split(';')
      .mapNotNull { part ->
        val idx = part.indexOf('=')
        if (idx <= 0) null else part.substring(0, idx).trim().uppercase(Locale.ROOT) to part.substring(idx + 1).trim()
      }
      .toMap()

    val freqRaw = tokens["FREQ"]?.uppercase(Locale.ROOT) ?: return CalendarRecurrence.NONE to null
    val frequency = when (freqRaw) {
      "MINUTELY" -> CustomRecurrenceFrequency.MINUTE
      "HOURLY" -> CustomRecurrenceFrequency.HOUR
      "DAILY" -> CustomRecurrenceFrequency.DAY
      "WEEKLY" -> CustomRecurrenceFrequency.WEEK
      "MONTHLY" -> CustomRecurrenceFrequency.MONTH
      "YEARLY" -> CustomRecurrenceFrequency.YEAR
      else -> return CalendarRecurrence.NONE to null
    }
    val interval = tokens["INTERVAL"]?.toIntOrNull()?.coerceIn(1, 999) ?: 1
    val count = tokens["COUNT"]?.toIntOrNull()?.coerceIn(1, 999)
    val untilRaw = tokens["UNTIL"]
    val untilDay = parseRruleUntilDay(untilRaw)
    val byDayRaw = tokens["BYDAY"]
    val byMonthDay = tokens["BYMONTHDAY"]
      ?.substringBefore(',')
      ?.trim()
      ?.removePrefix("+")
      ?.toIntOrNull()
      ?.takeIf { it in -31..31 && it != 0 }

    val endMode = when {
      count != null -> RecurrenceEndMode.AFTER_OCCURRENCES
      untilDay != null -> RecurrenceEndMode.ON_DATE
      else -> RecurrenceEndMode.NEVER
    }

    var daysOfWeek = emptySet<Int>()
    var monthlyMode = CustomRecurrenceMonthlyMode.DAY_OF_MONTH
    var monthlyOrdinal: Int? = null
    var monthlyDow: Int? = null

    if (!byDayRaw.isNullOrBlank()) {
      if (frequency == CustomRecurrenceFrequency.WEEK) {
        daysOfWeek = byDayRaw.split(',')
          .mapNotNull { token -> rruleCodeToDayOfWeek(token.takeLast(2)) }
          .toSet()
      } else if (frequency == CustomRecurrenceFrequency.MONTH) {
        val firstToken = byDayRaw.substringBefore(',').trim()
        val dowCode = firstToken.takeLast(2)
        val ordPrefix = firstToken.dropLast(2).trim().removePrefix("+")
        val parsedDow = rruleCodeToDayOfWeek(dowCode)
        val parsedOrd = ordPrefix.toIntOrNull()
        if (parsedDow != null && parsedOrd != null) {
          monthlyMode = CustomRecurrenceMonthlyMode.NTH_WEEKDAY
          monthlyOrdinal = parsedOrd
          monthlyDow = parsedDow
        }
      }
    }

    // Check if this RRULE cleanly matches one of the 6 standard CalendarRecurrence presets
    if (endMode == RecurrenceEndMode.NEVER) {
      when {
        frequency == CustomRecurrenceFrequency.DAY && interval == 1 ->
          return CalendarRecurrence.DAILY to null
        frequency == CustomRecurrenceFrequency.WEEK && interval == 1 &&
          daysOfWeek == WEEKDAY_DAYS_SET ->
          return CalendarRecurrence.WEEKDAYS to null
        frequency == CustomRecurrenceFrequency.WEEK && interval == 1 &&
          (daysOfWeek.isEmpty() || daysOfWeek == setOf(startDay.dayOfWeek)) ->
          return CalendarRecurrence.WEEKLY to null
        frequency == CustomRecurrenceFrequency.WEEK && interval == 2 &&
          (daysOfWeek.isEmpty() || daysOfWeek == setOf(startDay.dayOfWeek)) ->
          return CalendarRecurrence.BIWEEKLY to null
        frequency == CustomRecurrenceFrequency.MONTH && interval == 1 &&
          monthlyMode == CustomRecurrenceMonthlyMode.DAY_OF_MONTH &&
          (byMonthDay == null || byMonthDay == startDay.dayOfMonth) ->
          return CalendarRecurrence.MONTHLY to null
        frequency == CustomRecurrenceFrequency.YEAR && interval == 1 ->
          return CalendarRecurrence.YEARLY to null
      }
    }

    val resolvedMonthlyDayOfMonth = if (
      frequency == CustomRecurrenceFrequency.MONTH &&
      monthlyMode == CustomRecurrenceMonthlyMode.DAY_OF_MONTH &&
      byMonthDay != null &&
      byMonthDay != startDay.dayOfMonth
    ) {
      byMonthDay
    } else {
      null
    }

    val custom = CustomRecurrenceRule(
      interval = interval,
      frequency = frequency,
      daysOfWeek = if (frequency == CustomRecurrenceFrequency.WEEK) {
        daysOfWeek.ifEmpty { setOf(startDay.dayOfWeek) }
      } else {
        emptySet()
      },
      monthlyMode = monthlyMode,
      monthlyOrdinal = monthlyOrdinal,
      monthlyDayOfWeek = monthlyDow,
      endMode = endMode,
      endDateKey = untilDay?.dateKey,
      maxOccurrences = count,
      monthlyDayOfMonth = resolvedMonthlyDayOfMonth,
    )
    return CalendarRecurrence.NONE to custom
  }

  private fun parseRruleUntilDay(untilRaw: String?): CalendarDay? {
    if (untilRaw.isNullOrBlank()) return null
    val digits = untilRaw.trim().take(8)
    if (digits.length < 8 || !digits.all { it.isDigit() }) return null
    val y = digits.substring(0, 4).toIntOrNull() ?: return null
    val m = digits.substring(4, 6).toIntOrNull()?.takeIf { it in 1..12 } ?: return null
    val maxDay = CalendarEngine.daysInMonth(y, m)
    val d = digits.substring(6, 8).toIntOrNull()?.takeIf { it in 1..maxDay } ?: return null
    return CalendarDay(y, m, d)
  }
}

/**
 * Google Calendar-inspired "Custom recurrence" full-screen modal shared by both the **Calendar** and **To Do** tools.
 *
 * Features:
 * - Fixed `68.dp` top bar with plain `36.dp` `ArrowBack` button, `"Custom recurrence"` title, and `"Done"` button.
 * - **Repeats every**: numeric interval input (`1..999`) + singular/plural unit dropdown (`day`/`week`/`month`/`year`, plus `minute`/`hour` in To Do).
 * - **Repeats on** (when `week` is selected): 7 circular `S M T W T F S` weekday toggle badges.
 * - **Monthly mode** (when `month` is selected): same day-of-month vs. Nth/last weekday-of-month selector.
 * - **Ends**: radio group supporting **Never**, **On `<Date>`** (defaulting to +1 month with `DatePickerDialog`), and **After `<N>` occurrence(s)**.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomRecurrenceDialog(
  initialRule: CustomRecurrenceRule,
  anchorDay: CalendarDay,
  allowSubDailyUnits: Boolean = false,
  confirmButtonTestTag: String = "custom_recurrence_done_button",
  intervalInputTestTag: String = "custom_recurrence_interval_input",
  onDismiss: () -> Unit,
  onConfirm: (CustomRecurrenceRule) -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current

  val availableUnits = remember(allowSubDailyUnits) {
    if (allowSubDailyUnits) {
      CustomRecurrenceFrequency.TODO_UNITS
    } else {
      CustomRecurrenceFrequency.CALENDAR_UNITS
    }
  }

  val initialIntervalStr = remember(initialRule) { initialRule.safeInterval.toString() }
  var intervalField by remember(initialRule) {
    mutableStateOf(
      TextFieldValue(
        text = initialIntervalStr,
        selection = TextRange(initialIntervalStr.length),
      )
    )
  }
  var isIntervalFocused by remember { mutableStateOf(false) }

  var selectedFrequency by remember(initialRule, availableUnits) {
    mutableStateOf(
      if (initialRule.frequency in availableUnits) {
        initialRule.frequency
      } else {
        CustomRecurrenceFrequency.WEEK
      }
    )
  }
  var showUnitDropdown by remember { mutableStateOf(false) }

  var selectedDaysOfWeek by remember(initialRule, anchorDay) {
    mutableStateOf(
      initialRule.normalizedDaysOfWeek.toSet().ifEmpty { setOf(anchorDay.dayOfWeek) }
    )
  }

  var selectedMonthlyMode by remember(initialRule) {
    mutableStateOf(initialRule.monthlyMode)
  }
  val defaultOrdinal = remember(anchorDay) { CustomRecurrenceEngine.weekdayOrdinalInMonth(anchorDay) }
  val isLastInMonth = remember(anchorDay) { CustomRecurrenceEngine.isLastWeekdayOfMonth(anchorDay) }
  val resolvedMonthlyDayOfWeek = remember(initialRule, anchorDay) {
    initialRule.monthlyDayOfWeek ?: anchorDay.dayOfWeek
  }
  var selectedMonthlyOrdinal by remember(initialRule, defaultOrdinal) {
    mutableStateOf(initialRule.monthlyOrdinal ?: defaultOrdinal)
  }
  var showMonthlyDropdown by remember { mutableStateOf(false) }

  var selectedEndMode by remember(initialRule) {
    mutableStateOf(initialRule.endMode)
  }
  val defaultEndDay = remember(initialRule, anchorDay) {
    initialRule.endDay?.takeIf { it >= anchorDay } ?: anchorDay.plusMonths(1)
  }
  var endDay by remember(defaultEndDay) { mutableStateOf(defaultEndDay) }
  var showEndDatePicker by remember { mutableStateOf(false) }

  val initialOccurrencesStr = remember(initialRule) {
    (initialRule.maxOccurrences ?: 1).coerceIn(1, 999).toString()
  }
  var occurrencesField by remember(initialRule) {
    mutableStateOf(
      TextFieldValue(
        text = initialOccurrencesStr,
        selection = TextRange(initialOccurrencesStr.length),
      )
    )
  }
  var isOccurrencesFocused by remember { mutableStateOf(false) }

  val intervalFocusRequester = remember { FocusRequester() }
  val occurrencesFocusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    delay(80)
    runCatching { intervalFocusRequester.requestFocus() }
  }

  val parsedInterval = intervalField.text.trim().toIntOrNull()?.takeIf { it in 1..999 }
  val parsedOccurrences = occurrencesField.text.trim().toIntOrNull()?.takeIf { it in 1..999 }
  val isIntervalValid = parsedInterval != null
  val isOccurrencesValid = selectedEndMode != RecurrenceEndMode.AFTER_OCCURRENCES || parsedOccurrences != null
  val canConfirm = isIntervalValid && isOccurrencesValid

  fun buildResultRule(): CustomRecurrenceRule? {
    val step = parsedInterval ?: return null
    val occCount = if (selectedEndMode == RecurrenceEndMode.AFTER_OCCURRENCES) {
      parsedOccurrences ?: return null
    } else {
      null
    }
    return CustomRecurrenceRule(
      interval = step,
      frequency = selectedFrequency,
      daysOfWeek = if (selectedFrequency == CustomRecurrenceFrequency.WEEK) {
        selectedDaysOfWeek.ifEmpty { setOf(anchorDay.dayOfWeek) }
      } else {
        emptySet()
      },
      monthlyMode = if (selectedFrequency == CustomRecurrenceFrequency.MONTH) {
        selectedMonthlyMode
      } else {
        CustomRecurrenceMonthlyMode.DAY_OF_MONTH
      },
      monthlyOrdinal = if (
        selectedFrequency == CustomRecurrenceFrequency.MONTH &&
        selectedMonthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY
      ) {
        selectedMonthlyOrdinal
      } else {
        null
      },
      monthlyDayOfWeek = if (
        selectedFrequency == CustomRecurrenceFrequency.MONTH &&
        selectedMonthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY
      ) {
        resolvedMonthlyDayOfWeek
      } else {
        null
      },
      endMode = selectedEndMode,
      endDateKey = if (selectedEndMode == RecurrenceEndMode.ON_DATE) endDay.dateKey else null,
      maxOccurrences = occCount,
      monthlyDayOfMonth = if (
        selectedFrequency == CustomRecurrenceFrequency.MONTH &&
        selectedMonthlyMode == CustomRecurrenceMonthlyMode.DAY_OF_MONTH
      ) {
        initialRule.monthlyDayOfMonth
      } else {
        null
      },
    )
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = true,
    ),
  ) {
    BackHandler(onBack = onDismiss)

    Surface(
      modifier = Modifier
        .fillMaxSize()
        .testTag("custom_recurrence_dialog"),
      color = MaterialTheme.colorScheme.background,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding(),
      ) {
        // Fixed 68.dp Top Bar matching DESIGN_LANGUAGE.md & screenshot
        Surface(
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp,
          modifier = Modifier
            .fillMaxWidth()
            .height(68.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              IconButton(
                onClick = onDismiss,
                modifier = Modifier
                  .size(36.dp)
                  .testTag("custom_recurrence_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Back",
                  tint = MaterialTheme.colorScheme.onSurface,
                )
              }
              Text(
                text = "Custom recurrence",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            TextButton(
              onClick = {
                buildResultRule()?.let { rule ->
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  onConfirm(rule)
                }
              },
              enabled = canConfirm,
              shape = CircleShape,
              modifier = Modifier.testTag(confirmButtonTestTag),
            ) {
              Text(
                text = "Done",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (canConfirm) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                },
              )
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Scrollable Custom Recurrence Sections
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        ) {
          // Section 1: Repeats every
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp, vertical = 22.dp),
          ) {
            Text(
              text = "Repeats every",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              // Interval Numeric Box [ 1 ]
              val intervalBorderColor = when {
                !isIntervalValid -> MaterialTheme.colorScheme.error
                isIntervalFocused -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outline
              }
              Box(
                modifier = Modifier
                  .width(68.dp)
                  .height(50.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .border(
                    width = if (isIntervalFocused || !isIntervalValid) 1.5.dp else 1.dp,
                    color = intervalBorderColor,
                    shape = RoundedCornerShape(14.dp),
                  )
                  .clickable {
                    runCatching { intervalFocusRequester.requestFocus() }
                  },
                contentAlignment = Alignment.Center,
              ) {
                BasicTextField(
                  value = intervalField,
                  onValueChange = { next ->
                    val digitsOnly = next.text.filter { it.isDigit() }.take(3)
                    intervalField = next.copy(
                      text = digitsOnly,
                      selection = TextRange(digitsOnly.length.coerceAtMost(next.selection.end)),
                    )
                  },
                  singleLine = true,
                  textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                  ),
                  cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                  keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                  ),
                  keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() },
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .focusRequester(intervalFocusRequester)
                    .onFocusChanged { state -> isIntervalFocused = state.isFocused }
                    .testTag(intervalInputTestTag),
                )
              }

              // Unit Dropdown Box [ week ▼ ]
              Box {
                Surface(
                  onClick = { showUnitDropdown = true },
                  shape = RoundedCornerShape(14.dp),
                  color = Color.Transparent,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  modifier = Modifier
                    .height(50.dp)
                    .widthIn(min = 128.dp)
                    .testTag("custom_recurrence_unit_selector"),
                ) {
                  Row(
                    modifier = Modifier.padding(start = 18.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = selectedFrequency.labelForInterval(parsedInterval ?: 1),
                      style = MaterialTheme.typography.bodyLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                      imageVector = Icons.Default.ArrowDropDown,
                      contentDescription = "Select unit",
                      tint = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }

                DropdownMenu(
                  expanded = showUnitDropdown,
                  onDismissRequest = { showUnitDropdown = false },
                ) {
                  availableUnits.forEach { unitOption ->
                    val isSelected = selectedFrequency == unitOption
                    DropdownMenuItem(
                      text = {
                        Text(
                          text = unitOption.labelForInterval(parsedInterval ?: 1),
                          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                          color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                          } else {
                            MaterialTheme.colorScheme.onSurface
                          },
                        )
                      },
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedFrequency = unitOption
                        if (unitOption == CustomRecurrenceFrequency.WEEK && selectedDaysOfWeek.isEmpty()) {
                          selectedDaysOfWeek = setOf(anchorDay.dayOfWeek)
                        }
                        showUnitDropdown = false
                      },
                      modifier = Modifier.testTag(
                        "custom_recurrence_unit_${unitOption.name.lowercase(Locale.US)}"
                      ),
                    )
                  }
                }
              }
            }

            if (!isIntervalValid) {
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Enter an interval from 1 to 999",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

          // Section 2A: Repeats on (S M T W T F S) when WEEK is selected
          if (selectedFrequency == CustomRecurrenceFrequency.WEEK) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            ) {
              Text(
                text = "Repeats on",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Spacer(modifier = Modifier.height(16.dp))

              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                CustomRecurrenceEngine.ALL_WEEK_DAYS_IN_ORDER.forEach { dow ->
                  val isDaySelected = dow in selectedDaysOfWeek
                  val singleLetter = CustomRecurrenceEngine.dayOfWeekSingleLetter(dow)
                  val fullDayName = CustomRecurrenceEngine.dayOfWeekFullName(dow)
                  Box(
                    modifier = Modifier
                      .size(38.dp)
                      .clip(CircleShape)
                      .background(
                        color = if (isDaySelected) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          Color.Transparent
                        },
                        shape = CircleShape,
                      )
                      .then(
                        if (!isDaySelected) {
                          Modifier.border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline,
                            shape = CircleShape,
                          )
                        } else {
                          Modifier
                        }
                      )
                      .semantics { selected = isDaySelected }
                      .clickable(role = Role.Checkbox) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedDaysOfWeek = if (isDaySelected) {
                          if (selectedDaysOfWeek.size > 1) {
                            selectedDaysOfWeek - dow
                          } else {
                            // Never allow 0 selected weekdays; keep at least 1 active
                            selectedDaysOfWeek
                          }
                        } else {
                          selectedDaysOfWeek + dow
                        }
                      }
                      .testTag(
                        "custom_recurrence_day_${CustomRecurrenceEngine.dayOfWeekShortName(dow).lowercase(Locale.US)}"
                      ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = singleLetter,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = if (isDaySelected) FontWeight.SemiBold else FontWeight.Normal,
                      color = if (isDaySelected) {
                        MaterialTheme.colorScheme.onPrimary
                      } else {
                        MaterialTheme.colorScheme.onSurface
                      },
                    )
                  }
                }
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          }

          // Section 2B: Monthly mode selector when MONTH is selected
          if (selectedFrequency == CustomRecurrenceFrequency.MONTH) {
            val weekdayName = CustomRecurrenceEngine.dayOfWeekFullName(resolvedMonthlyDayOfWeek)
            val displayOrdinal = selectedMonthlyOrdinal.takeIf { it > 0 } ?: defaultOrdinal
            val nthLabel = "Monthly on the ${CustomRecurrenceEngine.ordinalWord(displayOrdinal)} $weekdayName"
            val lastLabel = "Monthly on the last $weekdayName"
            val dayOfMonthLabel = "Monthly on day ${initialRule.monthlyDayOfMonth?.takeIf { it > 0 } ?: anchorDay.dayOfMonth}"
            val activeMonthlyLabel = when {
              selectedMonthlyMode == CustomRecurrenceMonthlyMode.DAY_OF_MONTH -> dayOfMonthLabel
              selectedMonthlyOrdinal == -1 -> lastLabel
              else -> nthLabel
            }

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            ) {
              Box {
                Surface(
                  onClick = { showMonthlyDropdown = true },
                  shape = RoundedCornerShape(14.dp),
                  color = Color.Transparent,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  modifier = Modifier
                    .height(50.dp)
                    .testTag("custom_recurrence_monthly_mode_selector"),
                ) {
                  Row(
                    modifier = Modifier.padding(start = 16.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Text(
                      text = activeMonthlyLabel,
                      style = MaterialTheme.typography.bodyLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Icon(
                      imageVector = Icons.Default.ArrowDropDown,
                      contentDescription = "Select monthly repeat mode",
                      tint = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }

                DropdownMenu(
                  expanded = showMonthlyDropdown,
                  onDismissRequest = { showMonthlyDropdown = false },
                ) {
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = dayOfMonthLabel,
                        fontWeight = if (selectedMonthlyMode == CustomRecurrenceMonthlyMode.DAY_OF_MONTH) {
                          FontWeight.Bold
                        } else {
                          FontWeight.Normal
                        },
                      )
                    },
                    onClick = {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      selectedMonthlyMode = CustomRecurrenceMonthlyMode.DAY_OF_MONTH
                      showMonthlyDropdown = false
                    },
                    modifier = Modifier.testTag("custom_recurrence_monthly_day_of_month"),
                  )
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = nthLabel,
                        fontWeight = if (
                          selectedMonthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY &&
                          selectedMonthlyOrdinal != -1
                        ) {
                          FontWeight.Bold
                        } else {
                          FontWeight.Normal
                        },
                      )
                    },
                    onClick = {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      selectedMonthlyMode = CustomRecurrenceMonthlyMode.NTH_WEEKDAY
                      selectedMonthlyOrdinal = defaultOrdinal
                      showMonthlyDropdown = false
                    },
                    modifier = Modifier.testTag("custom_recurrence_monthly_nth_weekday"),
                  )
                  if (isLastInMonth && defaultOrdinal < 5) {
                    DropdownMenuItem(
                      text = {
                        Text(
                          text = lastLabel,
                          fontWeight = if (
                            selectedMonthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY &&
                            selectedMonthlyOrdinal == -1
                          ) {
                            FontWeight.Bold
                          } else {
                            FontWeight.Normal
                          },
                        )
                      },
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedMonthlyMode = CustomRecurrenceMonthlyMode.NTH_WEEKDAY
                        selectedMonthlyOrdinal = -1
                        showMonthlyDropdown = false
                      },
                      modifier = Modifier.testTag("custom_recurrence_monthly_last_weekday"),
                    )
                  }
                }
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          }

          // Section 3: Ends (Never / On <date> / After <N> occurrence(s))
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 22.dp, bottom = 28.dp),
          ) {
            Text(
              text = "Ends",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 24.dp),
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Option 1: Never
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clickable(role = Role.RadioButton) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  focusManager.clearFocus()
                  selectedEndMode = RecurrenceEndMode.NEVER
                }
                .padding(horizontal = 16.dp)
                .testTag("custom_recurrence_ends_never"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = selectedEndMode == RecurrenceEndMode.NEVER,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  focusManager.clearFocus()
                  selectedEndMode = RecurrenceEndMode.NEVER
                },
                colors = RadioButtonDefaults.colors(
                  selectedColor = MaterialTheme.colorScheme.primary,
                  unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Never",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            HorizontalDivider(
              modifier = Modifier.padding(start = 64.dp, end = 24.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )

            // Option 2: On [ Dec 28, 2026 ]
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 66.dp)
                .clickable(role = Role.RadioButton) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  focusManager.clearFocus()
                  selectedEndMode = RecurrenceEndMode.ON_DATE
                }
                .padding(horizontal = 16.dp)
                .testTag("custom_recurrence_ends_on"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = selectedEndMode == RecurrenceEndMode.ON_DATE,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  focusManager.clearFocus()
                  selectedEndMode = RecurrenceEndMode.ON_DATE
                },
                colors = RadioButtonDefaults.colors(
                  selectedColor = MaterialTheme.colorScheme.primary,
                  unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "On",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.width(14.dp))
              Surface(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  focusManager.clearFocus()
                  selectedEndMode = RecurrenceEndMode.ON_DATE
                  showEndDatePicker = true
                },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(
                  width = if (selectedEndMode == RecurrenceEndMode.ON_DATE) 1.5.dp else 1.dp,
                  color = if (selectedEndMode == RecurrenceEndMode.ON_DATE) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.outline
                  },
                ),
                modifier = Modifier
                  .height(48.dp)
                  .testTag("custom_recurrence_end_date_button"),
              ) {
                Box(
                  modifier = Modifier.padding(horizontal = 16.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = CustomRecurrenceEngine.formatEndDateButtonText(endDay),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }

            HorizontalDivider(
              modifier = Modifier.padding(start = 64.dp, end = 24.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )

            // Option 3: After [ 1 ] occurrence / occurrences
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 66.dp)
                .clickable(role = Role.RadioButton) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  selectedEndMode = RecurrenceEndMode.AFTER_OCCURRENCES
                  runCatching { occurrencesFocusRequester.requestFocus() }
                }
                .padding(horizontal = 16.dp)
                .testTag("custom_recurrence_ends_after"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = selectedEndMode == RecurrenceEndMode.AFTER_OCCURRENCES,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  selectedEndMode = RecurrenceEndMode.AFTER_OCCURRENCES
                  runCatching { occurrencesFocusRequester.requestFocus() }
                },
                colors = RadioButtonDefaults.colors(
                  selectedColor = MaterialTheme.colorScheme.primary,
                  unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "After",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.width(14.dp))

              val occBorderColor = when {
                !isOccurrencesValid -> MaterialTheme.colorScheme.error
                isOccurrencesFocused || selectedEndMode == RecurrenceEndMode.AFTER_OCCURRENCES ->
                  if (isOccurrencesFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                else -> MaterialTheme.colorScheme.outline
              }
              Box(
                modifier = Modifier
                  .width(64.dp)
                  .height(48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .border(
                    width = if (isOccurrencesFocused || !isOccurrencesValid) 1.5.dp else 1.dp,
                    color = occBorderColor,
                    shape = RoundedCornerShape(14.dp),
                  )
                  .clickable {
                    selectedEndMode = RecurrenceEndMode.AFTER_OCCURRENCES
                    runCatching { occurrencesFocusRequester.requestFocus() }
                  },
                contentAlignment = Alignment.Center,
              ) {
                BasicTextField(
                  value = occurrencesField,
                  onValueChange = { next ->
                    selectedEndMode = RecurrenceEndMode.AFTER_OCCURRENCES
                    val digitsOnly = next.text.filter { it.isDigit() }.take(3)
                    occurrencesField = next.copy(
                      text = digitsOnly,
                      selection = TextRange(digitsOnly.length.coerceAtMost(next.selection.end)),
                    )
                  },
                  singleLine = true,
                  textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                  ),
                  cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                  keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                  ),
                  keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() },
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .focusRequester(occurrencesFocusRequester)
                    .onFocusChanged { state ->
                      isOccurrencesFocused = state.isFocused
                      if (state.isFocused) {
                        selectedEndMode = RecurrenceEndMode.AFTER_OCCURRENCES
                      }
                    }
                    .testTag("custom_recurrence_occurrences_input"),
                )
              }

              Spacer(modifier = Modifier.width(14.dp))

              val occWord = if ((parsedOccurrences ?: 1) == 1) "occurrence" else "occurrences"
              Text(
                text = occWord,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("custom_recurrence_occurrences_label"),
              )
            }

            if (!isOccurrencesValid) {
              Text(
                text = "Enter an occurrence count from 1 to 999",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 64.dp, end = 24.dp, top = 4.dp),
              )
            }
          }
        }
      }
    }
  }

  if (showEndDatePicker) {
    val initialUtcMillis = remember(endDay) {
      Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(endDay.year, (endDay.month - 1).coerceIn(0, 11), endDay.dayOfMonth, 0, 0, 0)
      }.timeInMillis
    }
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = initialUtcMillis,
    )
    DatePickerDialog(
      onDismissRequest = { showEndDatePicker = false },
      shape = RoundedCornerShape(28.dp),
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { utcMillis ->
              val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = utcMillis
              }
              val picked = CalendarDay(
                year = utcCal.get(Calendar.YEAR),
                month = utcCal.get(Calendar.MONTH) + 1,
                dayOfMonth = utcCal.get(Calendar.DAY_OF_MONTH),
              )
              endDay = maxOf(anchorDay, picked)
            }
            showEndDatePicker = false
          },
          shape = CircleShape,
        ) {
          Text("OK")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showEndDatePicker = false },
          shape = CircleShape,
        ) {
          Text("Cancel")
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}

/**
 * Compact Material 3 modal dialog (`28.dp` rounded `AlertDialog`, `surfaceContainerHigh`, `tonalElevation = 6.dp`)
 * for configuring custom recurrence in the **To Do** tool while keeping **Calendar**'s full-screen
 * [CustomRecurrenceDialog] unchanged.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomRecurrenceModalDialog(
  initialRule: CustomRecurrenceRule,
  anchorDay: CalendarDay,
  taskTitle: String? = null,
  allowSubDailyUnits: Boolean = true,
  confirmButtonTestTag: String = "todo_custom_recurrence_confirm",
  intervalInputTestTag: String = "todo_custom_recurrence_interval_input",
  onDismiss: () -> Unit,
  onConfirm: (CustomRecurrenceRule) -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current

  val availableUnits = remember(allowSubDailyUnits) {
    if (allowSubDailyUnits) {
      CustomRecurrenceFrequency.TODO_UNITS
    } else {
      CustomRecurrenceFrequency.CALENDAR_UNITS
    }
  }

  val initialIntervalStr = remember(initialRule) { initialRule.safeInterval.toString() }
  var intervalField by remember(initialRule) {
    mutableStateOf(
      TextFieldValue(
        text = initialIntervalStr,
        selection = TextRange(0, initialIntervalStr.length),
      )
    )
  }
  var isIntervalFocused by remember { mutableStateOf(false) }

  var selectedFrequency by remember(initialRule, availableUnits) {
    mutableStateOf(
      if (initialRule.frequency in availableUnits) {
        initialRule.frequency
      } else {
        CustomRecurrenceFrequency.WEEK
      }
    )
  }
  var showUnitDropdown by remember { mutableStateOf(false) }

  var selectedDaysOfWeek by remember(initialRule, anchorDay) {
    mutableStateOf(
      initialRule.normalizedDaysOfWeek.toSet().ifEmpty { setOf(anchorDay.dayOfWeek) }
    )
  }

  var selectedMonthlyMode by remember(initialRule) {
    mutableStateOf(initialRule.monthlyMode)
  }
  val defaultOrdinal = remember(anchorDay) { CustomRecurrenceEngine.weekdayOrdinalInMonth(anchorDay) }
  val isLastInMonth = remember(anchorDay) { CustomRecurrenceEngine.isLastWeekdayOfMonth(anchorDay) }
  val resolvedMonthlyDayOfWeek = remember(initialRule, anchorDay) {
    initialRule.monthlyDayOfWeek ?: anchorDay.dayOfWeek
  }
  var selectedMonthlyOrdinal by remember(initialRule, defaultOrdinal) {
    mutableStateOf(initialRule.monthlyOrdinal ?: defaultOrdinal)
  }
  var showMonthlyDropdown by remember { mutableStateOf(false) }

  var selectedEndMode by remember(initialRule) {
    mutableStateOf(initialRule.endMode)
  }
  val defaultEndDay = remember(initialRule, anchorDay) {
    initialRule.endDay?.takeIf { it >= anchorDay } ?: anchorDay.plusMonths(1)
  }
  var endDay by remember(defaultEndDay) { mutableStateOf(defaultEndDay) }
  var showEndDatePicker by remember { mutableStateOf(false) }

  val initialOccurrencesStr = remember(initialRule) {
    (initialRule.maxOccurrences ?: 1).coerceIn(1, 999).toString()
  }
  var occurrencesField by remember(initialRule) {
    mutableStateOf(
      TextFieldValue(
        text = initialOccurrencesStr,
        selection = TextRange(0, initialOccurrencesStr.length),
      )
    )
  }
  var isOccurrencesFocused by remember { mutableStateOf(false) }

  val intervalFocusRequester = remember { FocusRequester() }
  val occurrencesFocusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    delay(80)
    runCatching { intervalFocusRequester.requestFocus() }
  }

  val parsedInterval = intervalField.text.trim().toIntOrNull()?.takeIf { it in 1..999 }
  val parsedOccurrences = occurrencesField.text.trim().toIntOrNull()?.takeIf { it in 1..999 }
  val isIntervalValid = parsedInterval != null
  val isOccurrencesValid = selectedEndMode != RecurrenceEndMode.AFTER_OCCURRENCES || parsedOccurrences != null
  val canConfirm = isIntervalValid && isOccurrencesValid

  fun buildResultRule(): CustomRecurrenceRule? {
    val step = parsedInterval ?: return null
    val occCount = if (selectedEndMode == RecurrenceEndMode.AFTER_OCCURRENCES) {
      parsedOccurrences ?: return null
    } else {
      null
    }
    return CustomRecurrenceRule(
      interval = step,
      frequency = selectedFrequency,
      daysOfWeek = if (selectedFrequency == CustomRecurrenceFrequency.WEEK) {
        selectedDaysOfWeek.ifEmpty { setOf(anchorDay.dayOfWeek) }
      } else {
        emptySet()
      },
      monthlyMode = if (selectedFrequency == CustomRecurrenceFrequency.MONTH) {
        selectedMonthlyMode
      } else {
        CustomRecurrenceMonthlyMode.DAY_OF_MONTH
      },
      monthlyOrdinal = if (
        selectedFrequency == CustomRecurrenceFrequency.MONTH &&
        selectedMonthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY
      ) {
        selectedMonthlyOrdinal
      } else {
        null
      },
      monthlyDayOfWeek = if (
        selectedFrequency == CustomRecurrenceFrequency.MONTH &&
        selectedMonthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY
      ) {
        resolvedMonthlyDayOfWeek
      } else {
        null
      },
      endMode = selectedEndMode,
      endDateKey = if (selectedEndMode == RecurrenceEndMode.ON_DATE) endDay.dateKey else null,
      maxOccurrences = occCount,
      monthlyDayOfMonth = if (
        selectedFrequency == CustomRecurrenceFrequency.MONTH &&
        selectedMonthlyMode == CustomRecurrenceMonthlyMode.DAY_OF_MONTH
      ) {
        initialRule.monthlyDayOfMonth
      } else {
        null
      },
    )
  }

  val livePreviewLabel = (buildResultRule() ?: initialRule).formatLabel(anchorDay)

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("custom_recurrence_dialog"),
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
            imageVector = Icons.Default.Repeat,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Custom Recurrence",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Configure repeat interval and end schedule",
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
          .heightIn(max = 420.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Context Preview Card
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          ),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            if (!taskTitle.isNullOrBlank()) {
              Text(
                text = taskTitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = livePreviewLabel,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("custom_recurrence_preview_label"),
            )
          }
        }

        // Section 1: Repeats every
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Repeats every",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            val intervalBorderColor = when {
              !isIntervalValid -> MaterialTheme.colorScheme.error
              isIntervalFocused -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.outline
            }
            Box(
              modifier = Modifier
                .width(64.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(
                  width = if (isIntervalFocused || !isIntervalValid) 1.5.dp else 1.dp,
                  color = intervalBorderColor,
                  shape = RoundedCornerShape(14.dp),
                )
                .clickable {
                  runCatching { intervalFocusRequester.requestFocus() }
                },
              contentAlignment = Alignment.Center,
            ) {
              BasicTextField(
                value = intervalField,
                onValueChange = { next ->
                  val digitsOnly = next.text.filter { it.isDigit() }.take(3)
                  intervalField = next.copy(
                    text = digitsOnly,
                    selection = TextRange(digitsOnly.length.coerceAtMost(next.selection.end)),
                  )
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                  keyboardType = KeyboardType.Number,
                  imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                  onDone = { focusManager.clearFocus() },
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 8.dp)
                  .focusRequester(intervalFocusRequester)
                  .onFocusChanged { state -> isIntervalFocused = state.isFocused }
                  .testTag(intervalInputTestTag),
              )
            }

            Box(modifier = Modifier.weight(1f)) {
              Surface(
                onClick = { showUnitDropdown = true },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(44.dp)
                  .testTag("custom_recurrence_unit_selector"),
              ) {
                Row(
                  modifier = Modifier.padding(start = 14.dp, end = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = selectedFrequency.labelForInterval(parsedInterval ?: 1),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Select unit",
                    tint = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }

              DropdownMenu(
                expanded = showUnitDropdown,
                onDismissRequest = { showUnitDropdown = false },
              ) {
                availableUnits.forEach { unitOption ->
                  val isSelected = selectedFrequency == unitOption
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = unitOption.labelForInterval(parsedInterval ?: 1),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.onSurface
                        },
                      )
                    },
                    onClick = {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      selectedFrequency = unitOption
                      if (unitOption == CustomRecurrenceFrequency.WEEK && selectedDaysOfWeek.isEmpty()) {
                        selectedDaysOfWeek = setOf(anchorDay.dayOfWeek)
                      }
                      showUnitDropdown = false
                    },
                    modifier = Modifier.testTag(
                      "custom_recurrence_unit_${unitOption.name.lowercase(Locale.US)}"
                    ),
                  )
                }
              }
            }
          }

          if (!isIntervalValid) {
            Text(
              text = "Enter an interval from 1 to 999",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }

        // Section 2A: Repeats on (S M T W T F S) when WEEK is selected
        if (selectedFrequency == CustomRecurrenceFrequency.WEEK) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Repeats on",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CustomRecurrenceEngine.ALL_WEEK_DAYS_IN_ORDER.forEach { dow ->
                val isDaySelected = dow in selectedDaysOfWeek
                val singleLetter = CustomRecurrenceEngine.dayOfWeekSingleLetter(dow)
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                      color = if (isDaySelected) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        Color.Transparent
                      },
                      shape = CircleShape,
                    )
                    .then(
                      if (!isDaySelected) {
                        Modifier.border(
                          width = 1.dp,
                          color = MaterialTheme.colorScheme.outline,
                          shape = CircleShape,
                        )
                      } else {
                        Modifier
                      }
                    )
                    .semantics { selected = isDaySelected }
                    .clickable(role = Role.Checkbox) {
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      selectedDaysOfWeek = if (isDaySelected) {
                        if (selectedDaysOfWeek.size > 1) {
                          selectedDaysOfWeek - dow
                        } else {
                          selectedDaysOfWeek
                        }
                      } else {
                        selectedDaysOfWeek + dow
                      }
                    }
                    .testTag(
                      "custom_recurrence_day_${CustomRecurrenceEngine.dayOfWeekShortName(dow).lowercase(Locale.US)}"
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = singleLetter,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isDaySelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isDaySelected) {
                      MaterialTheme.colorScheme.onPrimary
                    } else {
                      MaterialTheme.colorScheme.onSurface
                    },
                  )
                }
              }
            }
          }
        }

        // Section 2B: Monthly mode selector when MONTH is selected
        if (selectedFrequency == CustomRecurrenceFrequency.MONTH) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

          val weekdayName = CustomRecurrenceEngine.dayOfWeekFullName(resolvedMonthlyDayOfWeek)
          val displayOrdinal = selectedMonthlyOrdinal.takeIf { it > 0 } ?: defaultOrdinal
          val nthLabel = "Monthly on the ${CustomRecurrenceEngine.ordinalWord(displayOrdinal)} $weekdayName"
          val lastLabel = "Monthly on the last $weekdayName"
          val dayOfMonthLabel = "Monthly on day ${initialRule.monthlyDayOfMonth?.takeIf { it > 0 } ?: anchorDay.dayOfMonth}"
          val activeMonthlyLabel = when {
            selectedMonthlyMode == CustomRecurrenceMonthlyMode.DAY_OF_MONTH -> dayOfMonthLabel
            selectedMonthlyOrdinal == -1 -> lastLabel
            else -> nthLabel
          }

          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Monthly pattern",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Box(modifier = Modifier.fillMaxWidth()) {
              Surface(
                onClick = { showMonthlyDropdown = true },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(44.dp)
                  .testTag("custom_recurrence_monthly_mode_selector"),
              ) {
                Row(
                  modifier = Modifier.padding(start = 14.dp, end = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = activeMonthlyLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Select monthly repeat mode",
                    tint = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }

              DropdownMenu(
                expanded = showMonthlyDropdown,
                onDismissRequest = { showMonthlyDropdown = false },
              ) {
                DropdownMenuItem(
                  text = {
                    Text(
                      text = dayOfMonthLabel,
                      fontWeight = if (selectedMonthlyMode == CustomRecurrenceMonthlyMode.DAY_OF_MONTH) {
                        FontWeight.Bold
                      } else {
                        FontWeight.Normal
                      },
                    )
                  },
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedMonthlyMode = CustomRecurrenceMonthlyMode.DAY_OF_MONTH
                    showMonthlyDropdown = false
                  },
                  modifier = Modifier.testTag("custom_recurrence_monthly_day_of_month"),
                )
                DropdownMenuItem(
                  text = {
                    Text(
                      text = nthLabel,
                      fontWeight = if (
                        selectedMonthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY &&
                        selectedMonthlyOrdinal != -1
                      ) {
                        FontWeight.Bold
                      } else {
                        FontWeight.Normal
                      },
                    )
                  },
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedMonthlyMode = CustomRecurrenceMonthlyMode.NTH_WEEKDAY
                    selectedMonthlyOrdinal = defaultOrdinal
                    showMonthlyDropdown = false
                  },
                  modifier = Modifier.testTag("custom_recurrence_monthly_nth_weekday"),
                )
                if (isLastInMonth && defaultOrdinal < 5) {
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = lastLabel,
                        fontWeight = if (
                          selectedMonthlyMode == CustomRecurrenceMonthlyMode.NTH_WEEKDAY &&
                          selectedMonthlyOrdinal == -1
                        ) {
                          FontWeight.Bold
                        } else {
                          FontWeight.Normal
                        },
                      )
                    },
                    onClick = {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      selectedMonthlyMode = CustomRecurrenceMonthlyMode.NTH_WEEKDAY
                      selectedMonthlyOrdinal = -1
                      showMonthlyDropdown = false
                    },
                    modifier = Modifier.testTag("custom_recurrence_monthly_last_weekday"),
                  )
                }
              }
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Section 3: Ends (Never / On <date> / After <N> occurrence(s))
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Ends",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          // Option 1: Never
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 44.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable(role = Role.RadioButton) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                focusManager.clearFocus()
                selectedEndMode = RecurrenceEndMode.NEVER
              }
              .testTag("custom_recurrence_ends_never"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = selectedEndMode == RecurrenceEndMode.NEVER,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                focusManager.clearFocus()
                selectedEndMode = RecurrenceEndMode.NEVER
              },
              colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary,
                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Never",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          // Option 2: On [ Dec 28, 2026 ]
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable(role = Role.RadioButton) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                focusManager.clearFocus()
                selectedEndMode = RecurrenceEndMode.ON_DATE
              }
              .testTag("custom_recurrence_ends_on"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = selectedEndMode == RecurrenceEndMode.ON_DATE,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                focusManager.clearFocus()
                selectedEndMode = RecurrenceEndMode.ON_DATE
              },
              colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary,
                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "On",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                focusManager.clearFocus()
                selectedEndMode = RecurrenceEndMode.ON_DATE
                showEndDatePicker = true
              },
              shape = RoundedCornerShape(14.dp),
              color = Color.Transparent,
              border = BorderStroke(
                width = if (selectedEndMode == RecurrenceEndMode.ON_DATE) 1.5.dp else 1.dp,
                color = if (selectedEndMode == RecurrenceEndMode.ON_DATE) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.outline
                },
              ),
              modifier = Modifier
                .height(40.dp)
                .testTag("custom_recurrence_end_date_button"),
            ) {
              Box(
                modifier = Modifier.padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = CustomRecurrenceEngine.formatEndDateButtonText(endDay),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }

          // Option 3: After [ 1 ] occurrence / occurrences
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable(role = Role.RadioButton) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedEndMode = RecurrenceEndMode.AFTER_OCCURRENCES
                runCatching { occurrencesFocusRequester.requestFocus() }
              }
              .testTag("custom_recurrence_ends_after"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = selectedEndMode == RecurrenceEndMode.AFTER_OCCURRENCES,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedEndMode = RecurrenceEndMode.AFTER_OCCURRENCES
                runCatching { occurrencesFocusRequester.requestFocus() }
              },
              colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary,
                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "After",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.width(8.dp))

            val occBorderColor = when {
              !isOccurrencesValid -> MaterialTheme.colorScheme.error
              isOccurrencesFocused -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.outline
            }
            Box(
              modifier = Modifier
                .width(56.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(
                  width = if (isOccurrencesFocused || !isOccurrencesValid) 1.5.dp else 1.dp,
                  color = occBorderColor,
                  shape = RoundedCornerShape(14.dp),
                )
                .clickable {
                  selectedEndMode = RecurrenceEndMode.AFTER_OCCURRENCES
                  runCatching { occurrencesFocusRequester.requestFocus() }
                },
              contentAlignment = Alignment.Center,
            ) {
              BasicTextField(
                value = occurrencesField,
                onValueChange = { next ->
                  selectedEndMode = RecurrenceEndMode.AFTER_OCCURRENCES
                  val digitsOnly = next.text.filter { it.isDigit() }.take(3)
                  occurrencesField = next.copy(
                    text = digitsOnly,
                    selection = TextRange(digitsOnly.length.coerceAtMost(next.selection.end)),
                  )
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                  keyboardType = KeyboardType.Number,
                  imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                  onDone = { focusManager.clearFocus() },
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 6.dp)
                  .focusRequester(occurrencesFocusRequester)
                  .onFocusChanged { state ->
                    isOccurrencesFocused = state.isFocused
                    if (state.isFocused) {
                      selectedEndMode = RecurrenceEndMode.AFTER_OCCURRENCES
                    }
                  }
                  .testTag("custom_recurrence_occurrences_input"),
              )
            }

            Spacer(modifier = Modifier.width(8.dp))

            val occWord = if ((parsedOccurrences ?: 1) == 1) "occurrence" else "occurrences"
            Text(
              text = occWord,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("custom_recurrence_occurrences_label"),
            )
          }

          if (!isOccurrencesValid) {
            Text(
              text = "Enter an occurrence count from 1 to 999",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.padding(start = 48.dp, top = 2.dp),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          buildResultRule()?.let { rule ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onConfirm(rule)
          }
        },
        enabled = canConfirm,
        shape = CircleShape,
        modifier = Modifier.testTag(confirmButtonTestTag),
      ) {
        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Done")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        shape = CircleShape,
        modifier = Modifier.testTag("custom_recurrence_cancel_button"),
      ) {
        Text("Cancel")
      }
    },
  )

  if (showEndDatePicker) {
    val initialUtcMillis = remember(endDay) {
      Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(endDay.year, (endDay.month - 1).coerceIn(0, 11), endDay.dayOfMonth, 0, 0, 0)
      }.timeInMillis
    }
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = initialUtcMillis,
    )
    DatePickerDialog(
      onDismissRequest = { showEndDatePicker = false },
      shape = RoundedCornerShape(28.dp),
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { utcMillis ->
              val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = utcMillis
              }
              val picked = CalendarDay(
                year = utcCal.get(Calendar.YEAR),
                month = utcCal.get(Calendar.MONTH) + 1,
                dayOfMonth = utcCal.get(Calendar.DAY_OF_MONTH),
              )
              endDay = maxOf(anchorDay, picked)
            }
            showEndDatePicker = false
          },
          shape = CircleShape,
        ) {
          Text("OK")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showEndDatePicker = false },
          shape = CircleShape,
        ) {
          Text("Cancel")
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}
