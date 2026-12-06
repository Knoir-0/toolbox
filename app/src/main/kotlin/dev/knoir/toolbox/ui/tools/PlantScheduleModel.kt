package dev.knoir.toolbox.ui.tools

import kotlinx.serialization.Serializable

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID

/**
 * Represents the 12 calendar months of the year (1 = January .. 12 = December).
 */
enum class CalendarMonth(
  val number: Int,
  val shortName: String,
  val narrowName: String,
  val fullName: String,
) {
  JANUARY(1, "Jan", "J", "January"),
  FEBRUARY(2, "Feb", "F", "February"),
  MARCH(3, "Mar", "M", "March"),
  APRIL(4, "Apr", "A", "April"),
  MAY(5, "May", "M", "May"),
  JUNE(6, "Jun", "J", "June"),
  JULY(7, "Jul", "J", "July"),
  AUGUST(8, "Aug", "A", "August"),
  SEPTEMBER(9, "Sep", "S", "September"),
  OCTOBER(10, "Oct", "O", "October"),
  NOVEMBER(11, "Nov", "N", "November"),
  DECEMBER(12, "Dec", "D", "December");

  val shortLabel: String
    get() = narrowName

  companion object {
    fun fromNumber(monthNumber: Int): CalendarMonth {
      return entries.firstOrNull { it.number == monthNumber } ?: JANUARY
    }

    fun currentMonthNumber(calendar: Calendar = Calendar.getInstance()): Int {
      return calendar.get(Calendar.MONTH) + 1
    }

    /**
     * Returns a calendar-day key (`YYYY-M-D`) used to scope temporary widget month browsing so
     * manual `<` / `>` overrides automatically expire at midnight and on every month rollover.
     */
    fun currentDaySlotKey(calendar: Calendar = Calendar.getInstance()): String {
      val year = calendar.get(Calendar.YEAR)
      val month = calendar.get(Calendar.MONTH) + 1
      val day = calendar.get(Calendar.DAY_OF_MONTH)
      return "$year-$month-$day"
    }

    /**
     * Returns the epoch timestamp of the next local midnight (`00:00:00.000` of the following day)
     * in [timeZone] strictly after [nowMillis].
     */
    fun nextDayMidnightMillis(
      nowMillis: Long = System.currentTimeMillis(),
      timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
      val cal = Calendar.getInstance(timeZone).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_MONTH, 1)
      }
      return cal.timeInMillis
    }
  }
}

/**
 * Categories of plants in the catalog and schedule.
 */
enum class PlantCategory(
  val displayName: String,
) {
  VEGETABLES("Vegetables"),
  LEAFY_GREENS("Leafy Greens"),
  ROOTS_AND_ALLIUMS("Roots & Alliums"),
  HERBS("Herbs"),
  FRUITS("Fruits & Berries"),
  FLOWERS("Flowers");

  val defaultIconType: PlantIconType
    get() = when (this) {
      VEGETABLES -> PlantIconType.TOMATO
      LEAFY_GREENS -> PlantIconType.LEAFY_GREEN
      ROOTS_AND_ALLIUMS -> PlantIconType.CARROT_ROOT
      HERBS -> PlantIconType.HERB_LEAF
      FRUITS -> PlantIconType.STRAWBERRY
      FLOWERS -> PlantIconType.FLOWER_BLOOM
    }
}

/**
 * Distinct botanical and produce icon types matching individual plant varieties.
 */
enum class PlantIconType {
  TOMATO,
  BELL_PEPPER,
  CHILI_PEPPER,
  CUCUMBER_SQUASH,
  PUMPKIN,
  PEA_POD,
  CORN,
  EGGPLANT,
  BROCCOLI,
  CABBAGE,
  STALK,
  ARTICHOKE_OKRA,
  LETTUCE_HEAD,
  LEAFY_GREEN,
  CARROT_ROOT,
  ROUND_ROOT,
  POTATO_TUBER,
  ALLIUM_BULB,
  SCALLION_LEEK,
  HERB_LEAF,
  HERB_NEEDLE,
  STRAWBERRY,
  MELON,
  BERRY,
  GRAPE,
  FLOWER_BLOOM,
}

