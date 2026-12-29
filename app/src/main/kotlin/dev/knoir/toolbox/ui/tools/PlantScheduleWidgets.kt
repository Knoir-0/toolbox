package dev.knoir.toolbox.ui.tools

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Immutable
import dev.knoir.toolbox.R
import dev.knoir.toolbox.ui.main.EXTRA_PLANT_SCHEDULE_MONTH
import dev.knoir.toolbox.ui.main.createPlantScheduleWidgetIntent
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Snapshot of the Monthly Planting & Harvest Schedule rendered by the Planting Schedule
 * Home Screen AppWidget ([PlantScheduleWidgetProvider]).
 */
@Immutable
data class PlantScheduleWidgetState(
  val month: CalendarMonth,
  val monthNumber: Int,
  val scheduledPlants: List<PlantItem>,
  val plantingThisMonth: List<PlantItem>,
  val harvestingThisMonth: List<PlantItem>,
  val headerTitle: String,
  val headerSubtitle: String,
  val plantingCountText: String,
  val harvestCountText: String,
  val plantingListText: String,
  val harvestListText: String,
  val palette: ToolboxWidgetPalette,
  val hexagonIconButtons: Boolean = palette.hexagonIconButtons,
  val iconButtonBackgroundRes: Int = palette.iconButtonBackgroundRes,
)

/**
 * Central state resolver, month navigation handler, and RemoteViews builder for the Monthly Planting
 * & Harvest Schedule Home Screen AppWidget ([PlantScheduleWidgetProvider]):
 * - Surfaces the monthly planting and harvest schedule card from [PlantScheduleScreen] on the home screen.
 * - Highlights planting items in the active Theme color (`primary` / `primaryContainer`) and
 *   harvesting items in the active Accent color (`tertiary` / `tertiaryContainer`).
 * - Includes `<` (Previous Month) and `>` (Next Month) controls to browse any month of the year
 *   directly on the home screen, plus a `+` button that opens **Plants** directly into the plant
 *   catalog search overlay.
 */
object PlantScheduleWidgets {

  const val ACTION_WIDGET_REFRESH = "dev.knoir.toolbox.plants.ACTION_WIDGET_REFRESH"
  const val ACTION_WIDGET_PREV_MONTH = "dev.knoir.toolbox.plants.ACTION_WIDGET_PREV_MONTH"
  const val ACTION_WIDGET_NEXT_MONTH = "dev.knoir.toolbox.plants.ACTION_WIDGET_NEXT_MONTH"
  const val ACTION_WIDGET_SET_MONTH = "dev.knoir.toolbox.plants.ACTION_WIDGET_SET_MONTH"
  const val ACTION_WIDGET_MONTH_BOUNDARY = "dev.knoir.toolbox.plants.ACTION_WIDGET_MONTH_BOUNDARY"

  const val EXTRA_MONTH_NUMBER = "extra_plant_widget_month_number"
  const val EXTRA_COLUMN_TYPE = "extra_plant_widget_column"
  const val EXTRA_PLANT_ID = "extra_plant_widget_plant_id"

  const val COLUMN_PLANTING = "planting"
  const val COLUMN_HARVEST = "harvest"

  const val KEY_WIDGET_SELECTED_MONTH = "plant_widget_selected_month"
  const val KEY_WIDGET_OVERRIDE_DAY_KEY = "plant_widget_override_day_key"
  const val WIDGET_CORNER_RADIUS_DP = 16f
  const val COLUMN_CORNER_RADIUS_DP = 12f

  private const val REQUEST_CODE_OPEN_MONTH_BASE = 6100
  private const val REQUEST_CODE_OPEN_SEARCH_BASE = 6200
  private const val REQUEST_CODE_PREV_MONTH_BASE = 6300
  private const val REQUEST_CODE_NEXT_MONTH_BASE = 6400
  private const val REQUEST_CODE_ITEM_TEMPLATE_BASE = 6500
  private const val REQUEST_CODE_MIDNIGHT_BOUNDARY_ALARM = 6600

  @Volatile
  private var inMemorySelectedMonth: Int? = null

  @Volatile
  private var inMemoryOverrideDayKey: String? = null

  /**
   * Clears any temporary `<` / `>` manual month override so the widget immediately snaps back to
   * the current calendar month.
   */
  fun clearManualMonthOverride(context: Context? = null) {
    inMemorySelectedMonth = null
    inMemoryOverrideDayKey = null
    if (context != null) {
      try {
        val prefs = context.getSharedPreferences(
          SharedPreferencesPlantScheduleRepository.PREFS_NAME,
          Context.MODE_PRIVATE,
        )
        prefs.edit()
          .remove(KEY_WIDGET_SELECTED_MONTH)
          .remove(KEY_WIDGET_OVERRIDE_DAY_KEY)
          .apply()
      } catch (_: Throwable) {}
    }
  }

