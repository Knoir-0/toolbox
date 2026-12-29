package dev.knoir.toolbox.ui.tools

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import dev.knoir.toolbox.R
import dev.knoir.toolbox.ui.main.createRecipeBookWidgetIntent
import java.util.Calendar
import kotlin.math.max
import kotlin.math.roundToInt

@DrawableRes
internal fun MealTimeOfDay.widgetIconRes(): Int = when (this) {
    MealTimeOfDay.BREAKFAST -> R.drawable.ic_widget_breakfast_dining
    MealTimeOfDay.LUNCH -> R.drawable.ic_widget_lunch_dining
    MealTimeOfDay.DINNER -> R.drawable.ic_widget_dinner_dining
}

@DrawableRes
internal fun RecipeCategory.widgetIconRes(): Int = when (this) {
    RecipeCategory.BREAKFAST -> R.drawable.ic_widget_breakfast_dining
    RecipeCategory.MAINS -> R.drawable.ic_widget_dinner_dining
    RecipeCategory.PASTA_AND_GRAINS -> R.drawable.ic_widget_ramen_dining
    RecipeCategory.SOUPS_AND_SALADS -> R.drawable.ic_widget_soup_kitchen
    RecipeCategory.SIDES_AND_SNACKS -> R.drawable.ic_widget_lunch_dining
    RecipeCategory.BAKING_AND_DESSERTS -> R.drawable.ic_widget_bakery_dining
    RecipeCategory.SAUCES_AND_DRINKS -> R.drawable.ic_widget_local_cafe
}

/**
 * Snapshot of the Meal-Time Recipe Suggestions rendered by the Recipes Home Screen AppWidget
 * ([RecipeBookWidgetProvider]).
 */
@Immutable
data class RecipeBookWidgetState(
    val mealTime: MealTimeOfDay,
    val autoMealTime: MealTimeOfDay,
    val suggestions: List<RecipeItem>,
    val favoriteRecipeIds: Set<String>,
    val isFromFavorites: Boolean,
    val headerTitle: String,
    val headerSubtitle: String,
    val palette: ToolboxWidgetPalette,
    val hexagonIconButtons: Boolean = palette.hexagonIconButtons,
    val iconButtonBackgroundRes: Int = palette.iconButtonBackgroundRes
)

/**
 * Central state resolver, meal-time navigation & automatic time-of-day scheduler, and [RemoteViews]
 * builder for the Recipes Suggestions Home Screen AppWidget ([RecipeBookWidgetProvider]):
 * - Surfaces up to 3 suggested recipes for the focused meal category (**Breakfast**, **Lunch**, or **Dinner**),
 *   prioritizing matching favorites and topping up from the recipe book catalog when fewer than 3 favorites match.
 * - Automatically updates to the appropriate meal category based on the current time of day
 *   (`5 AM – 11 AM` Breakfast, `11 AM – 4 PM` Lunch, `4 PM – Late` Dinner), while letting the user
 *   cycle categories manually with `<` and `>` within the current meal window (omitting the inline
 *   Breakfast/Lunch/Dinner segmented bar to keep the widget compact).
 * - Renders suggestions inside a scrollable [android.widget.ListView] of `14.dp` rounded cards so
 *   all suggestions remain reachable even when resized to a short height, with one-tap favorite stars
 *   and direct recipe detail navigation.
 */
object RecipeBookWidgets {

    const val ACTION_WIDGET_REFRESH = "dev.knoir.toolbox.recipes.ACTION_WIDGET_REFRESH"
    const val ACTION_WIDGET_PREV_MEAL = "dev.knoir.toolbox.recipes.ACTION_WIDGET_PREV_MEAL"
    const val ACTION_WIDGET_NEXT_MEAL = "dev.knoir.toolbox.recipes.ACTION_WIDGET_NEXT_MEAL"
    const val ACTION_WIDGET_SET_MEAL = "dev.knoir.toolbox.recipes.ACTION_WIDGET_SET_MEAL"
    const val ACTION_WIDGET_ITEM_CLICK = "dev.knoir.toolbox.recipes.ACTION_WIDGET_ITEM_CLICK"
    const val ACTION_WIDGET_MEAL_TIME_BOUNDARY = "dev.knoir.toolbox.recipes.ACTION_WIDGET_MEAL_TIME_BOUNDARY"

    const val EXTRA_MEAL_TIME = "extra_recipe_widget_meal_time"
    const val EXTRA_RECIPE_ID = "extra_recipe_widget_recipe_id"
    const val EXTRA_ITEM_CLICK_ACTION = "extra_recipe_widget_item_click_action"