/**
 * Represents the planting/harvesting state of a single month for a plant in the year view.
 * - [PLANTING] is highlighted using the active Theme color (`MaterialTheme.colorScheme.primary`).
 * - [HARVESTING] is highlighted using the active Accent color (`MaterialTheme.colorScheme.tertiary`).
 * - [BOTH] is highlighted using both Theme and Accent colors.
 */
enum class MonthActivityState {
  NONE,
  PLANTING,
  HARVESTING,
  BOTH,
}

/**
 * Represents a plant entry in the catalog or user's planting/harvest schedule.
 *
 * @property id Unique identifier for the plant.
 * @property name Common name of the plant (e.g., "Tomato").
 * @property scientificName Botanical/scientific name (e.g., "Solanum lycopersicum").
 * @property category Functional plant category.
 * @property plantingMonths Set of month numbers (1..12) suitable for planting/sowing.
 * @property harvestMonths Set of month numbers (1..12) suitable for harvesting/picking.
 * @property sunRequirement Sun exposure guidance (e.g., "Full Sun", "Partial Shade").
 * @property daysToMaturity Typical time from planting to harvest (e.g., "65–85 days").
 * @property spacing Recommended spacing between plants (e.g., "18–24 in").
 * @property notes Helpful growing and harvesting tips.
 * @property isCustom Whether this plant was created or customized by the user.
 */
@Serializable
data class PlantItem(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val scientificName: String = "",
  val category: PlantCategory = PlantCategory.VEGETABLES,
  val plantingMonths: Set<Int>,
  val harvestMonths: Set<Int>,
  val sunRequirement: String = "Full Sun",
  val daysToMaturity: String = "",
  val spacing: String = "",
  val notes: String = "",
  val isCustom: Boolean = false,
) {
  val normalizedPlantingMonths: Set<Int>
    get() = plantingMonths.filter { it in 1..12 }.toSortedSet()

  val normalizedHarvestMonths: Set<Int>
    get() = harvestMonths.filter { it in 1..12 }.toSortedSet()

  val iconType: PlantIconType
    get() = PlantScheduleEngine.resolvePlantIconType(this)

  fun isPlantingInMonth(month: Int): Boolean = month in normalizedPlantingMonths

  fun isHarvestingInMonth(month: Int): Boolean = month in normalizedHarvestMonths

  fun plantingSummary(): String = PlantScheduleEngine.formatMonthRanges(normalizedPlantingMonths)

  fun harvestSummary(): String = PlantScheduleEngine.formatMonthRanges(normalizedHarvestMonths)

  fun activityForMonth(month: Int): MonthActivityState {
    val planting = isPlantingInMonth(month)
    val harvesting = isHarvestingInMonth(month)
    return when {
      planting && harvesting -> MonthActivityState.BOTH
      planting -> MonthActivityState.PLANTING
      harvesting -> MonthActivityState.HARVESTING
      else -> MonthActivityState.NONE
    }
  }

  fun toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("scientificName", scientificName)
    put("category", category.name)
    val plantArr = JSONArray()
    normalizedPlantingMonths.forEach { plantArr.put(it) }
    put("plantingMonths", plantArr)
    val harvestArr = JSONArray()
    normalizedHarvestMonths.forEach { harvestArr.put(it) }
    put("harvestMonths", harvestArr)
    put("sunRequirement", sunRequirement)
    put("daysToMaturity", daysToMaturity)
    put("spacing", spacing)
    put("notes", notes)
    put("isCustom", isCustom)
  }

  companion object {
    fun fromJson(json: JSONObject): PlantItem {
      val plantingSet = mutableSetOf<Int>()
      val plantArr = json.optJSONArray("plantingMonths")
      if (plantArr != null) {
        for (i in 0 until plantArr.length()) {
          val m = plantArr.optInt(i, -1)
          if (m in 1..12) plantingSet.add(m)
        }
      }

      val harvestSet = mutableSetOf<Int>()
      val harvestArr = json.optJSONArray("harvestMonths")
      if (harvestArr != null) {
        for (i in 0 until harvestArr.length()) {
          val m = harvestArr.optInt(i, -1)
          if (m in 1..12) harvestSet.add(m)
        }
      }

      val categoryName = json.optString("category", PlantCategory.VEGETABLES.name)
      val category = try {
        PlantCategory.valueOf(categoryName)
      } catch (_: IllegalArgumentException) {
        PlantCategory.VEGETABLES
      }

      return PlantItem(
        id = json.optString("id", UUID.randomUUID().toString()),
        name = json.optString("name", ""),
        scientificName = json.optString("scientificName", ""),
        category = category,
        plantingMonths = plantingSet,
        harvestMonths = harvestSet,
        sunRequirement = json.optString("sunRequirement", "Full Sun"),
        daysToMaturity = json.optString("daysToMaturity", ""),
        spacing = json.optString("spacing", ""),
        notes = json.optString("notes", ""),
        isCustom = json.optBoolean("isCustom", false),
      )
    }
  }
}