  /**
   * Loads the currently focused month (`1..12`) for the Planting Schedule widget at [calendar]:
   * - Defaults to [CalendarMonth.currentMonthNumber] for [calendar].
   * - If the user manually stepped `<` or `>` on the **same** calendar day
   *   ([CalendarMonth.currentDaySlotKey]), preserves that temporary selection while browsing.
   * - As soon as the calendar day or month rolls over (or when a legacy persisted month has no
   *   matching day key), automatically clears the stale override and focuses on the current month.
   */
  fun loadSelectedMonth(
    context: Context? = null,
    defaultMonth: Int? = null,
    calendar: Calendar = Calendar.getInstance(),
  ): Int {
    val fallback = (defaultMonth ?: CalendarMonth.currentMonthNumber(calendar)).coerceIn(1, 12)
    val currentDayKey = CalendarMonth.currentDaySlotKey(calendar)
    if (context != null) {
      try {
        val prefs = context.getSharedPreferences(
          SharedPreferencesPlantScheduleRepository.PREFS_NAME,
          Context.MODE_PRIVATE,
        )
        val savedDayKey = prefs.getString(KEY_WIDGET_OVERRIDE_DAY_KEY, null)
        if (prefs.contains(KEY_WIDGET_SELECTED_MONTH)) {
          val saved = prefs.getInt(KEY_WIDGET_SELECTED_MONTH, fallback)
          if (savedDayKey == currentDayKey && saved in 1..12) {
            inMemorySelectedMonth = saved
            inMemoryOverrideDayKey = savedDayKey
            return saved
          } else {
            // Day/month rolled over or legacy override without a day key: snap to current month
            prefs.edit()
              .remove(KEY_WIDGET_SELECTED_MONTH)
              .remove(KEY_WIDGET_OVERRIDE_DAY_KEY)
              .apply()
            inMemorySelectedMonth = null
            inMemoryOverrideDayKey = null
            return fallback
          }
        }
      } catch (_: Throwable) {}
    } else {
      val memDayKey = inMemoryOverrideDayKey
      val memMonth = inMemorySelectedMonth
      if (memDayKey != null && memMonth != null) {
        if (memDayKey == currentDayKey && memMonth in 1..12) {
          return memMonth
        } else {
          inMemorySelectedMonth = null
          inMemoryOverrideDayKey = null
          return fallback
        }
      }
    }
    return fallback
  }

  /**
   * Saves a temporary manual [monthNumber] (`1..12`) selection scoped to [calendar]'s current day.
   * Selecting the current calendar month clears any manual override so the widget tracks rollovers
   * automatically.
   */
  fun saveSelectedMonth(
    context: Context?,
    monthNumber: Int,
    calendar: Calendar = Calendar.getInstance(),
  ): Int {
    val coerced = monthNumber.coerceIn(1, 12)
    val currentMonth = CalendarMonth.currentMonthNumber(calendar)
    if (coerced == currentMonth) {
      clearManualMonthOverride(context)
      return coerced
    }
    val dayKey = CalendarMonth.currentDaySlotKey(calendar)
    inMemorySelectedMonth = coerced
    inMemoryOverrideDayKey = dayKey
    if (context != null) {
      try {
        val prefs = context.getSharedPreferences(
          SharedPreferencesPlantScheduleRepository.PREFS_NAME,
          Context.MODE_PRIVATE,
        )
        prefs.edit()
          .putInt(KEY_WIDGET_SELECTED_MONTH, coerced)
          .putString(KEY_WIDGET_OVERRIDE_DAY_KEY, dayKey)
          .apply()
      } catch (_: Throwable) {}
    }
    return coerced
  }

  /**
   * Steps the widget's focused month backward (`delta = -1`) or forward (`delta = +1`) with
   * wrap-around between January (`1`) and December (`12`).
   */
  fun stepSelectedMonth(
    context: Context?,
    delta: Int,
    currentMonthOverride: Int? = null,
    calendar: Calendar = Calendar.getInstance(),
  ): Int {
    val current = (currentMonthOverride ?: loadSelectedMonth(context, calendar = calendar)).coerceIn(1, 12)
    val zeroBased = ((current - 1 + delta) % 12 + 12) % 12
    val nextMonth = zeroBased + 1
    return saveSelectedMonth(context, nextMonth, calendar = calendar)
  }

  fun clearInMemoryMonthForTesting() {
    inMemorySelectedMonth = null
    inMemoryOverrideDayKey = null
  }

  /**
   * Formats the bulleted plant list displayed inside the Plant or Harvest column of the widget.
   */
  fun formatColumnPlantList(
    plants: List<PlantItem>,
    emptyMessage: String,
  ): String {
    if (plants.isEmpty()) return emptyMessage
    return plants.joinToString("\n") { plant ->
      "• ${plant.name}"
    }
  }