    const val ITEM_CLICK_ACTION_OPEN_RECIPE = "open_recipe"
    const val ITEM_CLICK_ACTION_TOGGLE_FAVORITE = "toggle_favorite"

    const val KEY_WIDGET_SELECTED_MEAL_TIME = "recipe_widget_selected_meal_time"
    const val KEY_WIDGET_OVERRIDE_SLOT_KEY = "recipe_widget_override_slot_key"
    const val WIDGET_CORNER_RADIUS_DP = 16f
    const val MAX_WIDGET_SUGGESTIONS = 3

    private const val REQUEST_CODE_OPEN_MEAL_BASE = 12100
    private const val REQUEST_CODE_OPEN_SEARCH_BASE = 12200
    private const val REQUEST_CODE_PREV_MEAL_BASE = 12300
    private const val REQUEST_CODE_NEXT_MEAL_BASE = 12400
    private const val REQUEST_CODE_ITEM_TEMPLATE_BASE = 12500
    private const val REQUEST_CODE_MEAL_BOUNDARY_ALARM = 12600

    @Volatile
    private var inMemorySelectedMealTime: MealTimeOfDay? = null

    @Volatile
    private var inMemoryOverrideSlotKey: String? = null

    fun clearInMemoryStateForTesting() {
        inMemorySelectedMealTime = null
        inMemoryOverrideSlotKey = null
    }

    /**
     * Clears any manual `<` / `>` meal override so the widget immediately snaps to the current
     * time-of-day category.
     */
    fun clearManualMealOverride(context: Context? = null) {
        inMemorySelectedMealTime = null
        inMemoryOverrideSlotKey = null
        if (context != null) {
            try {
                val prefs = context.getSharedPreferences(
                    SharedPreferencesRecipeBookRepository.PREFS_NAME,
                    Context.MODE_PRIVATE
                )
                prefs.edit()
                    .remove(KEY_WIDGET_SELECTED_MEAL_TIME)
                    .remove(KEY_WIDGET_OVERRIDE_SLOT_KEY)
                    .apply()
            } catch (_: Throwable) {}
        }
    }

    /**
     * Resolves the active [MealTimeOfDay] for the widget at [calendar]:
     * - Defaults to [MealTimeOfDay.current] for [calendar].
     * - If the user manually stepped `<` or `>` during the **same** meal-time window
     *   ([MealTimeOfDay.currentWindowSlotKey]), preserves that manual selection.
     * - As soon as time of day transitions into a new meal window (Breakfast at 5 AM, Lunch at 11 AM,
     *   or Dinner at 4 PM), automatically advances to the new time-of-day category.
     */
    fun resolveActiveMealTime(
        context: Context? = null,
        calendar: Calendar = Calendar.getInstance()
    ): MealTimeOfDay {
        val autoMeal = MealTimeOfDay.current(calendar)
        val currentSlotKey = MealTimeOfDay.currentWindowSlotKey(calendar)

        if (context != null) {
            try {
                val prefs = context.getSharedPreferences(
                    SharedPreferencesRecipeBookRepository.PREFS_NAME,
                    Context.MODE_PRIVATE
                )
                val savedSlot = prefs.getString(KEY_WIDGET_OVERRIDE_SLOT_KEY, null)
                val savedMeal = MealTimeOfDay.fromNameOrNull(
                    prefs.getString(KEY_WIDGET_SELECTED_MEAL_TIME, null)
                )
                if (savedSlot != null && savedMeal != null) {
                    if (savedSlot == currentSlotKey) {
                        inMemorySelectedMealTime = savedMeal
                        inMemoryOverrideSlotKey = savedSlot
                        return savedMeal
                    } else {
                        // Meal window changed: expire previous manual override so time-of-day takes over
                        prefs.edit()
                            .remove(KEY_WIDGET_SELECTED_MEAL_TIME)
                            .remove(KEY_WIDGET_OVERRIDE_SLOT_KEY)
                            .apply()
                        inMemorySelectedMealTime = null
                        inMemoryOverrideSlotKey = null
                        return autoMeal
                    }
                }
            } catch (_: Throwable) {}
        } else {
            val memSlot = inMemoryOverrideSlotKey
            val memMeal = inMemorySelectedMealTime
            if (memSlot != null && memMeal != null) {
                if (memSlot == currentSlotKey) {
                    return memMeal
                } else {
                    inMemorySelectedMealTime = null
                    inMemoryOverrideSlotKey = null
                    return autoMeal
                }
            }
        }

        return autoMeal
    }