/**
 * Repository interface for persisting scheduled plants and custom catalog entries.
 */
interface PlantScheduleRepository {
  fun loadScheduledPlants(): List<PlantItem>
  fun saveScheduledPlants(plants: List<PlantItem>)
  fun loadCustomPlants(): List<PlantItem>
  fun saveCustomPlants(plants: List<PlantItem>)
}

/**
 * In-memory implementation of [PlantScheduleRepository] for unit tests and Compose previews.
 */
class InMemoryPlantScheduleRepository(
  initialScheduledPlants: List<PlantItem> = emptyList(),
  initialCustomPlants: List<PlantItem> = emptyList(),
) : PlantScheduleRepository {
  private val scheduled = initialScheduledPlants.toMutableList()
  private val custom = initialCustomPlants.toMutableList()

  override fun loadScheduledPlants(): List<PlantItem> = scheduled.toList()

  override fun saveScheduledPlants(plants: List<PlantItem>) {
    scheduled.clear()
    scheduled.addAll(plants)
  }

  override fun loadCustomPlants(): List<PlantItem> = custom.toList()

  override fun saveCustomPlants(plants: List<PlantItem>) {
    custom.clear()
    custom.addAll(plants)
  }
}

/**
 * Android [SharedPreferences]-backed implementation of [PlantScheduleRepository].
 */
class SharedPreferencesPlantScheduleRepository(
  private val sharedPreferences: SharedPreferences,
  private val appContext: Context? = null,
) : PlantScheduleRepository {

  companion object {
    const val PREFS_NAME = "plant_schedule_preferences"
    const val KEY_SCHEDULED_PLANTS_JSON = "scheduled_plants_json"
    const val KEY_CUSTOM_PLANTS_JSON = "custom_plants_json"
  }

  constructor(context: Context) : this(
    sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    appContext = context.applicationContext ?: context,
  )

  override fun loadScheduledPlants(): List<PlantItem> {
    val raw = sharedPreferences.getString(KEY_SCHEDULED_PLANTS_JSON, null) ?: return emptyList()
    return parsePlantListJson(raw)
  }

  override fun saveScheduledPlants(plants: List<PlantItem>) {
    val array = JSONArray()
    plants.forEach { array.put(it.toJson()) }
    sharedPreferences.edit().putString(KEY_SCHEDULED_PLANTS_JSON, array.toString()).apply()
    PlantScheduleWidgets.updateAllWidgets(appContext)
  }

  override fun loadCustomPlants(): List<PlantItem> {
    val raw = sharedPreferences.getString(KEY_CUSTOM_PLANTS_JSON, null) ?: return emptyList()
    return parsePlantListJson(raw)
  }

  override fun saveCustomPlants(plants: List<PlantItem>) {
    val array = JSONArray()
    plants.forEach { array.put(it.toJson()) }
    sharedPreferences.edit().putString(KEY_CUSTOM_PLANTS_JSON, array.toString()).apply()
    PlantScheduleWidgets.updateAllWidgets(appContext)
  }

  private fun parsePlantListJson(raw: String): List<PlantItem> {
    return try {
      val array = JSONArray(raw)
      val list = mutableListOf<PlantItem>()
      for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i)
        if (obj != null) {
          val item = PlantItem.fromJson(obj)
          if (item.name.isNotBlank()) {
            list.add(item)
          }
        }
      }
      list
    } catch (_: Exception) {
      emptyList()
    }
  }
}