  /**
   * Resolves the current [PlantScheduleWidgetState] from [repository] and the active Material 3 palette.
   */
  fun resolveWidgetState(
    context: Context? = null,
    repository: PlantScheduleRepository? = context?.let { SharedPreferencesPlantScheduleRepository(it) },
    monthNumberOverride: Int? = null,
    calendar: Calendar = Calendar.getInstance(),
  ): PlantScheduleWidgetState {
    val monthNum = (monthNumberOverride ?: loadSelectedMonth(context, calendar = calendar)).coerceIn(1, 12)
    val month = CalendarMonth.fromNumber(monthNum)
    val scheduledPlants = repository?.loadScheduledPlants().orEmpty()
    val plantingThisMonth = PlantScheduleEngine.plantsForPlantingInMonth(scheduledPlants, monthNum)
    val harvestingThisMonth = PlantScheduleEngine.plantsForHarvestInMonth(scheduledPlants, monthNum)

    val headerTitle = month.fullName
    val headerSubtitle = if (scheduledPlants.isEmpty()) {
      "No plants scheduled • Tap + to add"
    } else {
      "${plantingThisMonth.size} to plant • ${harvestingThisMonth.size} to harvest"
    }

    val plantingListText = formatColumnPlantList(
      plants = plantingThisMonth,
      emptyMessage = "No scheduled plantings",
    )
    val harvestListText = formatColumnPlantList(
      plants = harvestingThisMonth,
      emptyMessage = "No scheduled harvests",
    )

    return PlantScheduleWidgetState(
      month = month,
      monthNumber = monthNum,
      scheduledPlants = scheduledPlants,
      plantingThisMonth = plantingThisMonth,
      harvestingThisMonth = harvestingThisMonth,
      headerTitle = headerTitle,
      headerSubtitle = headerSubtitle,
      plantingCountText = plantingThisMonth.size.toString(),
      harvestCountText = harvestingThisMonth.size.toString(),
      plantingListText = plantingListText,
      harvestListText = harvestListText,
      palette = TodoListWidgets.resolveWidgetPalette(context),
    )
  }

  private fun blendArgb(baseArgb: Int, overlayArgb: Int, overlayFraction: Float): Int =
    ToolboxWidgetKit.blendArgb(baseArgb, overlayArgb, overlayFraction)

  private fun withAlpha(argb: Int, alphaFraction: Float): Int =
    ToolboxWidgetKit.withAlpha(argb, alphaFraction)

