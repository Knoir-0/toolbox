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
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Represents the meal periods of the day (Breakfast, Lunch, Dinner),
 * used for time-of-day recipe suggestions at the top of the Recipes screen.
 */
enum class MealTimeOfDay(
    val displayName: String,
    val timeWindowLabel: String,
    val primaryCategories: Set<RecipeCategory>,
    val secondaryCategories: Set<RecipeCategory>
) {
    BREAKFAST(
        displayName = "Breakfast",
        timeWindowLabel = "Morning • 5 AM – 11 AM",
        primaryCategories = setOf(RecipeCategory.BREAKFAST),
        secondaryCategories = setOf(
            RecipeCategory.BAKING_AND_DESSERTS,
            RecipeCategory.SAUCES_AND_DRINKS
        )
    ),
    LUNCH(
        displayName = "Lunch",
        timeWindowLabel = "Midday • 11 AM – 4 PM",
        primaryCategories = setOf(
            RecipeCategory.SOUPS_AND_SALADS,
            RecipeCategory.SIDES_AND_SNACKS,
            RecipeCategory.PASTA_AND_GRAINS
        ),
        secondaryCategories = setOf(
            RecipeCategory.MAINS,
            RecipeCategory.SAUCES_AND_DRINKS
        )
    ),
    DINNER(
        displayName = "Dinner",
        timeWindowLabel = "Evening • 4 PM – Late",
        primaryCategories = setOf(
            RecipeCategory.MAINS,
            RecipeCategory.PASTA_AND_GRAINS,
            RecipeCategory.SOUPS_AND_SALADS
        ),
        secondaryCategories = setOf(
            RecipeCategory.SIDES_AND_SNACKS,
            RecipeCategory.BAKING_AND_DESSERTS
        )
    );

    fun previous(): MealTimeOfDay = when (this) {
        BREAKFAST -> DINNER
        LUNCH -> BREAKFAST
        DINNER -> LUNCH
    }

    fun next(): MealTimeOfDay = when (this) {
        BREAKFAST -> LUNCH
        LUNCH -> DINNER
        DINNER -> BREAKFAST
    }

    companion object {
        fun fromHourOfDay(hourOfDay: Int): MealTimeOfDay {
            val normalized = ((hourOfDay % 24) + 24) % 24
            return when (normalized) {
                in 5..10 -> BREAKFAST
                in 11..15 -> LUNCH
                else -> DINNER
            }
        }

        fun current(calendar: Calendar = Calendar.getInstance()): MealTimeOfDay {
            return fromHourOfDay(calendar.get(Calendar.HOUR_OF_DAY))
        }

        fun fromNameOrNull(raw: String?): MealTimeOfDay? {
            val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            return entries.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        }

        /**
         * Computes a unique slot key (`YYYY-MM-DD_MEAL`) for the active meal-time window of [calendar].
         * Because Dinner spans 4:00 PM through 4:59 AM the next morning, hours `0..4` belong to the
         * Dinner window that began at 4:00 PM on the preceding calendar day.
         */
        fun currentWindowSlotKey(calendar: Calendar = Calendar.getInstance()): String {
            val slotCal = (calendar.clone() as Calendar)
            val hour = ((slotCal.get(Calendar.HOUR_OF_DAY) % 24) + 24) % 24
            val meal = fromHourOfDay(hour)
            if (hour in 0..4) {
                slotCal.add(Calendar.DAY_OF_YEAR, -1)
            }
            val year = slotCal.get(Calendar.YEAR)
            val month = slotCal.get(Calendar.MONTH) + 1
            val day = slotCal.get(Calendar.DAY_OF_MONTH)
            return String.format(Locale.US, "%04d-%02d-%02d_%s", year, month, day, meal.name)
        }

        /**
         * Computes the epoch millis of the next automatic meal-time transition (`5:00 AM` Breakfast,
         * `11:00 AM` Lunch, or `4:00 PM` Dinner) strictly after [nowMillis].
         */
        fun nextTransitionTimeMillis(
            nowMillis: Long = System.currentTimeMillis(),
            timeZone: TimeZone = TimeZone.getDefault()
        ): Long {
            val cal = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
            }
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val nextBoundaryCal = (cal.clone() as Calendar).apply {
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                when {
                    hour < 5 -> set(Calendar.HOUR_OF_DAY, 5)
                    hour < 11 -> set(Calendar.HOUR_OF_DAY, 11)
                    hour < 16 -> set(Calendar.HOUR_OF_DAY, 16)
                    else -> {
                        add(Calendar.DAY_OF_YEAR, 1)
                        set(Calendar.HOUR_OF_DAY, 5)
                    }
                }
            }
            val candidate = nextBoundaryCal.timeInMillis
            return if (candidate > nowMillis) candidate else nowMillis + 60_000L
        }
    }
}