    /**
     * Saves a manual [mealTime] selection scoped to [calendar]'s current meal-time window.
     */
    fun saveSelectedMealTime(
        context: Context?,
        mealTime: MealTimeOfDay,
        calendar: Calendar = Calendar.getInstance()
    ): MealTimeOfDay {
        val slotKey = MealTimeOfDay.currentWindowSlotKey(calendar)
        inMemorySelectedMealTime = mealTime
        inMemoryOverrideSlotKey = slotKey
        if (context != null) {
            try {
                val prefs = context.getSharedPreferences(
                    SharedPreferencesRecipeBookRepository.PREFS_NAME,
                    Context.MODE_PRIVATE
                )
                prefs.edit()
                    .putString(KEY_WIDGET_SELECTED_MEAL_TIME, mealTime.name)
                    .putString(KEY_WIDGET_OVERRIDE_SLOT_KEY, slotKey)
                    .apply()
            } catch (_: Throwable) {}
        }
        return mealTime
    }

    /**
     * Steps the widget's focused meal backward (`delta < 0`) or forward (`delta > 0`) with
     * wrap-around across Breakfast ↔ Lunch ↔ Dinner.
     */
    fun stepSelectedMealTime(
        context: Context?,
        delta: Int,
        calendar: Calendar = Calendar.getInstance(),
        currentMealOverride: MealTimeOfDay? = null
    ): MealTimeOfDay {
        val current = currentMealOverride ?: resolveActiveMealTime(context, calendar)
        val next = when {
            delta > 0 -> current.next()
            delta < 0 -> current.previous()
            else -> current
        }
        return saveSelectedMealTime(context, next, calendar)
    }

    /**
     * Resolves the current [RecipeBookWidgetState] from [repository], [calendar], and the active
     * Material 3 theme palette.
     */
    fun resolveWidgetState(
        context: Context? = null,
        repository: RecipeBookRepository? = context?.let { SharedPreferencesRecipeBookRepository(it) },
        calendar: Calendar = Calendar.getInstance(),
        mealTimeOverride: MealTimeOfDay? = null
    ): RecipeBookWidgetState {
        val autoMeal = MealTimeOfDay.current(calendar)
        val mealTime = mealTimeOverride ?: resolveActiveMealTime(context, calendar)
        val savedRecipes = repository?.getSavedRecipes().orEmpty()
        val customCatalog = repository?.getCustomCatalogRecipes().orEmpty()
        val allCatalog = RecipeBookEngine.mergeCatalogRecipes(
            builtIn = RecipeBookEngine.BUILT_IN_RECIPES,
            customCatalog = customCatalog,
            savedRecipes = savedRecipes
        )
        val favoriteRecipeIds = RecipeBookEngine.getFavoriteRecipes(savedRecipes)
            .map { it.id }
            .toSet()

        val suggestionsResult = RecipeBookEngine.suggestRecipesForMealTime(
            mealTime = mealTime,
            savedRecipes = savedRecipes,
            catalog = allCatalog,
            maxCount = MAX_WIDGET_SUGGESTIONS
        )

        val headerTitle = "${mealTime.displayName} Suggestions"
        val headerSubtitle = if (suggestionsResult.isFromFavorites) {
            "From your favorites • ${mealTime.timeWindowLabel}"
        } else {
            "From recipe book • ${mealTime.timeWindowLabel}"
        }

        return RecipeBookWidgetState(
            mealTime = mealTime,
            autoMealTime = autoMeal,
            suggestions = suggestionsResult.recipes,
            favoriteRecipeIds = favoriteRecipeIds,
            isFromFavorites = suggestionsResult.isFromFavorites,
            headerTitle = headerTitle,
            headerSubtitle = headerSubtitle,
            palette = TodoListWidgets.resolveWidgetPalette(context)
        )
    }

    /**
     * Toggles favorite state for [recipeId] from a widget star tap, persists to [repository],
     * and refreshes all pinned Recipe Suggestions widgets.
     */
    fun toggleRecipeFavoriteFromWidget(
        context: Context? = null,
        recipeId: String?,
        repository: RecipeBookRepository? = context?.let { SharedPreferencesRecipeBookRepository(it) }
    ): Boolean {
        val targetId = recipeId?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        val repo = repository ?: return false
        val saved = repo.getSavedRecipes()
        val custom = repo.getCustomCatalogRecipes()
        val merged = RecipeBookEngine.mergeCatalogRecipes(
            builtIn = RecipeBookEngine.BUILT_IN_RECIPES,
            customCatalog = custom,
            savedRecipes = saved
        )
        val targetRecipe = saved.firstOrNull { it.id == targetId }
            ?: merged.firstOrNull { it.id == targetId }
            ?: return false

        val (updatedSaved, updatedCustom) = RecipeBookEngine.toggleRecipeFavoriteInBookState(
            savedRecipes = saved,
            customCatalog = custom,
            recipe = targetRecipe
        )
        if (updatedCustom != custom) {
            repo.saveCustomCatalogRecipes(updatedCustom)
        }
        repo.saveSavedRecipes(updatedSaved)
        if (context != null) {
            updateAllWidgets(context)
        }
        return true
    }