  /**
   * Renders a `12.dp` rounded inner column card bitmap (used for the theme-colored Planting column
   * and accent-colored Harvest column).
   */
  fun renderColumnCardBitmap(
    fillArgb: Int,
    borderArgb: Int,
    widthPx: Int = 240,
    heightPx: Int = 200,
    cornerRadiusPx: Float = 24f,
    borderWidthPx: Float = 2f,
    octagonShape: Boolean = false,
  ): Bitmap? {
    val safeW = widthPx.coerceIn(80, 900)
    val safeH = heightPx.coerceIn(60, 900)
    return try {
      val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      val w = safeW.toFloat()
      val h = safeH.toFloat()
      val fillRect = RectF(0f, 0f, w, h)
      val radius = min(cornerRadiusPx, min(w, h) * 0.5f)

      val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = fillArgb
      }
      if (octagonShape) {
        val chamfer = ToolboxWidgetKit.computeOctagonChamferPx(w, h, radius)
        canvas.drawPath(ToolboxWidgetKit.buildOctagonRectPath(0f, 0f, w, h, chamfer), fillPaint)
        if (borderWidthPx > 0f) {
          val inset = max(borderWidthPx, 1f)
          val insetChamfer = (chamfer - inset * 0.58578644f).coerceIn(0f, min(w - inset * 2f, h - inset * 2f) * 0.5f)
          val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderWidthPx
            strokeJoin = Paint.Join.MITER
            color = borderArgb
          }
          canvas.drawPath(
            ToolboxWidgetKit.buildOctagonRectPath(inset, inset, w - inset, h - inset, insetChamfer),
            borderPaint,
          )
        }
      } else {
        canvas.drawRoundRect(fillRect, radius, radius, fillPaint)

        if (borderWidthPx > 0f) {
          val inset = max(borderWidthPx, 1f)
          val borderRect = RectF(inset, inset, w - inset, h - inset)
          val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderWidthPx
            color = borderArgb
          }
          canvas.drawRoundRect(borderRect, max(0f, radius - inset * 0.5f), max(0f, radius - inset * 0.5f), borderPaint)
        }
      }
      bitmap
    } catch (_: Throwable) {
      null
    }
  }

  fun buildOpenPlantSchedulePendingIntent(
    context: Context,
    appWidgetId: Int,
    monthNumber: Int,
    openCatalogSearch: Boolean = false,
  ): PendingIntent {
    val intent = createPlantScheduleWidgetIntent(
      context = context,
      monthNumber = monthNumber,
      openCatalogSearch = openCatalogSearch,
    )
    val base = if (openCatalogSearch) REQUEST_CODE_OPEN_SEARCH_BASE else REQUEST_CODE_OPEN_MONTH_BASE
    return PendingIntent.getActivity(
      context,
      base + (appWidgetId and 0xFF),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  fun buildMonthStepBroadcastPendingIntent(
    context: Context,
    appWidgetId: Int,
    isNext: Boolean,
  ): PendingIntent {
    val intent = Intent(context, PlantScheduleWidgetProvider::class.java).apply {
      action = if (isNext) ACTION_WIDGET_NEXT_MONTH else ACTION_WIDGET_PREV_MONTH
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
      setPackage(context.packageName)
    }
    val base = if (isNext) REQUEST_CODE_NEXT_MONTH_BASE else REQUEST_CODE_PREV_MONTH_BASE
    return PendingIntent.getBroadcast(
      context,
      base + (appWidgetId and 0xFF),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  fun buildOpenPlantItemTemplatePendingIntent(
    context: Context,
    appWidgetId: Int,
    monthNumber: Int,
  ): PendingIntent {
    val intent = createPlantScheduleWidgetIntent(
      context = context,
      monthNumber = monthNumber,
      openCatalogSearch = false,
    )
    val mutabilityFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      PendingIntent.FLAG_MUTABLE
    } else {
      0
    }
    return PendingIntent.getActivity(
      context,
      REQUEST_CODE_ITEM_TEMPLATE_BASE + (appWidgetId and 0xFF),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or mutabilityFlag,
    )
  }

  /**
   * Parses whether a [PlantScheduleWidgetRemoteViewsService] binding [intent] targets the Harvest
   * column (`true`) or the Planting column (`false`).
   */
  fun parseColumnIsHarvest(intent: Intent?): Boolean {
    if (intent == null) return false
    val direct = intent.getStringExtra(EXTRA_COLUMN_TYPE)
    if (!direct.isNullOrBlank()) {
      return direct.equals(COLUMN_HARVEST, ignoreCase = true)
    }
    val parsedFromData = try {
      intent.dataString?.let { raw ->
        Intent.parseUri(raw, Intent.URI_INTENT_SCHEME).getStringExtra(EXTRA_COLUMN_TYPE)
      }
    } catch (_: Throwable) {
      null
    }
    return parsedFromData?.equals(COLUMN_HARVEST, ignoreCase = true) == true
  }

  /**
   * Computes a deterministic 64-bit adapter item ID for a plant row in the Planting or Harvest
   * scrollable [android.widget.ListView], incorporating [monthNumber] so switching months starts
   * cleanly at the top of the newly selected month's list while preserving scroll offset across
   * refreshes of the same month.
   */
  fun computePlantListItemId(
    plant: PlantItem,
    position: Int,
    monthNumber: Int,
    isHarvest: Boolean,
    palette: ToolboxWidgetPalette,
  ): Long {
    var itemHash = plant.id.hashCode()
    itemHash = itemHash * 31 + position
    itemHash = itemHash * 31 + monthNumber
    itemHash = itemHash * 31 + if (isHarvest) 1 else 0
    return (itemHash.toLong() shl 32) xor (palette.hashCode().toLong() and 0xFFFFFFFFL)
  }

  /**
   * Builds the [RemoteViews] row for a single [plant] inside the scrollable Planting or Harvest
   * [android.widget.ListView] column.
   */
  fun buildPlantListItemRemoteViews(
    context: Context,
    plant: PlantItem,
    monthNumber: Int,
    palette: ToolboxWidgetPalette,
    isHarvest: Boolean,
  ): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_plant_schedule_list_item)
    val bulletColor = if (isHarvest) palette.onTertiaryContainerArgb else palette.primaryArgb
    views.setTextColor(R.id.widget_plant_schedule_item_bullet, bulletColor)
    views.setTextViewText(R.id.widget_plant_schedule_item_name, plant.name)
    views.setTextColor(R.id.widget_plant_schedule_item_name, palette.onSurfaceArgb)

    val fillInIntent = Intent().apply {
      putExtra(EXTRA_PLANT_SCHEDULE_MONTH, monthNumber)
      putExtra(EXTRA_PLANT_ID, plant.id)
    }
    views.setOnClickFillInIntent(R.id.widget_plant_schedule_item_root, fillInIntent)
    views.setOnClickFillInIntent(R.id.widget_plant_schedule_item_bullet, fillInIntent)
    views.setOnClickFillInIntent(R.id.widget_plant_schedule_item_name, fillInIntent)
    return views
  }

  fun buildColumnRemoteViewsServiceIntent(
    context: Context,
    appWidgetId: Int,
    isHarvest: Boolean,
  ): Intent {
    return Intent(context, PlantScheduleWidgetRemoteViewsService::class.java).apply {
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
      putExtra(EXTRA_COLUMN_TYPE, if (isHarvest) COLUMN_HARVEST else COLUMN_PLANTING)
      data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
    }
  }

  private fun bindScrollableColumnList(
    context: Context,
    views: RemoteViews,
    appWidgetId: Int,
    listViewId: Int,
    emptyViewId: Int,
    plants: List<PlantItem>,
    monthNumber: Int,
    palette: ToolboxWidgetPalette,
    isHarvest: Boolean,
    itemTemplatePendingIntent: PendingIntent,
  ) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      Api31PlantScheduleCollectionAdapter.setRemoteCollectionAdapter(
        context = context,
        views = views,
        listViewId = listViewId,
        plants = plants,
        monthNumber = monthNumber,
        palette = palette,
        isHarvest = isHarvest,
      )
    } else {
      val serviceIntent = buildColumnRemoteViewsServiceIntent(
        context = context,
        appWidgetId = appWidgetId,
        isHarvest = isHarvest,
      )
      @Suppress("DEPRECATION")
      views.setRemoteAdapter(listViewId, serviceIntent)
    }
    views.setEmptyView(listViewId, emptyViewId)
    views.setPendingIntentTemplate(listViewId, itemTemplatePendingIntent)
  }

  /**
   * Builds the full [RemoteViews] for a [PlantScheduleWidgetProvider] instance.
   */
  fun buildWidgetRemoteViews(
    context: Context,
    appWidgetId: Int,
    state: PlantScheduleWidgetState = resolveWidgetState(context),
    options: Bundle? = null,
  ): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_plant_schedule)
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
      defaultHeightDp = 160f,
    )
    val rawWidthPx = (widthDp * density).coerceAtLeast(160f)
    val rawHeightPx = (heightDp * density).coerceAtLeast(110f)
    val maxDimPx = 1000f
    val maxRaw = max(rawWidthPx, rawHeightPx)
    val scaleFactor = if (maxRaw > maxDimPx) maxDimPx / maxRaw else 1f
    val bgWidthPx = (rawWidthPx * scaleFactor).roundToInt().coerceAtLeast(160)
    val bgHeightPx = (rawHeightPx * scaleFactor).roundToInt().coerceAtLeast(110)

    TodoListWidgets.renderWidgetBackgroundBitmap(
      palette = palette,
      widthPx = bgWidthPx,
      heightPx = bgHeightPx,
      cornerRadiusPx = WIDGET_CORNER_RADIUS_DP * density * scaleFactor,
      borderWidthPx = max(1f, 1f * density * scaleFactor),
    )?.let { bgBmp ->
      views.setImageViewBitmap(R.id.widget_plant_schedule_background, bgBmp)
    }
    ToolboxWidgetKit.applyWidgetRootBackground(views, palette.hexagonIconButtons)

    // Header badge & title
    views.setImageViewResource(R.id.widget_plant_schedule_header_badge_bg, state.iconButtonBackgroundRes)
    views.setInt(R.id.widget_plant_schedule_header_badge_bg, "setColorFilter", palette.primaryContainerArgb)
    views.setInt(R.id.widget_plant_schedule_header_badge_icon, "setColorFilter", palette.primaryArgb)
    views.setTextViewText(R.id.widget_plant_schedule_title, state.headerTitle)
    views.setTextColor(R.id.widget_plant_schedule_title, palette.onSurfaceArgb)
    views.setTextViewText(R.id.widget_plant_schedule_subtitle, state.headerSubtitle)
    views.setTextColor(R.id.widget_plant_schedule_subtitle, palette.onSurfaceVariantArgb)

    // Month step buttons & Add plant button
    views.setInt(R.id.widget_plant_schedule_prev_month, "setColorFilter", palette.onSurfaceVariantArgb)
    views.setInt(R.id.widget_plant_schedule_next_month, "setColorFilter", palette.onSurfaceVariantArgb)
    views.setImageViewResource(R.id.widget_plant_schedule_add_button_bg, state.iconButtonBackgroundRes)
    views.setInt(R.id.widget_plant_schedule_add_button_bg, "setColorFilter", palette.primaryContainerArgb)
    views.setInt(R.id.widget_plant_schedule_add_button_icon, "setColorFilter", palette.onPrimaryContainerArgb)

    // Render Plant & Harvest column background bitmaps matching MonthActivitySummaryCard
    val colWidthPx = ((bgWidthPx - (30f * density * scaleFactor)) * 0.5f).roundToInt().coerceAtLeast(100)
    val colHeightPx = (bgHeightPx - (64f * density * scaleFactor)).roundToInt().coerceAtLeast(70)
    val colCornerPx = COLUMN_CORNER_RADIUS_DP * density * scaleFactor
    val colBorderPx = max(1f, 1f * density * scaleFactor)

    val plantingFillArgb = blendArgb(palette.surfaceArgb, palette.primaryContainerArgb, 0.48f)
    val plantingBorderArgb = withAlpha(palette.primaryArgb, 0.38f)
    renderColumnCardBitmap(
      fillArgb = plantingFillArgb,
      borderArgb = plantingBorderArgb,
      widthPx = colWidthPx,
      heightPx = colHeightPx,
      cornerRadiusPx = colCornerPx,
      borderWidthPx = colBorderPx,
      octagonShape = palette.hexagonIconButtons,
    )?.let { bmp ->
      views.setImageViewBitmap(R.id.widget_plant_schedule_planting_bg, bmp)
    }

    val harvestFillArgb = blendArgb(palette.surfaceArgb, palette.tertiaryContainerArgb, 0.48f)
    val harvestBorderArgb = withAlpha(palette.onTertiaryContainerArgb, 0.35f)
    renderColumnCardBitmap(
      fillArgb = harvestFillArgb,
      borderArgb = harvestBorderArgb,
      widthPx = colWidthPx,
      heightPx = colHeightPx,
      cornerRadiusPx = colCornerPx,
      borderWidthPx = colBorderPx,
      octagonShape = palette.hexagonIconButtons,
    )?.let { bmp ->
      views.setImageViewBitmap(R.id.widget_plant_schedule_harvest_bg, bmp)
    }

    // Plant column text & colors
    views.setInt(R.id.widget_plant_schedule_planting_dot, "setColorFilter", palette.primaryArgb)
    views.setTextColor(R.id.widget_plant_schedule_planting_header, palette.onPrimaryContainerArgb)
    views.setTextViewText(R.id.widget_plant_schedule_planting_count, state.plantingCountText)
    views.setTextColor(R.id.widget_plant_schedule_planting_count, palette.primaryArgb)
    views.setTextViewText(R.id.widget_plant_schedule_planting_list, state.plantingListText)
    views.setTextColor(
      R.id.widget_plant_schedule_planting_list,
      if (state.plantingThisMonth.isEmpty()) palette.onSurfaceVariantArgb else palette.onSurfaceArgb,
    )

    // Harvest column text & colors
    views.setInt(R.id.widget_plant_schedule_harvest_dot, "setColorFilter", palette.onTertiaryContainerArgb)
    views.setTextColor(R.id.widget_plant_schedule_harvest_header, palette.onTertiaryContainerArgb)
    views.setTextViewText(R.id.widget_plant_schedule_harvest_count, state.harvestCountText)
    views.setTextColor(R.id.widget_plant_schedule_harvest_count, palette.onTertiaryContainerArgb)
    views.setTextViewText(R.id.widget_plant_schedule_harvest_list, state.harvestListText)
    views.setTextColor(
      R.id.widget_plant_schedule_harvest_list,
      if (state.harvestingThisMonth.isEmpty()) palette.onSurfaceVariantArgb else palette.onSurfaceArgb,
    )

    // Click listeners & scrollable column adapters
    val openMonthIntent = buildOpenPlantSchedulePendingIntent(
      context = context,
      appWidgetId = appWidgetId,
      monthNumber = state.monthNumber,
      openCatalogSearch = false,
    )
    val openSearchIntent = buildOpenPlantSchedulePendingIntent(
      context = context,
      appWidgetId = appWidgetId,
      monthNumber = state.monthNumber,
      openCatalogSearch = true,
    )
    val itemTemplateIntent = buildOpenPlantItemTemplatePendingIntent(
      context = context,
      appWidgetId = appWidgetId,
      monthNumber = state.monthNumber,
    )

    bindScrollableColumnList(
      context = context,
      views = views,
      appWidgetId = appWidgetId,
      listViewId = R.id.widget_plant_schedule_planting_list_view,
      emptyViewId = R.id.widget_plant_schedule_planting_list,
      plants = state.plantingThisMonth,
      monthNumber = state.monthNumber,
      palette = palette,
      isHarvest = false,
      itemTemplatePendingIntent = itemTemplateIntent,
    )
    bindScrollableColumnList(
      context = context,
      views = views,
      appWidgetId = appWidgetId,
      listViewId = R.id.widget_plant_schedule_harvest_list_view,
      emptyViewId = R.id.widget_plant_schedule_harvest_list,
      plants = state.harvestingThisMonth,
      monthNumber = state.monthNumber,
      palette = palette,
      isHarvest = true,
      itemTemplatePendingIntent = itemTemplateIntent,
    )

    views.setOnClickPendingIntent(R.id.widget_plant_schedule_header_badge, openMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_plant_schedule_header_text_container, openMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_plant_schedule_planting_bg, openMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_plant_schedule_planting_header_row, openMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_plant_schedule_planting_list, openMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_plant_schedule_harvest_bg, openMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_plant_schedule_harvest_header_row, openMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_plant_schedule_harvest_list, openMonthIntent)
    views.setOnClickPendingIntent(R.id.widget_plant_schedule_add_button, openSearchIntent)
    views.setOnClickPendingIntent(R.id.widget_plant_schedule_add_button_icon, openSearchIntent)
    views.setOnClickPendingIntent(
      R.id.widget_plant_schedule_prev_month,
      buildMonthStepBroadcastPendingIntent(context, appWidgetId, isNext = false),
    )
    views.setOnClickPendingIntent(
      R.id.widget_plant_schedule_next_month,
      buildMonthStepBroadcastPendingIntent(context, appWidgetId, isNext = true),
    )

    return views
  }

  /**
   * Schedules a non-wakeup [AlarmManager.RTC] update at the next local midnight so pinned widgets
   * automatically snap back to the current calendar month on every day and month rollover.
   */
  fun scheduleNextMidnightUpdate(
    context: Context?,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val appCtx = context?.applicationContext ?: context ?: return
    try {
      val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
      val nextMidnightMillis = CalendarMonth.nextDayMidnightMillis(nowMillis = nowMillis)
      val intent = Intent(appCtx, PlantScheduleWidgetProvider::class.java).apply {
        action = ACTION_WIDGET_MONTH_BOUNDARY
        setPackage(appCtx.packageName)
      }
      val pendingIntent = PendingIntent.getBroadcast(
        appCtx,
        REQUEST_CODE_MIDNIGHT_BOUNDARY_ALARM,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      alarmManager.setWindow(
        AlarmManager.RTC,
        nextMidnightMillis,
        60_000L,
        pendingIntent,
      )
    } catch (_: Throwable) {}
  }

  fun cancelMidnightUpdate(context: Context?) {
    val appCtx = context?.applicationContext ?: context ?: return
    try {
      val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
      val intent = Intent(appCtx, PlantScheduleWidgetProvider::class.java).apply {
        action = ACTION_WIDGET_MONTH_BOUNDARY
        setPackage(appCtx.packageName)
      }
      val pendingIntent = PendingIntent.getBroadcast(
        appCtx,
        REQUEST_CODE_MIDNIGHT_BOUNDARY_ALARM,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
      if (pendingIntent != null) {
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
      }
    } catch (_: Throwable) {}
  }

  /**
   * Handles a widget broadcast action for [PlantScheduleWidgetProvider].
   */
  fun handleWidgetAction(
    context: Context?,
    intent: Intent?,
    calendar: Calendar = Calendar.getInstance(),
  ): Boolean {
    val action = intent?.action ?: return false
    return when (action) {
      ACTION_WIDGET_REFRESH,
      ACTION_WIDGET_MONTH_BOUNDARY,
      Intent.ACTION_DATE_CHANGED,
      Intent.ACTION_BOOT_COMPLETED,
      Intent.ACTION_MY_PACKAGE_REPLACED -> {
        if (context != null) updateAllWidgets(context)
        true
      }
      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_TIMEZONE_CHANGED -> {
        clearManualMonthOverride(context)
        if (context != null) updateAllWidgets(context)
        true
      }
      ACTION_WIDGET_PREV_MONTH -> {
        stepSelectedMonth(context, delta = -1, calendar = calendar)
        if (context != null) updateAllWidgets(context)
        true
      }
      ACTION_WIDGET_NEXT_MONTH -> {
        stepSelectedMonth(context, delta = 1, calendar = calendar)
        if (context != null) updateAllWidgets(context)
        true
      }
      ACTION_WIDGET_SET_MONTH -> {
        val month = intent.getIntExtra(EXTRA_MONTH_NUMBER, -1)
        if (month in 1..12) {
          saveSelectedMonth(context, month, calendar = calendar)
          if (context != null) updateAllWidgets(context)
          true
        } else {
          false
        }
      }
      else -> false
    }
  }

  /**
   * Refreshes all pinned instances of [PlantScheduleWidgetProvider].
   */
  fun updateAllWidgets(context: Context?) {
    val appCtx = context?.applicationContext ?: context ?: return
    try {
      val manager = AppWidgetManager.getInstance(appCtx) ?: return
      val component = ComponentName(appCtx, PlantScheduleWidgetProvider::class.java)
      val widgetIds = try {
        manager.getAppWidgetIds(component) ?: IntArray(0)
      } catch (_: Throwable) {
        IntArray(0)
      }
      if (widgetIds.isEmpty()) return
      updatePlantScheduleWidgets(appCtx, manager, widgetIds)
    } catch (_: Throwable) {}
  }

  fun updatePlantScheduleWidgets(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    state: PlantScheduleWidgetState = resolveWidgetState(context),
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
    if (appWidgetIds.isNotEmpty()) {
      scheduleNextMidnightUpdate(context)
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      try {
        @Suppress("DEPRECATION")
        appWidgetManager.notifyAppWidgetViewDataChanged(
          appWidgetIds,
          R.id.widget_plant_schedule_planting_list_view,
        )
        @Suppress("DEPRECATION")
        appWidgetManager.notifyAppWidgetViewDataChanged(
          appWidgetIds,
          R.id.widget_plant_schedule_harvest_list_view,
        )
      } catch (_: Throwable) {}
    }
  }
}

@RequiresApi(Build.VERSION_CODES.S)
private object Api31PlantScheduleCollectionAdapter {
  fun setRemoteCollectionAdapter(
    context: Context,
    views: RemoteViews,
    listViewId: Int,
    plants: List<PlantItem>,
    monthNumber: Int,
    palette: ToolboxWidgetPalette,
    isHarvest: Boolean,
  ) {
    val builder = RemoteViews.RemoteCollectionItems.Builder()
      .setHasStableIds(true)
      .setViewTypeCount(1)
    plants.forEachIndexed { index, plant ->
      val itemViews = PlantScheduleWidgets.buildPlantListItemRemoteViews(
        context = context,
        plant = plant,
        monthNumber = monthNumber,
        palette = palette,
        isHarvest = isHarvest,
      )
      val itemId = PlantScheduleWidgets.computePlantListItemId(
        plant = plant,
        position = index,
        monthNumber = monthNumber,
        isHarvest = isHarvest,
        palette = palette,
      )
      builder.addItem(itemId, itemViews)
    }
    views.setRemoteAdapter(listViewId, builder.build())
  }
}

/**
 * Monthly Planting & Harvest Schedule Home Screen AppWidget for the Plants tool.
 */
class PlantScheduleWidgetProvider : AppWidgetProvider() {
  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    PlantScheduleWidgets.updatePlantScheduleWidgets(context, appWidgetManager, appWidgetIds)
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    PlantScheduleWidgets.updatePlantScheduleWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
  }

  override fun onDisabled(context: Context) {
    super.onDisabled(context)
    PlantScheduleWidgets.cancelMidnightUpdate(context)
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    val action = intent.action ?: return
    if (
      action.startsWith("dev.knoir.toolbox.plants.ACTION_") ||
      action == Intent.ACTION_TIME_CHANGED ||
      action == Intent.ACTION_TIMEZONE_CHANGED ||
      action == Intent.ACTION_DATE_CHANGED ||
      action == Intent.ACTION_BOOT_COMPLETED ||
      action == Intent.ACTION_MY_PACKAGE_REPLACED
    ) {
      PlantScheduleWidgets.handleWidgetAction(context, intent)
    }
  }
}