data class MealTimeSuggestionsResult(
    val mealTime: MealTimeOfDay,
    val recipes: List<RecipeItem>,
    val isFromFavorites: Boolean
)

enum class RecipeCategory(val displayName: String) {
    BREAKFAST("Breakfast"),
    MAINS("Mains & Dinner"),
    PASTA_AND_GRAINS("Pasta & Grains"),
    SOUPS_AND_SALADS("Soups & Salads"),
    SIDES_AND_SNACKS("Sides & Snacks"),
    BAKING_AND_DESSERTS("Baking & Desserts"),
    SAUCES_AND_DRINKS("Sauces & Drinks")
}

enum class RecipeDifficulty(val displayName: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

@Serializable
data class RecipeItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: RecipeCategory,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val servings: Int,
    val difficulty: RecipeDifficulty = RecipeDifficulty.EASY,
    val ingredients: List<String>,
    val instructions: List<String>,
    val tags: Set<String> = emptySet(),
    val notes: String = "",
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false
) {
    val totalTimeMinutes: Int
        get() = prepTimeMinutes.coerceAtLeast(0) + cookTimeMinutes.coerceAtLeast(0)

    fun formattedPrepTime(): String = RecipeBookEngine.formatDurationMinutes(prepTimeMinutes)

    fun formattedCookTime(): String = RecipeBookEngine.formatDurationMinutes(cookTimeMinutes)

    fun formattedTotalTime(): String = RecipeBookEngine.formatDurationMinutes(totalTimeMinutes)

    fun scaledIngredients(targetServings: Int): List<String> {
        val safeTarget = targetServings.coerceIn(1, 100)
        val safeBase = servings.coerceAtLeast(1)
        if (safeTarget == safeBase) return ingredients
        return ingredients.map { line ->
            RecipeBookEngine.scaleIngredientLine(line, safeBase, safeTarget)
        }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("subtitle", subtitle)
        put("category", category.name)
        put("prepTimeMinutes", prepTimeMinutes)
        put("cookTimeMinutes", cookTimeMinutes)
        put("servings", servings)
        put("difficulty", difficulty.name)
        put("ingredients", JSONArray(ingredients))
        put("instructions", JSONArray(instructions))
        put("tags", JSONArray(tags.toList()))
        put("notes", notes)
        put("isFavorite", isFavorite)
        put("isCustom", isCustom)
    }

    companion object {
        fun fromJson(obj: JSONObject): RecipeItem {
            val categoryStr = obj.optString("category", RecipeCategory.MAINS.name)
            val category = try {
                RecipeCategory.valueOf(categoryStr)
            } catch (_: IllegalArgumentException) {
                RecipeCategory.MAINS
            }
            val difficultyStr = obj.optString("difficulty", RecipeDifficulty.EASY.name)
            val difficulty = try {
                RecipeDifficulty.valueOf(difficultyStr)
            } catch (_: IllegalArgumentException) {
                RecipeDifficulty.EASY
            }
            val ingredientsArray = obj.optJSONArray("ingredients")
            val ingredients = mutableListOf<String>()
            if (ingredientsArray != null) {
                for (i in 0 until ingredientsArray.length()) {
                    val item = ingredientsArray.optString(i).trim()
                    if (item.isNotEmpty()) ingredients.add(item)
                }
            }
            val instructionsArray = obj.optJSONArray("instructions")
            val instructions = mutableListOf<String>()
            if (instructionsArray != null) {
                for (i in 0 until instructionsArray.length()) {
                    val step = instructionsArray.optString(i).trim()
                    if (step.isNotEmpty()) instructions.add(step)
                }
            }
            val tagsArray = obj.optJSONArray("tags")
            val tags = mutableSetOf<String>()
            if (tagsArray != null) {
                for (i in 0 until tagsArray.length()) {
                    val tag = tagsArray.optString(i).trim()
                    if (tag.isNotEmpty()) tags.add(tag)
                }
            }
            return RecipeItem(
                id = obj.optString("id", "recipe_${System.currentTimeMillis()}"),
                name = obj.optString("name", "Untitled Recipe"),
                subtitle = obj.optString("subtitle", "Homemade"),
                category = category,
                prepTimeMinutes = obj.optInt("prepTimeMinutes", 10).coerceAtLeast(0),
                cookTimeMinutes = obj.optInt("cookTimeMinutes", 15).coerceAtLeast(0),
                servings = obj.optInt("servings", 4).coerceAtLeast(1),
                difficulty = difficulty,
                ingredients = ingredients,
                instructions = instructions,
                tags = tags,
                notes = obj.optString("notes", ""),
                isFavorite = obj.optBoolean("isFavorite", false),
                isCustom = obj.optBoolean("isCustom", false)
            )
        }
    }
}