/**
 * Engine containing the built-in plant database, search logic, schedule mutations, and formatting helpers.
 */
object PlantScheduleEngine {

  data class PendingWidgetNavigationRequest(
    val monthNumber: Int? = null,
    val openCatalogSearch: Boolean = false,
    val requestId: Long = System.nanoTime(),
  )

  var pendingWidgetNavigationRequest by mutableStateOf<PendingWidgetNavigationRequest?>(null)
    private set

  fun requestWidgetNavigation(
    monthNumber: Int? = null,
    openCatalogSearch: Boolean = false,
  ) {
    pendingWidgetNavigationRequest = PendingWidgetNavigationRequest(
      monthNumber = monthNumber?.takeIf { it in 1..12 },
      openCatalogSearch = openCatalogSearch,
    )
  }

  fun consumePendingWidgetNavigationRequest(): PendingWidgetNavigationRequest? {
    val current = pendingWidgetNavigationRequest
    pendingWidgetNavigationRequest = null
    return current
  }

  val BUILT_IN_PLANTS: List<PlantItem> by lazy {
    ToolboxCatalogLoader.loadJsonResource("catalogs/plants_catalog.json")
  }

  /**
   * Searches a catalog of plants by [query] and optional [category].
   * Matches plant name, scientific name, category name, notes, and active month names.
   */
  fun searchPlants(
    catalog: List<PlantItem> = BUILT_IN_PLANTS,
    query: String,
    category: PlantCategory? = null,
  ): List<PlantItem> {
    val categoryFiltered = if (category != null) {
      catalog.filter { it.category == category }
    } else {
      catalog
    }
    val trimmed = query.trim()
    if (trimmed.isEmpty()) {
      return categoryFiltered
    }
    val lowerQuery = trimmed.lowercase()

    val matchingMonthNumbers = CalendarMonth.entries
      .filter {
        it.fullName.lowercase().startsWith(lowerQuery) ||
          it.shortName.lowercase() == lowerQuery
      }
      .map { it.number }
      .toSet()

    return categoryFiltered
      .filter { plant ->
        plant.name.lowercase().contains(lowerQuery) ||
          plant.scientificName.lowercase().contains(lowerQuery) ||
          plant.category.displayName.lowercase().contains(lowerQuery) ||
          plant.notes.lowercase().contains(lowerQuery) ||
          (matchingMonthNumbers.isNotEmpty() && (
            plant.normalizedPlantingMonths.any { it in matchingMonthNumbers } ||
              plant.normalizedHarvestMonths.any { it in matchingMonthNumbers }
          ))
      }
      .sortedWith(
        compareBy<PlantItem> { plant ->
          val lowerName = plant.name.lowercase()
          when {
            lowerName == lowerQuery -> 0
            lowerName.startsWith(lowerQuery) -> 1
            lowerName.split(" ").any { it.startsWith(lowerQuery) } -> 2
            lowerName.contains(lowerQuery) -> 3
            else -> 4
          }
        }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      )
  }

  /**
   * Adds [plant] to the user's [schedule]. If a plant with the same [PlantItem.id] already exists,
   * replaces it in-place with the updated [plant]; otherwise appends it.
   */
  fun addPlantToSchedule(
    schedule: List<PlantItem>,
    plant: PlantItem,
  ): List<PlantItem> {
    val existingIndex = schedule.indexOfFirst { it.id == plant.id }
    return if (existingIndex >= 0) {
      schedule.toMutableList().apply { set(existingIndex, plant) }.toList()
    } else {
      schedule + plant
    }
  }

  /**
   * Removes the plant with [plantId] from [schedule].
   */
  fun removePlantFromSchedule(
    schedule: List<PlantItem>,
    plantId: String,
  ): List<PlantItem> {
    return schedule.filter { it.id != plantId }
  }