    /**
     * Computes a deterministic 64-bit adapter item ID for a recipe suggestion row inside the
     * scrollable [android.widget.ListView], incorporating [mealTime], [isFavorite], and [palette]
     * so switching meals resets scroll cleanly to the top while star toggles refresh immediately.
     */
    fun computeRecipeListItemId(
        recipe: RecipeItem,
        position: Int,
        mealTime: MealTimeOfDay,
        isFavorite: Boolean,
        palette: ToolboxWidgetPalette
    ): Long {
        var itemHash = recipe.id.hashCode()
        itemHash = itemHash * 31 + position
        itemHash = itemHash * 31 + mealTime.ordinal
        itemHash = itemHash * 31 + if (isFavorite) 1 else 0
        return (itemHash.toLong() shl 32) xor (palette.hashCode().toLong() and 0xFFFFFFFFL)
    }

    /**
     * Builds the [RemoteViews] row for a single suggested [recipe] inside the widget's scrollable
     * [android.widget.ListView].
     */
    fun buildRecipeItemRemoteViews(
        context: Context,
        recipe: RecipeItem,
        mealTime: MealTimeOfDay,
        isFavorite: Boolean,
        palette: ToolboxWidgetPalette
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_recipe_suggestions_item)
        val cardBorderArgb = MusicPlayerWidgets.colorToArgb(
            lerp(
                Color(palette.itemCardArgb),
                Color(palette.borderArgb or 0xFF000000.toInt()),
                0.5f
            )
        )
        ToolboxWidgetKit.applyWidgetInnerCardBackground(
            views = views,
            fillViewId = R.id.widget_recipe_item_bg,
            borderViewId = R.id.widget_recipe_item_border,
            hexagonIconButtons = palette.hexagonIconButtons,
            fillArgb = palette.itemCardArgb,
            borderArgb = cardBorderArgb
        )

        // Category icon badge (primaryContainer when favorited, secondaryContainer when from recipe book)
        views.setImageViewResource(R.id.widget_recipe_item_badge_bg, palette.iconButtonBackgroundRes)
        views.setInt(
            R.id.widget_recipe_item_badge_bg,
            "setColorFilter",
            if (isFavorite) palette.primaryContainerArgb else palette.secondaryContainerArgb
        )
        views.setImageViewResource(R.id.widget_recipe_item_badge_icon, recipe.category.widgetIconRes())
        views.setInt(
            R.id.widget_recipe_item_badge_icon,
            "setColorFilter",
            if (isFavorite) palette.primaryArgb else palette.onSecondaryContainerArgb
        )

        // Recipe title & metadata subtitle
        views.setTextViewText(R.id.widget_recipe_item_title, recipe.name)
        views.setTextColor(R.id.widget_recipe_item_title, palette.onSurfaceArgb)
        val metadataText = "${recipe.subtitle} • ${recipe.formattedTotalTime()} • ${recipe.servings} servings"
        views.setTextViewText(R.id.widget_recipe_item_subtitle, metadataText)
        views.setTextColor(R.id.widget_recipe_item_subtitle, palette.onSurfaceVariantArgb)

        // Favorite Star button
        views.setImageViewResource(
            R.id.widget_recipe_item_star_icon,
            if (isFavorite) R.drawable.ic_widget_star_filled else R.drawable.ic_widget_star_border
        )
        views.setInt(
            R.id.widget_recipe_item_star_icon,
            "setColorFilter",
            if (isFavorite) palette.primaryArgb else palette.onSurfaceVariantArgb
        )
        views.setContentDescription(
            R.id.widget_recipe_item_star_container,
            if (isFavorite) {
                "Remove ${recipe.name} from Favorites"
            } else {
                "Add ${recipe.name} to Favorites"
            }
        )