interface RecipeBookRepository {
    fun getSavedRecipes(): List<RecipeItem>
    fun saveSavedRecipes(recipes: List<RecipeItem>)
    fun getCustomCatalogRecipes(): List<RecipeItem>
    fun saveCustomCatalogRecipes(recipes: List<RecipeItem>)
}

class InMemoryRecipeBookRepository(
    initialSaved: List<RecipeItem> = emptyList(),
    initialCustomCatalog: List<RecipeItem> = emptyList()
) : RecipeBookRepository {
    private var savedRecipes: List<RecipeItem> = initialSaved
    private var customCatalog: List<RecipeItem> = initialCustomCatalog

    override fun getSavedRecipes(): List<RecipeItem> = savedRecipes

    override fun saveSavedRecipes(recipes: List<RecipeItem>) {
        savedRecipes = recipes
    }

    override fun getCustomCatalogRecipes(): List<RecipeItem> = customCatalog

    override fun saveCustomCatalogRecipes(recipes: List<RecipeItem>) {
        customCatalog = recipes
    }
}

class SharedPreferencesRecipeBookRepository(context: Context) : RecipeBookRepository {
    private val appContext: Context = context.applicationContext ?: context
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getSavedRecipes(): List<RecipeItem> {
        val raw = prefs.getString(KEY_SAVED_RECIPES, null) ?: return emptyList()
        return parseRecipeListJson(raw)
    }