  /**
   * Toggles the presence of [plant] in [schedule].
   */
  fun togglePlantInSchedule(
    schedule: List<PlantItem>,
    plant: PlantItem,
  ): List<PlantItem> {
    return if (schedule.any { it.id == plant.id }) {
      removePlantFromSchedule(schedule, plant.id)
    } else {
      addPlantToSchedule(schedule, plant)
    }
  }

  /**
   * Updates an existing plant in [schedule] by matching [PlantItem.id].
   */
  fun updateScheduledPlant(
    schedule: List<PlantItem>,
    updatedPlant: PlantItem,
  ): List<PlantItem> {
    return schedule.map { if (it.id == updatedPlant.id) updatedPlant else it }
  }

  /**
   * Filters [schedule] by the given plant [category], returning all scheduled plants when [category] is null.
   */
  fun filterScheduleByCategory(
    schedule: List<PlantItem>,
    category: PlantCategory?,
  ): List<PlantItem> {
    return if (category == null) {
      schedule
    } else {
      schedule.filter { it.category == category }
    }
  }

  /**
   * Returns a pair of lists `(plantingInMonth, harvestingInMonth)` for the given [month] (1..12).
   */
  fun getPlantsForMonth(
    schedule: List<PlantItem>,
    month: Int,
  ): Pair<List<PlantItem>, List<PlantItem>> {
    val planting = schedule.filter { it.isPlantingInMonth(month) }
    val harvesting = schedule.filter { it.isHarvestingInMonth(month) }
    return planting to harvesting
  }

  fun plantsForPlantingInMonth(
    schedule: List<PlantItem>,
    month: Int,
  ): List<PlantItem> = schedule.filter { it.isPlantingInMonth(month) }

  fun plantsForHarvestInMonth(
    schedule: List<PlantItem>,
    month: Int,
  ): List<PlantItem> = schedule.filter { it.isHarvestingInMonth(month) }

  /**
   * Formats a set of month numbers (1..12) into compact human-readable ranges (e.g. "Mar–May" or "Mar–Apr, Aug–Sep").
   */
  fun formatMonthRanges(months: Set<Int>): String {
    val sorted = months.filter { it in 1..12 }.sorted()
    if (sorted.isEmpty()) return "None"
    if (sorted.size == 12) return "Year-round (Jan–Dec)"

    val ranges = mutableListOf<IntRange>()
    var rangeStart = sorted.first()
    var prev = rangeStart

    for (i in 1 until sorted.size) {
      val current = sorted[i]
      if (current == prev + 1) {
        prev = current
      } else {
        ranges.add(rangeStart..prev)
        rangeStart = current
        prev = current
      }
    }
    ranges.add(rangeStart..prev)

    return ranges.joinToString(", ") { range ->
      val startName = CalendarMonth.fromNumber(range.first).shortName
      val endName = CalendarMonth.fromNumber(range.last).shortName
      if (range.first == range.last) {
        startName
      } else {
        "$startName–$endName"
      }
    }
  }