/**
 * [RemoteViewsService] that powers the scrollable Planting and Harvest [android.widget.ListView]s
 * inside [PlantScheduleWidgetProvider] on Android versions prior to API 31.
 */
class PlantScheduleWidgetRemoteViewsService : RemoteViewsService() {
  override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
    val isHarvest = PlantScheduleWidgets.parseColumnIsHarvest(intent)
    return PlantScheduleWidgetRemoteViewsFactory(
      context = applicationContext,
      isHarvest = isHarvest,
    )
  }
}

internal class PlantScheduleWidgetRemoteViewsFactory(
  private val context: Context,
  private val isHarvest: Boolean,
  private val repositoryProvider: () -> PlantScheduleRepository? = {
    SharedPreferencesPlantScheduleRepository(context)
  },
) : RemoteViewsService.RemoteViewsFactory {

  private var plants: List<PlantItem> = emptyList()
  private var monthNumber: Int = CalendarMonth.currentMonthNumber()
  private var palette: ToolboxWidgetPalette = TodoListWidgets.resolveWidgetPalette(context)

  override fun onCreate() {
    reloadPlants()
  }

  override fun onDataSetChanged() {
    reloadPlants()
  }

  internal fun reloadPlants() {
    try {
      val state = PlantScheduleWidgets.resolveWidgetState(
        context = context,
        repository = repositoryProvider(),
      )
      monthNumber = state.monthNumber
      palette = state.palette
      plants = if (isHarvest) state.harvestingThisMonth else state.plantingThisMonth
    } catch (_: Throwable) {
      plants = emptyList()
    }
  }

  override fun onDestroy() {
    plants = emptyList()
  }

  override fun getCount(): Int = plants.size

  override fun getViewAt(position: Int): RemoteViews? {
    val plant = plants.getOrNull(position) ?: return null
    return PlantScheduleWidgets.buildPlantListItemRemoteViews(
      context = context,
      plant = plant,
      monthNumber = monthNumber,
      palette = palette,
      isHarvest = isHarvest,
    )
  }

  override fun getLoadingView(): RemoteViews {
    return RemoteViews(context.packageName, R.layout.widget_plant_schedule_list_item).apply {
      setTextViewText(R.id.widget_plant_schedule_item_bullet, "")
      setTextViewText(R.id.widget_plant_schedule_item_name, "")
    }
  }

  override fun getViewTypeCount(): Int = 1

  override fun getItemId(position: Int): Long {
    val plant = plants.getOrNull(position) ?: return position.toLong()
    return PlantScheduleWidgets.computePlantListItemId(
      plant = plant,
      position = position,
      monthNumber = monthNumber,
      isHarvest = isHarvest,
      palette = palette,
    )
  }

  override fun hasStableIds(): Boolean = true
}