        val starFillIn = Intent().apply {
            putExtra(EXTRA_RECIPE_ID, recipe.id)
            putExtra(EXTRA_MEAL_TIME, mealTime.name)
            putExtra(EXTRA_ITEM_CLICK_ACTION, ITEM_CLICK_ACTION_TOGGLE_FAVORITE)
        }
        views.setOnClickFillInIntent(R.id.widget_recipe_item_star_container, starFillIn)
        views.setOnClickFillInIntent(R.id.widget_recipe_item_star_icon, starFillIn)

        val openRecipeFillIn = Intent().apply {
            putExtra(EXTRA_RECIPE_ID, recipe.id)
            putExtra(EXTRA_MEAL_TIME, mealTime.name)
            putExtra(EXTRA_ITEM_CLICK_ACTION, ITEM_CLICK_ACTION_OPEN_RECIPE)
        }
        views.setOnClickFillInIntent(R.id.widget_recipe_item_root, openRecipeFillIn)
        views.setOnClickFillInIntent(R.id.widget_recipe_item_bg, openRecipeFillIn)
        views.setOnClickFillInIntent(R.id.widget_recipe_item_border, openRecipeFillIn)
        views.setOnClickFillInIntent(R.id.widget_recipe_item_badge_container, openRecipeFillIn)
        views.setOnClickFillInIntent(R.id.widget_recipe_item_text_container, openRecipeFillIn)