  private val PLANT_ID_ICON_MAP: Map<String, PlantIconType> = mapOf(
    // Vegetables
    "tomato" to PlantIconType.TOMATO,
    "cherry_tomato" to PlantIconType.TOMATO,
    "tomatillo" to PlantIconType.TOMATO,
    "peppers" to PlantIconType.BELL_PEPPER,
    "sweet_peppers" to PlantIconType.BELL_PEPPER,
    "bell_pepper" to PlantIconType.BELL_PEPPER,
    "banana_pepper" to PlantIconType.CHILI_PEPPER,
    "shishito_pepper" to PlantIconType.CHILI_PEPPER,
    "poblano_pepper" to PlantIconType.CHILI_PEPPER,
    "anaheim_pepper" to PlantIconType.CHILI_PEPPER,
    "jalapeno_pepper" to PlantIconType.CHILI_PEPPER,
    "serrano_pepper" to PlantIconType.CHILI_PEPPER,
    "cayenne_pepper" to PlantIconType.CHILI_PEPPER,
    "habanero_pepper" to PlantIconType.CHILI_PEPPER,
    "thai_chili_pepper" to PlantIconType.CHILI_PEPPER,
    "cucumber" to PlantIconType.CUCUMBER_SQUASH,
    "zucchini" to PlantIconType.CUCUMBER_SQUASH,
    "yellow_squash" to PlantIconType.CUCUMBER_SQUASH,
    "spaghetti_squash" to PlantIconType.CUCUMBER_SQUASH,
    "pumpkin" to PlantIconType.PUMPKIN,
    "butternut_squash" to PlantIconType.PUMPKIN,
    "acorn_squash" to PlantIconType.PUMPKIN,
    "green_beans" to PlantIconType.PEA_POD,
    "snap_peas" to PlantIconType.PEA_POD,
    "edamame" to PlantIconType.PEA_POD,
    "lima_beans" to PlantIconType.PEA_POD,
    "sweet_corn" to PlantIconType.CORN,
    "eggplant" to PlantIconType.EGGPLANT,
    "broccoli" to PlantIconType.BROCCOLI,
    "cauliflower" to PlantIconType.BROCCOLI,
    "cabbage" to PlantIconType.CABBAGE,
    "brussels_sprouts" to PlantIconType.CABBAGE,
    "kohlrabi" to PlantIconType.CABBAGE,
    "asparagus" to PlantIconType.STALK,
    "celery" to PlantIconType.STALK,
    "fennel" to PlantIconType.STALK,
    "okra" to PlantIconType.ARTICHOKE_OKRA,
    "artichoke" to PlantIconType.ARTICHOKE_OKRA,

    // Leafy Greens
    "lettuce" to PlantIconType.LETTUCE_HEAD,
    "bok_choy" to PlantIconType.LETTUCE_HEAD,
    "endive" to PlantIconType.LETTUCE_HEAD,
    "radicchio" to PlantIconType.LETTUCE_HEAD,
    "tatsoi" to PlantIconType.LETTUCE_HEAD,
    "spinach" to PlantIconType.LEAFY_GREEN,
    "kale" to PlantIconType.LEAFY_GREEN,
    "swiss_chard" to PlantIconType.LEAFY_GREEN,
    "arugula" to PlantIconType.LEAFY_GREEN,
    "collard_greens" to PlantIconType.LEAFY_GREEN,
    "mustard_greens" to PlantIconType.LEAFY_GREEN,
    "watercress" to PlantIconType.LEAFY_GREEN,

    // Roots & Alliums
    "carrot" to PlantIconType.CARROT_ROOT,
    "parsnip" to PlantIconType.CARROT_ROOT,
    "daikon_radish" to PlantIconType.CARROT_ROOT,
    "radish" to PlantIconType.ROUND_ROOT,
    "beet" to PlantIconType.ROUND_ROOT,
    "turnip" to PlantIconType.ROUND_ROOT,
    "rutabaga" to PlantIconType.ROUND_ROOT,
    "potato" to PlantIconType.POTATO_TUBER,
    "sweet_potato" to PlantIconType.POTATO_TUBER,
    "ginger" to PlantIconType.POTATO_TUBER,
    "onion" to PlantIconType.ALLIUM_BULB,
    "garlic" to PlantIconType.ALLIUM_BULB,
    "shallot" to PlantIconType.ALLIUM_BULB,
    "scallion" to PlantIconType.SCALLION_LEEK,
    "leek" to PlantIconType.SCALLION_LEEK,

    // Herbs
    "basil" to PlantIconType.HERB_LEAF,
    "cilantro" to PlantIconType.HERB_LEAF,
    "parsley" to PlantIconType.HERB_LEAF,
    "mint" to PlantIconType.HERB_LEAF,
    "oregano" to PlantIconType.HERB_LEAF,
    "sage" to PlantIconType.HERB_LEAF,
    "lemon_balm" to PlantIconType.HERB_LEAF,
    "marjoram" to PlantIconType.HERB_LEAF,
    "rosemary" to PlantIconType.HERB_NEEDLE,
    "thyme" to PlantIconType.HERB_NEEDLE,
    "dill" to PlantIconType.HERB_NEEDLE,
    "chives" to PlantIconType.HERB_NEEDLE,
    "lemongrass" to PlantIconType.HERB_NEEDLE,
    "tarragon" to PlantIconType.HERB_NEEDLE,
    "lavender" to PlantIconType.FLOWER_BLOOM,
    "chamomile" to PlantIconType.FLOWER_BLOOM,

    // Fruits & Berries
    "strawberry" to PlantIconType.STRAWBERRY,
    "watermelon" to PlantIconType.MELON,
    "cantaloupe" to PlantIconType.MELON,
    "honeydew_melon" to PlantIconType.MELON,
    "blueberry" to PlantIconType.BERRY,
    "raspberry" to PlantIconType.BERRY,
    "blackberry" to PlantIconType.BERRY,
    "ground_cherry" to PlantIconType.BERRY,
    "fig" to PlantIconType.BERRY,
    "grape" to PlantIconType.GRAPE,
    "rhubarb" to PlantIconType.STALK,

    // Flowers
    "sunflower" to PlantIconType.FLOWER_BLOOM,
    "marigold" to PlantIconType.FLOWER_BLOOM,
    "zinnia" to PlantIconType.FLOWER_BLOOM,
    "nasturtium" to PlantIconType.FLOWER_BLOOM,
    "cosmos" to PlantIconType.FLOWER_BLOOM,
    "calendula" to PlantIconType.FLOWER_BLOOM,
    "dahlia" to PlantIconType.FLOWER_BLOOM,
    "sweet_pea_flower" to PlantIconType.FLOWER_BLOOM,
    "snapdragon" to PlantIconType.FLOWER_BLOOM,
    "borage" to PlantIconType.FLOWER_BLOOM,
    "echinacea" to PlantIconType.FLOWER_BLOOM,
    "poppy" to PlantIconType.FLOWER_BLOOM,
  )