    override fun saveSavedRecipes(recipes: List<RecipeItem>) {
        val arr = JSONArray()
        recipes.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_SAVED_RECIPES, arr.toString()).apply()
        RecipeBookWidgets.updateAllWidgets(appContext)
    }

    override fun getCustomCatalogRecipes(): List<RecipeItem> {
        val raw = prefs.getString(KEY_CUSTOM_RECIPES, null) ?: return emptyList()
        return parseRecipeListJson(raw)
    }

    override fun saveCustomCatalogRecipes(recipes: List<RecipeItem>) {
        val arr = JSONArray()
        recipes.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_CUSTOM_RECIPES, arr.toString()).apply()
        RecipeBookWidgets.updateAllWidgets(appContext)
    }

    companion object {
        const val PREFS_NAME = "recipe_book_prefs"
        private const val KEY_SAVED_RECIPES = "saved_recipes_json"
        private const val KEY_CUSTOM_RECIPES = "custom_recipes_json"

        fun parseRecipeListJson(raw: String): List<RecipeItem> {
            return try {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(RecipeItem.fromJson(obj))
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

object RecipeBookEngine {

    data class PendingWidgetNavigationRequest(
        val mealTime: MealTimeOfDay? = null,
        val openRecipeId: String? = null,
        val openCatalogSearch: Boolean = false,
        val requestId: Long = System.nanoTime()
    )

    var pendingWidgetNavigationRequest by mutableStateOf<PendingWidgetNavigationRequest?>(null)
        private set

    fun requestWidgetNavigation(
        mealTime: MealTimeOfDay? = null,
        openRecipeId: String? = null,
        openCatalogSearch: Boolean = false
    ) {
        pendingWidgetNavigationRequest = PendingWidgetNavigationRequest(
            mealTime = mealTime,
            openRecipeId = openRecipeId?.trim()?.takeIf { it.isNotEmpty() },
            openCatalogSearch = openCatalogSearch
        )
    }

    fun consumePendingWidgetNavigationRequest(): PendingWidgetNavigationRequest? {
        val current = pendingWidgetNavigationRequest
        pendingWidgetNavigationRequest = null
        return current
    }

    val BUILT_IN_RECIPES: List<RecipeItem> by lazy {
        ToolboxCatalogLoader.loadJsonResource("catalogs/recipes_catalog.json")
    }

    fun formatDurationMinutes(minutes: Int): String {
        val safeMinutes = minutes.coerceAtLeast(0)
        if (safeMinutes == 0) return "0 min"
        val hours = safeMinutes / 60
        val rem = safeMinutes % 60
        return when {
            hours == 0 -> "$rem min"
            rem == 0 -> "${hours}h"
            else -> "${hours}h ${rem}m"
        }
    }

    /**
     * Searches the recipe catalog by query and optional category filter.
     * Matches recipe name, subtitle/cuisine, category displayName, ingredients, tags, difficulty, and notes.
     * Ranks exact name matches first, name prefix matches second, word-prefix matches third,
     * name substring matches fourth, and remaining matches alphabetically by name.
     */
    fun searchRecipes(
        catalog: List<RecipeItem>,
        query: String,
        category: RecipeCategory? = null
    ): List<RecipeItem> {
        val q = query.trim().lowercase(Locale.US)
        val filteredByCategory = if (category != null) {
            catalog.filter { it.category == category }
        } else {
            catalog
        }
        if (q.isEmpty()) return filteredByCategory

        return filteredByCategory.filter { recipe ->
            recipe.name.lowercase(Locale.US).contains(q) ||
                recipe.subtitle.lowercase(Locale.US).contains(q) ||
                recipe.category.displayName.lowercase(Locale.US).contains(q) ||
                recipe.difficulty.displayName.lowercase(Locale.US).contains(q) ||
                recipe.ingredients.any { it.lowercase(Locale.US).contains(q) } ||
                recipe.tags.any { it.lowercase(Locale.US).contains(q) } ||
                recipe.notes.lowercase(Locale.US).contains(q)
        }.sortedWith(
            compareBy<RecipeItem> { recipe ->
                val lowerName = recipe.name.lowercase(Locale.US)
                val lowerSubtitle = recipe.subtitle.lowercase(Locale.US)
                when {
                    lowerName == q -> 0
                    lowerName.startsWith(q) -> 1
                    lowerName.split(" ").any { it.startsWith(q) } -> 2
                    lowerName.contains(q) -> 3
                    lowerSubtitle.contains(q) -> 4
                    else -> 5
                }
            }.thenBy { it.name }
        )
    }

    fun addRecipeToBook(
        currentSaved: List<RecipeItem>,
        recipe: RecipeItem
    ): List<RecipeItem> {
        if (currentSaved.any { it.id == recipe.id }) return currentSaved
        return currentSaved + recipe
    }

    fun removeRecipeFromBook(
        currentSaved: List<RecipeItem>,
        recipeId: String
    ): List<RecipeItem> {
        return currentSaved.filterNot { it.id == recipeId }
    }

    fun toggleRecipeInBook(
        currentSaved: List<RecipeItem>,
        recipe: RecipeItem
    ): List<RecipeItem> {
        return if (currentSaved.any { it.id == recipe.id }) {
            removeRecipeFromBook(currentSaved, recipe.id)
        } else {
            addRecipeToBook(currentSaved, recipe)
        }
    }

    fun updateSavedRecipe(
        currentSaved: List<RecipeItem>,
        updatedRecipe: RecipeItem
    ): List<RecipeItem> {
        return currentSaved.map { if (it.id == updatedRecipe.id) updatedRecipe else it }
    }

    /**
     * Merges user-created and user-edited recipes ([customCatalog] and [savedRecipes]) over
     * [builtIn] by ID so customized built-in recipes replace their stock definitions without
     * duplicating IDs and retain customizations across unfavorite/re-favorite cycles.
     */
    fun mergeCatalogRecipes(
        builtIn: List<RecipeItem> = BUILT_IN_RECIPES,
        customCatalog: List<RecipeItem>,
        savedRecipes: List<RecipeItem> = emptyList()
    ): List<RecipeItem> {
        val overridesById = LinkedHashMap<String, RecipeItem>()
        for (item in customCatalog) {
            overridesById[item.id] = item
        }
        for (item in savedRecipes) {
            overridesById[item.id] = item
        }
        val builtInIds = builtIn.mapTo(HashSet()) { it.id }
        val mergedBuiltIn = builtIn.map { base -> overridesById[base.id] ?: base }
        val extraCustom = ArrayList<RecipeItem>()
        val seenExtraIds = HashSet<String>()
        for (item in customCatalog) {
            if (item.id !in builtInIds && seenExtraIds.add(item.id)) {
                extraCustom.add(overridesById[item.id] ?: item)
            }
        }
        for (item in savedRecipes) {
            if (item.id !in builtInIds && seenExtraIds.add(item.id)) {
                extraCustom.add(item)
            }
        }
        return mergedBuiltIn + extraCustom
    }

    fun toggleFavoriteRecipe(
        currentSaved: List<RecipeItem>,
        recipeId: String
    ): List<RecipeItem> {
        return currentSaved.map {
            if (it.id == recipeId) it.copy(isFavorite = !it.isFavorite) else it
        }
    }

    /**
     * Returns only the favorite recipes from [savedRecipes].
     */
    fun getFavoriteRecipes(savedRecipes: List<RecipeItem>): List<RecipeItem> {
        return savedRecipes.filter { it.isFavorite }
    }

    /**
     * Checks whether [recipe] is a match for [mealTime] based on its [RecipeCategory] or tags.
     */
    fun isRecipeMatchingMealTime(recipe: RecipeItem, mealTime: MealTimeOfDay): Boolean {
        if (recipe.category in mealTime.primaryCategories) return true
        val lowerTags = recipe.tags.map { it.lowercase(Locale.US) }
        return when (mealTime) {
            MealTimeOfDay.BREAKFAST -> lowerTags.any { it == "breakfast" || it == "brunch" }
            MealTimeOfDay.LUNCH -> lowerTags.any { it == "lunch" || it == "salad" || it == "quick" }
            MealTimeOfDay.DINNER -> lowerTags.any { it == "dinner" || it == "comfort-food" || it == "one-pot" || it == "one-pan" }
        }
    }

    /**
     * Toggles [recipe]'s favorite status in [savedRecipes], preserving any custom edits in
     * [customCatalog] when unfavoriting a user-created or modified built-in recipe.
     * Returns `(updatedSavedRecipes, updatedCustomCatalog)`.
     */
    fun toggleRecipeFavoriteInBookState(
        savedRecipes: List<RecipeItem>,
        customCatalog: List<RecipeItem>,
        recipe: RecipeItem
    ): Pair<List<RecipeItem>, List<RecipeItem>> {
        val existing = savedRecipes.firstOrNull { it.id == recipe.id }
        val catalogVersion = customCatalog.firstOrNull { it.id == recipe.id } ?: recipe
        var nextCustom = customCatalog
        val updatedSaved = when {
            existing == null -> addRecipeToBook(
                savedRecipes,
                catalogVersion.copy(isFavorite = true)
            )
            existing.isFavorite -> {
                val builtInMatch = BUILT_IN_RECIPES.firstOrNull { it.id == existing.id }
                val hasCustomEdits = existing.isCustom ||
                    customCatalog.any { it.id == existing.id } ||
                    (builtInMatch != null && existing.copy(isFavorite = false) != builtInMatch.copy(isFavorite = false))
                if (hasCustomEdits) {
                    val preserved = existing.copy(isFavorite = false)
                    nextCustom = if (customCatalog.any { it.id == preserved.id }) {
                        customCatalog.map { if (it.id == preserved.id) preserved else it }
                    } else {
                        customCatalog + preserved
                    }
                }
                removeRecipeFromBook(savedRecipes, recipe.id)
            }
            else -> updateSavedRecipe(
                savedRecipes,
                existing.copy(isFavorite = true)
            )
        }
        return updatedSaved to nextCustom
    }

    /**
     * Suggests up to [maxCount] recipes for [mealTime] (Breakfast, Lunch, or Dinner), prioritizing
     * [savedRecipes] marked as favorites that match [mealTime], and filling any remaining slots up
     * to [maxCount] from [catalog] (merged with [savedRecipes]) so up to 3 suggestions are always
     * shown for each meal category even when the user has fewer than [maxCount] favorites.
     */
    fun suggestRecipesForMealTime(
        mealTime: MealTimeOfDay,
        savedRecipes: List<RecipeItem>,
        catalog: List<RecipeItem> = BUILT_IN_RECIPES,
        maxCount: Int = 3
    ): MealTimeSuggestionsResult {
        val safeMax = maxCount.coerceAtLeast(1)
        val favorites = getFavoriteRecipes(savedRecipes)
        val matchingFavorites = favorites.filter { recipe ->
            isRecipeMatchingMealTime(recipe, mealTime) ||
                recipe.category in mealTime.secondaryCategories
        }
        val hasMatchingFavorites = matchingFavorites.isNotEmpty()
        val combinedPool = (savedRecipes + catalog).distinctBy { it.id }

        val mealComparator = compareBy<RecipeItem> { recipe ->
            when {
                recipe.category in mealTime.primaryCategories -> 0
                isRecipeMatchingMealTime(recipe, mealTime) -> 1
                recipe.category in mealTime.secondaryCategories -> 2
                else -> 3
            }
        }.thenBy { recipe ->
            // Prefer favorites first within the same meal relevance tier
            if (recipe.isFavorite) 0 else 1
        }.thenBy { recipe ->
            // Prefer recipes with explicit meal tag first within same category tier
            val lowerTags = recipe.tags.map { it.lowercase(Locale.US) }
            val mealTag = mealTime.displayName.lowercase(Locale.US)
            if (mealTag in lowerTags) 0 else 1
        }.thenBy { it.totalTimeMinutes }
            .thenBy { it.name }

        val selected = ArrayList<RecipeItem>(safeMax)
        val seenIds = HashSet<String>()

        for (fav in matchingFavorites.sortedWith(mealComparator)) {
            if (selected.size >= safeMax) break
            if (seenIds.add(fav.id)) {
                selected.add(fav)
            }
        }

        if (selected.size < safeMax) {
            val fallbackCandidates = combinedPool
                .filter { it.id !in seenIds }
                .sortedWith(mealComparator)
            for (candidate in fallbackCandidates) {
                if (selected.size >= safeMax) break
                if (seenIds.add(candidate.id)) {
                    selected.add(candidate)
                }
            }
        }

        return MealTimeSuggestionsResult(
            mealTime = mealTime,
            recipes = selected,
            isFromFavorites = hasMatchingFavorites
        )
    }

    private val UNICODE_FRACTIONS: Map<Char, Double> = mapOf(
        '½' to (1.0 / 2.0),
        '¼' to (1.0 / 4.0),
        '¾' to (3.0 / 4.0),
        '⅓' to (1.0 / 3.0),
        '⅔' to (2.0 / 3.0),
        '⅛' to (1.0 / 8.0),
        '⅜' to (3.0 / 8.0),
        '⅝' to (5.0 / 8.0),
        '⅞' to (7.0 / 8.0),
    )

    private val LEADING_QUANTITY_REGEX =
        Regex("""^(\d+\s+\d+/\d+|\d+\s*[½¼¾⅓⅔⅛⅜⅝⅞]|\d+/\d+|[½¼¾⅓⅔⅛⅜⅝⅞]|\d+(?:\.\d+)?)(\s+.*)$""")

    /**
     * Scales a leading numeric or fractional quantity in an ingredient line proportionally
     * from [originalServings] to [targetServings].
     */
    fun scaleIngredientLine(
        ingredient: String,
        originalServings: Int,
        targetServings: Int
    ): String {
        val trimmed = ingredient.trim()
        val safeOriginal = originalServings.coerceAtLeast(1)
        val safeTarget = targetServings.coerceAtLeast(1)
        if (safeOriginal == safeTarget) return trimmed

        val match = LEADING_QUANTITY_REGEX.matchEntire(trimmed) ?: return trimmed
        val rawQty = match.groupValues[1]
        val rest = match.groupValues[2]
        val baseValue = parseQuantity(rawQty) ?: return trimmed
        val scaledValue = baseValue * safeTarget.toDouble() / safeOriginal.toDouble()
        return "${formatQuantity(scaledValue)}$rest"
    }

    fun parseQuantity(raw: String): Double? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        if (text.length == 1 && text[0] in UNICODE_FRACTIONS) {
            return UNICODE_FRACTIONS[text[0]]
        }
        val lastChar = text.last()
        if (lastChar in UNICODE_FRACTIONS) {
            val wholePart = text.dropLast(1).trim().toDoubleOrNull() ?: return null
            return wholePart + UNICODE_FRACTIONS.getValue(lastChar)
        }
        if (text.contains(" ")) {
            val parts = text.split(Regex("\\s+"))
            if (parts.size == 2) {
                val whole = parts[0].toDoubleOrNull() ?: return null
                val frac = parseFraction(parts[1]) ?: return null
                return whole + frac
            }
        }
        if (text.contains("/")) {
            return parseFraction(text)
        }
        return text.toDoubleOrNull()
    }

    private fun parseFraction(text: String): Double? {
        val slash = text.split("/")
        if (slash.size != 2) return null
        val num = slash[0].toDoubleOrNull() ?: return null
        val den = slash[1].toDoubleOrNull() ?: return null
        if (den == 0.0) return null
        return num / den
    }

    fun formatQuantity(value: Double): String {
        if (!value.isFinite() || value <= 0.0) return "0"
        val whole = value.toInt()
        val fraction = value - whole
        val commonFractions = listOf(
            0.0 to "",
            (1.0 / 8.0) to "1/8",
            (1.0 / 4.0) to "1/4",
            (1.0 / 3.0) to "1/3",
            (3.0 / 8.0) to "3/8",
            (1.0 / 2.0) to "1/2",
            (5.0 / 8.0) to "5/8",
            (2.0 / 3.0) to "2/3",
            (3.0 / 4.0) to "3/4",
            (7.0 / 8.0) to "7/8",
            1.0 to "1"
        )
        val candidateFractions = if (whole == 0) {
            commonFractions.filter { it.first > 0.0 }
        } else {
            commonFractions
        }
        val closest = candidateFractions.minByOrNull { abs(it.first - fraction) }
        if (closest != null && abs(closest.first - fraction) < 0.05) {
            return when {
                closest.first == 1.0 -> (whole + 1).toString()
                closest.second.isEmpty() -> whole.toString()
                whole == 0 -> closest.second
                else -> "$whole ${closest.second}"
            }
        }
        val rounded = (value * 10.0).roundToInt() / 10.0
        if (rounded > 0.0) {
            return if (rounded == rounded.toInt().toDouble()) {
                rounded.toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", rounded)
            }
        }
        val roundedHundredths = (value * 100.0).roundToInt() / 100.0
        return if (roundedHundredths > 0.0) {
            String.format(Locale.US, "%.2f", roundedHundredths).trimEnd('0').trimEnd('.')
        } else {
            "0.01"
        }
    }
}