        return views
    }

    fun buildOpenRecipesPendingIntent(
        context: Context,
        appWidgetId: Int,
        mealTime: MealTimeOfDay,
        openCatalogSearch: Boolean = false
    ): PendingIntent {
        val intent = createRecipeBookWidgetIntent(
            context = context,
            mealTimeName = mealTime.name,
            openCatalogSearch = openCatalogSearch
        )
        val base = if (openCatalogSearch) REQUEST_CODE_OPEN_SEARCH_BASE else REQUEST_CODE_OPEN_MEAL_BASE
        return PendingIntent.getActivity(
            context,
            base + (appWidgetId and 0xFF),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildMealStepBroadcastPendingIntent(
        context: Context,
        appWidgetId: Int,
        isNext: Boolean
    ): PendingIntent {
        val intent = Intent(context, RecipeBookWidgetProvider::class.java).apply {
            action = if (isNext) ACTION_WIDGET_NEXT_MEAL else ACTION_WIDGET_PREV_MEAL
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setPackage(context.packageName)
        }
        val base = if (isNext) REQUEST_CODE_NEXT_MEAL_BASE else REQUEST_CODE_PREV_MEAL_BASE
        return PendingIntent.getBroadcast(
            context,
            base + (appWidgetId and 0xFF),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildItemClickTemplatePendingIntent(
        context: Context,
        appWidgetId: Int
    ): PendingIntent {
        val intent = Intent(context, RecipeBookWidgetProvider::class.java).apply {
            action = ACTION_WIDGET_ITEM_CLICK
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setPackage(context.packageName)
        }
        val mutabilityFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ITEM_TEMPLATE_BASE + (appWidgetId and 0xFF),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or mutabilityFlag
        )
    }

    fun buildRemoteViewsServiceIntent(
        context: Context,
        appWidgetId: Int
    ): Intent {
        return Intent(context, RecipeBookWidgetRemoteViewsService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
        }
    }

    private fun bindScrollableSuggestionsList(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        state: RecipeBookWidgetState,
        itemTemplatePendingIntent: PendingIntent
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Api31RecipeSuggestionsCollectionAdapter.setRemoteCollectionAdapter(
                context = context,
                views = views,
                listViewId = R.id.widget_recipe_suggestions_list_view,
                state = state
            )
        } else {
            val serviceIntent = buildRemoteViewsServiceIntent(
                context = context,
                appWidgetId = appWidgetId
            )
            @Suppress("DEPRECATION")
            views.setRemoteAdapter(R.id.widget_recipe_suggestions_list_view, serviceIntent)
        }
        views.setEmptyView(
            R.id.widget_recipe_suggestions_list_view,
            R.id.widget_recipe_suggestions_empty_view
        )
        views.setPendingIntentTemplate(
            R.id.widget_recipe_suggestions_list_view,
            itemTemplatePendingIntent
        )
    }

    /**
     * Builds the full [RemoteViews] for a [RecipeBookWidgetProvider] instance.
     */
    fun buildWidgetRemoteViews(
        context: Context,
        appWidgetId: Int,
        state: RecipeBookWidgetState = resolveWidgetState(context),
        options: Bundle? = null
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_recipe_suggestions)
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
            defaultHeightDp = 210f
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
            borderWidthPx = max(1f, 1f * density * scaleFactor)
        )?.let { bgBmp ->
            views.setImageViewBitmap(R.id.widget_recipe_suggestions_background, bgBmp)
        }
        ToolboxWidgetKit.applyWidgetRootBackground(views, palette.hexagonIconButtons)

        // Header badge, meal icon, title & subtitle
        views.setImageViewResource(
            R.id.widget_recipe_suggestions_header_badge_bg,
            state.iconButtonBackgroundRes
        )
        views.setInt(
            R.id.widget_recipe_suggestions_header_badge_bg,
            "setColorFilter",
            palette.primaryContainerArgb
        )
        views.setImageViewResource(
            R.id.widget_recipe_suggestions_header_badge_icon,
            state.mealTime.widgetIconRes()
        )
        views.setInt(
            R.id.widget_recipe_suggestions_header_badge_icon,
            "setColorFilter",
            palette.primaryArgb
        )

        views.setTextViewText(R.id.widget_recipe_suggestions_title, state.headerTitle)
        views.setTextColor(R.id.widget_recipe_suggestions_title, palette.onSurfaceArgb)
        views.setTextViewText(R.id.widget_recipe_suggestions_subtitle, state.headerSubtitle)
        views.setTextColor(R.id.widget_recipe_suggestions_subtitle, palette.onSurfaceVariantArgb)

        // < and > meal navigation chevrons & Search button
        val prevMeal = state.mealTime.previous()
        val nextMeal = state.mealTime.next()
        views.setContentDescription(
            R.id.widget_recipe_suggestions_prev_meal,
            "Previous meal (${prevMeal.displayName})"
        )
        views.setContentDescription(
            R.id.widget_recipe_suggestions_next_meal,
            "Next meal (${nextMeal.displayName})"
        )
        views.setInt(
            R.id.widget_recipe_suggestions_prev_meal,
            "setColorFilter",
            palette.onSurfaceVariantArgb
        )
        views.setInt(
            R.id.widget_recipe_suggestions_next_meal,
            "setColorFilter",
            palette.onSurfaceVariantArgb
        )

        views.setImageViewResource(
            R.id.widget_recipe_suggestions_search_button_bg,
            state.iconButtonBackgroundRes
        )
        views.setInt(
            R.id.widget_recipe_suggestions_search_button_bg,
            "setColorFilter",
            palette.primaryContainerArgb
        )
        views.setInt(
            R.id.widget_recipe_suggestions_search_button_icon,
            "setColorFilter",
            palette.onPrimaryContainerArgb
        )

        // Empty fallback styling
        views.setImageViewResource(
            R.id.widget_recipe_suggestions_empty_badge_bg,
            state.iconButtonBackgroundRes
        )
        views.setInt(
            R.id.widget_recipe_suggestions_empty_badge_bg,
            "setColorFilter",
            palette.primaryContainerArgb
        )
        views.setInt(
            R.id.widget_recipe_suggestions_empty_badge_icon,
            "setColorFilter",
            palette.primaryArgb
        )
        views.setTextColor(R.id.widget_recipe_suggestions_empty_title, palette.onSurfaceArgb)
        views.setTextColor(
            R.id.widget_recipe_suggestions_empty_subtitle,
            palette.onSurfaceVariantArgb
        )

        // Click listeners & scrollable list adapter
        val openMealIntent = buildOpenRecipesPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            mealTime = state.mealTime,
            openCatalogSearch = false
        )
        val openSearchIntent = buildOpenRecipesPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            mealTime = state.mealTime,
            openCatalogSearch = true
        )
        val itemTemplateIntent = buildItemClickTemplatePendingIntent(
            context = context,
            appWidgetId = appWidgetId
        )

        bindScrollableSuggestionsList(
            context = context,
            views = views,
            appWidgetId = appWidgetId,
            state = state,
            itemTemplatePendingIntent = itemTemplateIntent
        )

        views.setOnClickPendingIntent(R.id.widget_recipe_suggestions_header_badge, openMealIntent)
        views.setOnClickPendingIntent(
            R.id.widget_recipe_suggestions_header_text_container,
            openMealIntent
        )
        views.setOnClickPendingIntent(R.id.widget_recipe_suggestions_empty_view, openSearchIntent)
        views.setOnClickPendingIntent(R.id.widget_recipe_suggestions_search_button, openSearchIntent)
        views.setOnClickPendingIntent(
            R.id.widget_recipe_suggestions_search_button_icon,
            openSearchIntent
        )
        views.setOnClickPendingIntent(
            R.id.widget_recipe_suggestions_prev_meal,
            buildMealStepBroadcastPendingIntent(context, appWidgetId, isNext = false)
        )
        views.setOnClickPendingIntent(
            R.id.widget_recipe_suggestions_next_meal,
            buildMealStepBroadcastPendingIntent(context, appWidgetId, isNext = true)
        )

        return views
    }

    /**
     * Schedules a non-wakeup [AlarmManager.RTC] update at the next meal-time boundary
     * (`5:00 AM` Breakfast, `11:00 AM` Lunch, or `4:00 PM` Dinner) so pinned widgets automatically
     * transition categories right when the meal period changes.
     */
    fun scheduleNextMealBoundaryUpdate(
        context: Context?,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val appCtx = context?.applicationContext ?: context ?: return
        try {
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val nextBoundaryMillis = MealTimeOfDay.nextTransitionTimeMillis(nowMillis = nowMillis)
            val intent = Intent(appCtx, RecipeBookWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_MEAL_TIME_BOUNDARY
                setPackage(appCtx.packageName)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                appCtx,
                REQUEST_CODE_MEAL_BOUNDARY_ALARM,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setWindow(
                AlarmManager.RTC,
                nextBoundaryMillis,
                60_000L,
                pendingIntent
            )
        } catch (_: Throwable) {}
    }

    fun cancelMealBoundaryUpdate(context: Context?) {
        val appCtx = context?.applicationContext ?: context ?: return
        try {
            val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(appCtx, RecipeBookWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_MEAL_TIME_BOUNDARY
                setPackage(appCtx.packageName)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                appCtx,
                REQUEST_CODE_MEAL_BOUNDARY_ALARM,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        } catch (_: Throwable) {}
    }

    /**
     * Handles broadcast actions for [RecipeBookWidgetProvider].
     */
    fun handleWidgetAction(
        context: Context?,
        intent: Intent?,
        repository: RecipeBookRepository? = context?.let { SharedPreferencesRecipeBookRepository(it) },
        calendar: Calendar = Calendar.getInstance()
    ): Boolean {
        val action = intent?.action ?: return false
        return when (action) {
            ACTION_WIDGET_REFRESH,
            ACTION_WIDGET_MEAL_TIME_BOUNDARY,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_DATE_CHANGED -> {
                if (context != null) updateAllWidgets(context)
                true
            }
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                clearManualMealOverride(context)
                if (context != null) updateAllWidgets(context)
                true
            }
            ACTION_WIDGET_PREV_MEAL -> {
                stepSelectedMealTime(context = context, delta = -1, calendar = calendar)
                if (context != null) updateAllWidgets(context)
                true
            }
            ACTION_WIDGET_NEXT_MEAL -> {
                stepSelectedMealTime(context = context, delta = 1, calendar = calendar)
                if (context != null) updateAllWidgets(context)
                true
            }
            ACTION_WIDGET_SET_MEAL -> {
                val target = MealTimeOfDay.fromNameOrNull(intent.getStringExtra(EXTRA_MEAL_TIME))
                if (target != null) {
                    saveSelectedMealTime(context = context, mealTime = target, calendar = calendar)
                    if (context != null) updateAllWidgets(context)
                    true
                } else {
                    false
                }
            }
            ACTION_WIDGET_ITEM_CLICK -> {
                val clickAction = intent.getStringExtra(EXTRA_ITEM_CLICK_ACTION)
                    ?: ITEM_CLICK_ACTION_OPEN_RECIPE
                val recipeId = intent.getStringExtra(EXTRA_RECIPE_ID)?.takeIf { it.isNotBlank() }
                val mealTime = MealTimeOfDay.fromNameOrNull(intent.getStringExtra(EXTRA_MEAL_TIME))
                if (clickAction == ITEM_CLICK_ACTION_TOGGLE_FAVORITE) {
                    toggleRecipeFavoriteFromWidget(
                        context = context,
                        recipeId = recipeId,
                        repository = repository
                    )
                } else {
                    RecipeBookEngine.requestWidgetNavigation(
                        mealTime = mealTime,
                        openRecipeId = recipeId,
                        openCatalogSearch = false
                    )
                    if (context != null) {
                        try {
                            context.startActivity(
                                createRecipeBookWidgetIntent(
                                    context = context,
                                    mealTimeName = mealTime?.name,
                                    openRecipeId = recipeId,
                                    openCatalogSearch = false
                                )
                            )
                        } catch (_: Throwable) {}
                    }
                    true
                }
            }
            else -> false
        }
    }

    /**
     * Refreshes all pinned instances of [RecipeBookWidgetProvider].
     */
    fun updateAllWidgets(context: Context?) {
        val appCtx = context?.applicationContext ?: context ?: return
        try {
            val manager = AppWidgetManager.getInstance(appCtx) ?: return
            val component = ComponentName(appCtx, RecipeBookWidgetProvider::class.java)
            val widgetIds = try {
                manager.getAppWidgetIds(component) ?: IntArray(0)
            } catch (_: Throwable) {
                IntArray(0)
            }
            if (widgetIds.isEmpty()) return
            updateRecipeBookWidgets(appCtx, manager, widgetIds)
        } catch (_: Throwable) {}
    }

    fun updateRecipeBookWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        state: RecipeBookWidgetState = resolveWidgetState(context)
    ) {
        if (appWidgetIds.isNotEmpty()) {
            scheduleNextMealBoundaryUpdate(context)
        }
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
                    options = options
                )
                appWidgetManager.updateAppWidget(appWidgetId, views)
            } catch (_: Throwable) {}
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            try {
                @Suppress("DEPRECATION")
                appWidgetManager.notifyAppWidgetViewDataChanged(
                    appWidgetIds,
                    R.id.widget_recipe_suggestions_list_view
                )
            } catch (_: Throwable) {}
        }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private object Api31RecipeSuggestionsCollectionAdapter {
    fun setRemoteCollectionAdapter(
        context: Context,
        views: RemoteViews,
        listViewId: Int,
        state: RecipeBookWidgetState
    ) {
        val builder = RemoteViews.RemoteCollectionItems.Builder()
            .setHasStableIds(true)
            .setViewTypeCount(1)
        state.suggestions.forEachIndexed { index, recipe ->
            val isFavorite = recipe.id in state.favoriteRecipeIds
            val itemViews = RecipeBookWidgets.buildRecipeItemRemoteViews(
                context = context,
                recipe = recipe,
                mealTime = state.mealTime,
                isFavorite = isFavorite,
                palette = state.palette
            )
            val itemId = RecipeBookWidgets.computeRecipeListItemId(
                recipe = recipe,
                position = index,
                mealTime = state.mealTime,
                isFavorite = isFavorite,
                palette = state.palette
            )
            builder.addItem(itemId, itemViews)
        }
        views.setRemoteAdapter(listViewId, builder.build())
    }
}