  /**
   * Resolves the most specific [PlantIconType] for a built-in or custom [PlantItem]
   * based on its ID, common/scientific name keywords, and category fallback.
   */
  fun resolvePlantIconType(plant: PlantItem): PlantIconType {
    PLANT_ID_ICON_MAP[plant.id]?.let { return it }

    val text = "${plant.name} ${plant.scientificName}".lowercase()
    return when {
      text.contains("sweet pea") && plant.category == PlantCategory.FLOWERS -> PlantIconType.FLOWER_BLOOM
      text.contains("tomato") || text.contains("tomatillo") || text.contains("lycopersicum") -> PlantIconType.TOMATO
      text.contains("bell pepper") || text.contains("sweet pepper") || text.contains("peppers") -> PlantIconType.BELL_PEPPER
      text.contains("chili") || text.contains("chile") || text.contains("jalap") ||
        text.contains("habanero") || text.contains("cayenne") || text.contains("serrano") ||
        text.contains("poblano") || text.contains("anaheim") || text.contains("shishito") ||
        text.contains("banana pepper") || text.contains("pepper") || text.contains("capsicum") -> PlantIconType.CHILI_PEPPER
      text.contains("pumpkin") || text.contains("butternut") || text.contains("acorn squash") ||
        text.contains("gourd") -> PlantIconType.PUMPKIN
      text.contains("cucumber") || text.contains("zucchini") || text.contains("squash") ||
        text.contains("courgette") -> PlantIconType.CUCUMBER_SQUASH
      text.contains("bean") || text.contains("pea") || text.contains("edamame") ||
        text.contains("soybean") || text.contains("lentil") -> PlantIconType.PEA_POD
      text.contains("corn") || text.contains("maize") || text.contains("zea mays") -> PlantIconType.CORN
      text.contains("eggplant") || text.contains("aubergine") || text.contains("melongena") -> PlantIconType.EGGPLANT
      text.contains("broccoli") || text.contains("cauliflower") || text.contains("romanesco") -> PlantIconType.BROCCOLI
      text.contains("cabbage") || text.contains("brussels") || text.contains("kohlrabi") -> PlantIconType.CABBAGE
      text.contains("asparagus") || text.contains("celery") || text.contains("fennel") ||
        text.contains("rhubarb") -> PlantIconType.STALK
      text.contains("artichoke") || text.contains("okra") -> PlantIconType.ARTICHOKE_OKRA
      text.contains("lettuce") || text.contains("bok choy") || text.contains("pak choi") ||
        text.contains("endive") || text.contains("escarole") || text.contains("radicchio") ||
        text.contains("tatsoi") -> PlantIconType.LETTUCE_HEAD
      text.contains("spinach") || text.contains("kale") || text.contains("chard") ||
        text.contains("arugula") || text.contains("collard") || text.contains("mustard") ||
        text.contains("watercress") || text.contains("sorrel") -> PlantIconType.LEAFY_GREEN
      text.contains("carrot") || text.contains("parsnip") || text.contains("daikon") ||
        text.contains("salsify") -> PlantIconType.CARROT_ROOT
      text.contains("radish") || text.contains("beet") || text.contains("turnip") ||
        text.contains("rutabaga") || text.contains("celeriac") -> PlantIconType.ROUND_ROOT
      text.contains("potato") || text.contains("yam") || text.contains("ginger") ||
        text.contains("turmeric") || text.contains("taro") -> PlantIconType.POTATO_TUBER
      text.contains("scallion") || text.contains("green onion") || text.contains("spring onion") ||
        text.contains("leek") -> PlantIconType.SCALLION_LEEK
      text.contains("onion") || text.contains("garlic") || text.contains("shallot") ||
        text.contains("allium") -> PlantIconType.ALLIUM_BULB
      text.contains("rosemary") || text.contains("thyme") || text.contains("dill") ||
        text.contains("chive") || text.contains("lemongrass") || text.contains("tarragon") -> PlantIconType.HERB_NEEDLE
      text.contains("basil") || text.contains("cilantro") || text.contains("coriander") ||
        text.contains("parsley") || text.contains("mint") || text.contains("oregano") ||
        text.contains("sage") || text.contains("lemon balm") || text.contains("marjoram") ||
        text.contains("stevia") -> PlantIconType.HERB_LEAF
      text.contains("strawberry") || text.contains("fragaria") -> PlantIconType.STRAWBERRY
      text.contains("melon") || text.contains("watermelon") || text.contains("cantaloupe") ||
        text.contains("honeydew") -> PlantIconType.MELON
      text.contains("grape") || text.contains("vitis") -> PlantIconType.GRAPE
      text.contains("berry") || text.contains("blueberry") || text.contains("raspberry") ||
        text.contains("blackberry") || text.contains("currant") || text.contains("cherry") ||
        text.contains("fig") -> PlantIconType.BERRY
      text.contains("flower") || text.contains("sunflower") || text.contains("marigold") ||
        text.contains("zinnia") || text.contains("nasturtium") || text.contains("cosmos") ||
        text.contains("calendula") || text.contains("dahlia") || text.contains("snapdragon") ||
        text.contains("borage") || text.contains("echinacea") || text.contains("coneflower") ||
        text.contains("poppy") || text.contains("lavender") || text.contains("chamomile") ||
        text.contains("rose") || text.contains("tulip") || text.contains("daisy") ||
        text.contains("petunia") || text.contains("pansy") || text.contains("peony") -> PlantIconType.FLOWER_BLOOM
      else -> plant.category.defaultIconType
    }
  }

  /**
   * Merges user-created and customized built-in plants over [builtIn] without duplicate IDs,
   * preserving edits to built-in plants across catalog browsing and schedule toggles.
   */
  fun mergeCatalogPlants(
    builtIn: List<PlantItem> = BUILT_IN_PLANTS,
    customPlants: List<PlantItem>,
    scheduledPlants: List<PlantItem> = emptyList(),
  ): List<PlantItem> {
    val builtInIds = builtIn.asSequence().map { it.id }.toSet()
    val overridesById = LinkedHashMap<String, PlantItem>()
    for (plant in scheduledPlants) {
      if (plant.id in builtInIds) {
        overridesById[plant.id] = plant
      }
    }
    for (plant in customPlants) {
      if (plant.id in builtInIds) {
        overridesById[plant.id] = plant
      }
    }
    val standaloneCustom = customPlants
      .filter { it.id !in builtInIds }
      .distinctBy { it.id }
    val mergedBuiltIn = builtIn.map { overridesById[it.id] ?: it }
    return standaloneCustom + mergedBuiltIn
  }
}