/**
 * Time-of-Day Recipe Suggestions Home Screen AppWidget for the Recipes tool.
 */
class RecipeBookWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        RecipeBookWidgets.updateRecipeBookWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        RecipeBookWidgets.updateRecipeBookWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        RecipeBookWidgets.cancelMealBoundaryUpdate(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (
            action.startsWith("dev.knoir.toolbox.recipes.ACTION_") ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            RecipeBookWidgets.handleWidgetAction(context, intent)
        }
    }
}

/**
 * [RemoteViewsService] that powers the scrollable recipe suggestions [android.widget.ListView]
 * inside [RecipeBookWidgetProvider] on Android versions prior to API 31.
 */
class RecipeBookWidgetRemoteViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return RecipeBookWidgetRemoteViewsFactory(applicationContext)
    }
}

private class RecipeBookWidgetRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    @Volatile
    private var snapshot: RecipeBookWidgetState = RecipeBookWidgets.resolveWidgetState(context)

    override fun onCreate() {
        snapshot = RecipeBookWidgets.resolveWidgetState(context)
    }

    override fun onDataSetChanged() {
        snapshot = RecipeBookWidgets.resolveWidgetState(context)
    }

    override fun onDestroy() {}

    override fun getCount(): Int = snapshot.suggestions.size

    override fun getViewAt(position: Int): RemoteViews? {
        val current = snapshot
        val recipe = current.suggestions.getOrNull(position) ?: return null
        val isFavorite = recipe.id in current.favoriteRecipeIds
        return RecipeBookWidgets.buildRecipeItemRemoteViews(
            context = context,
            recipe = recipe,
            mealTime = current.mealTime,
            isFavorite = isFavorite,
            palette = current.palette
        )
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long {
        val current = snapshot
        val recipe = current.suggestions.getOrNull(position) ?: return position.toLong()
        val isFavorite = recipe.id in current.favoriteRecipeIds
        return RecipeBookWidgets.computeRecipeListItemId(
            recipe = recipe,
            position = position,
            mealTime = current.mealTime,
            isFavorite = isFavorite,
            palette = current.palette
        )
    }

    override fun hasStableIds(): Boolean = true
}
