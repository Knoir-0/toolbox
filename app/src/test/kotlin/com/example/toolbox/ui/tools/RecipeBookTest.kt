package com.example.toolbox.ui.tools

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class RecipeBookTest {

    @Test
    fun builtInRecipes_coversAllCategoriesAndHasCompleteData() {
        val catalog = RecipeBookEngine.BUILT_IN_RECIPES
        assertTrue("Expected at least 30 built-in recipes", catalog.size >= 30)

        val uniqueIds = catalog.map { it.id }.toSet()
        assertEquals("All built-in recipe IDs must be unique", catalog.size, uniqueIds.size)

        for (category in RecipeCategory.entries) {
            val count = catalog.count { it.category == category }
            assertTrue("Category $category should have built-in recipes", count >= 3)
        }

        for (recipe in catalog) {
            assertTrue("Recipe ${recipe.id} name should not be blank", recipe.name.isNotBlank())
            assertTrue("Recipe ${recipe.id} subtitle should not be blank", recipe.subtitle.isNotBlank())
            assertTrue("Recipe ${recipe.id} should have ingredients", recipe.ingredients.isNotEmpty())
            assertTrue("Recipe ${recipe.id} should have instructions", recipe.instructions.isNotEmpty())
            assertTrue("Recipe ${recipe.id} servings should be >= 1", recipe.servings >= 1)
            assertTrue("Recipe ${recipe.id} total time should be >= 0", recipe.totalTimeMinutes >= 0)
        }
    }

    @Test
    fun searchRecipes_emptyQuery_returnsPreloadedCatalogAndFiltersByCategory() {
        val catalog = RecipeBookEngine.BUILT_IN_RECIPES

        val allResults = RecipeBookEngine.searchRecipes(catalog, query = "", category = null)
        assertEquals(catalog.size, allResults.size)

        val breakfastOnly = RecipeBookEngine.searchRecipes(
            catalog = catalog,
            query = "   ",
            category = RecipeCategory.BREAKFAST
        )
        assertTrue(breakfastOnly.isNotEmpty())
        assertTrue(breakfastOnly.all { it.category == RecipeCategory.BREAKFAST })
    }

    @Test
    fun searchRecipes_matchesNameIngredientTagAndRanksNameMatchesFirst() {
        val catalog = RecipeBookEngine.BUILT_IN_RECIPES

        val pancakeResults = RecipeBookEngine.searchRecipes(catalog, query = "Pancakes")
        assertTrue(pancakeResults.isNotEmpty())
        assertEquals("fluffy_pancakes", pancakeResults.first().id)

        // Ingredient search
        val tahiniResults = RecipeBookEngine.searchRecipes(catalog, query = "tahini")
        assertTrue(tahiniResults.any { it.id == "creamy_hummus" })

        // Tag search
        val mediterraneanResults = RecipeBookEngine.searchRecipes(catalog, query = "Mediterranean")
        assertTrue(mediterraneanResults.any { it.id == "shakshuka" })
        assertTrue(mediterraneanResults.any { it.id == "greek_village_salad" })

        // Combined query + category filter
        val pastaGarlic = RecipeBookEngine.searchRecipes(
            catalog = catalog,
            query = "garlic",
            category = RecipeCategory.PASTA_AND_GRAINS
        )
        assertTrue(pastaGarlic.isNotEmpty())
        assertTrue(pastaGarlic.all { it.category == RecipeCategory.PASTA_AND_GRAINS })

        // Verify Sushi, Japanese, Greek, Italian, Hispanic, and Soup additions
        val sushiResults = RecipeBookEngine.searchRecipes(catalog, query = "Sushi")
        assertTrue(sushiResults.any { it.id == "homemade_sushi_rolls" })
        assertTrue(sushiResults.any { it.id == "spicy_tuna_sushi_rolls" })

        val japaneseResults = RecipeBookEngine.searchRecipes(catalog, query = "Japanese")
        assertTrue(japaneseResults.size >= 5)

        val greekResults = RecipeBookEngine.searchRecipes(catalog, query = "Greek")
        assertTrue(greekResults.size >= 5)

        val hispanicResults = RecipeBookEngine.searchRecipes(catalog, query = "Hispanic")
        assertTrue(hispanicResults.size >= 5)

        val italianResults = RecipeBookEngine.searchRecipes(catalog, query = "Italian")
        assertTrue(italianResults.size >= 8)

        val soupResults = RecipeBookEngine.searchRecipes(catalog, query = "Soup")
        assertTrue(soupResults.size >= 9)
    }

    @Test
    fun bookManagement_addRemoveToggleFavoriteAndUpdate() {
        val pancakes = RecipeBookEngine.BUILT_IN_RECIPES.first { it.id == "fluffy_pancakes" }
        val salmon = RecipeBookEngine.BUILT_IN_RECIPES.first { it.id == "pan_seared_salmon" }

        var saved = emptyList<RecipeItem>()
        saved = RecipeBookEngine.addRecipeToBook(saved, pancakes)
        assertEquals(1, saved.size)

        // Adding duplicate ID is a no-op
        saved = RecipeBookEngine.addRecipeToBook(saved, pancakes)
        assertEquals(1, saved.size)

        // Toggle adds when absent and removes when present
        saved = RecipeBookEngine.toggleRecipeInBook(saved, salmon)
        assertEquals(2, saved.size)
        saved = RecipeBookEngine.toggleRecipeInBook(saved, pancakes)
        assertEquals(1, saved.size)
        assertEquals("pan_seared_salmon", saved.first().id)

        // Toggle favorite
        assertFalse(saved.first().isFavorite)
        saved = RecipeBookEngine.toggleFavoriteRecipe(saved, salmon.id)
        assertTrue(saved.first().isFavorite)

        // Update recipe
        val editedSalmon = saved.first().copy(servings = 6, notes = "Extra lemon")
        saved = RecipeBookEngine.updateSavedRecipe(saved, editedSalmon)
        assertEquals(6, saved.first().servings)
        assertEquals("Extra lemon", saved.first().notes)

        // Remove recipe
        saved = RecipeBookEngine.removeRecipeFromBook(saved, salmon.id)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun scaleIngredientLine_scalesWholeFractionalAndMixedQuantities() {
        assertEquals(
            "4 cups all-purpose flour",
            RecipeBookEngine.scaleIngredientLine("2 cups all-purpose flour", 4, 8)
        )
        assertEquals(
            "1 cup whole milk",
            RecipeBookEngine.scaleIngredientLine("1/2 cup whole milk", 2, 4)
        )
        assertEquals(
            "3/4 tsp kosher salt",
            RecipeBookEngine.scaleIngredientLine("1 1/2 tsp kosher salt", 4, 2)
        )
        // Non-numeric leading line remains unchanged
        assertEquals(
            "Fresh mint sprigs and ice",
            RecipeBookEngine.scaleIngredientLine("Fresh mint sprigs and ice", 4, 8)
        )
    }

    @Test
    fun formatDurationMinutes_formatsHoursAndMinutesCleanly() {
        assertEquals("0 min", RecipeBookEngine.formatDurationMinutes(0))
        assertEquals("15 min", RecipeBookEngine.formatDurationMinutes(15))
        assertEquals("1h", RecipeBookEngine.formatDurationMinutes(60))
        assertEquals("2h 10m", RecipeBookEngine.formatDurationMinutes(130))
    }

    @Test
    fun jsonSerializationAndInMemoryRepository_roundTripsRecipeItems() {
        val custom = RecipeItem(
            id = "custom_1",
            name = "Grandma's Lasagna",
            subtitle = "Family Sunday Dinner",
            category = RecipeCategory.PASTA_AND_GRAINS,
            prepTimeMinutes = 30,
            cookTimeMinutes = 50,
            servings = 8,
            difficulty = RecipeDifficulty.MEDIUM,
            ingredients = listOf("12 lasagna noodles", "2 cups ricotta", "3 cups marinara"),
            instructions = listOf("Layer noodles and sauce.", "Bake at 375F for 50 minutes."),
            tags = setOf("Italian", "Family"),
            notes = "Rest 15 minutes before slicing.",
            isFavorite = true,
            isCustom = true
        )

        val json = custom.toJson()
        val restored = RecipeItem.fromJson(json)
        assertEquals(custom, restored)

        val arr = JSONArray().apply { put(json) }
        val parsedList = SharedPreferencesRecipeBookRepository.parseRecipeListJson(arr.toString())
        assertEquals(1, parsedList.size)
        assertEquals(custom, parsedList.first())

        val repo = InMemoryRecipeBookRepository()
        repo.saveSavedRecipes(listOf(custom))
        repo.saveCustomCatalogRecipes(listOf(custom))
        assertNotNull(repo.getSavedRecipes().firstOrNull())
        assertEquals("Grandma's Lasagna", repo.getCustomCatalogRecipes().first().name)
    }

    @Test
    fun mealTimeOfDay_fromHourOfDay_mapsBreakfastLunchAndDinner() {
        assertEquals(MealTimeOfDay.BREAKFAST, MealTimeOfDay.fromHourOfDay(5))
        assertEquals(MealTimeOfDay.BREAKFAST, MealTimeOfDay.fromHourOfDay(8))
        assertEquals(MealTimeOfDay.BREAKFAST, MealTimeOfDay.fromHourOfDay(10))

        assertEquals(MealTimeOfDay.LUNCH, MealTimeOfDay.fromHourOfDay(11))
        assertEquals(MealTimeOfDay.LUNCH, MealTimeOfDay.fromHourOfDay(13))
        assertEquals(MealTimeOfDay.LUNCH, MealTimeOfDay.fromHourOfDay(15))

        assertEquals(MealTimeOfDay.DINNER, MealTimeOfDay.fromHourOfDay(16))
        assertEquals(MealTimeOfDay.DINNER, MealTimeOfDay.fromHourOfDay(20))
        assertEquals(MealTimeOfDay.DINNER, MealTimeOfDay.fromHourOfDay(2))
    }

    @Test
    fun suggestRecipesForMealTime_prefersFavoritesAndFallsBackToRecipeBookWhenNoFavorites() {
        val catalog = RecipeBookEngine.BUILT_IN_RECIPES

        // 1. When no favorites exist, suggestions come from the recipe book catalog
        val fallbackBreakfast = RecipeBookEngine.suggestRecipesForMealTime(
            mealTime = MealTimeOfDay.BREAKFAST,
            savedRecipes = emptyList(),
            catalog = catalog,
            maxCount = 3
        )
        assertFalse(fallbackBreakfast.isFromFavorites)
        assertEquals(3, fallbackBreakfast.recipes.size)
        assertTrue(fallbackBreakfast.recipes.all { it.category == RecipeCategory.BREAKFAST })

        // 2. When favorites exist, suggestions prioritize matching favorites
        val favShakshuka = catalog.first { it.id == "shakshuka" }.copy(isFavorite = true)
        val favSalmon = catalog.first { it.id == "pan_seared_salmon" }.copy(isFavorite = true)
        val nonFavPancakes = catalog.first { it.id == "fluffy_pancakes" }.copy(isFavorite = false)

        val favBreakfast = RecipeBookEngine.suggestRecipesForMealTime(
            mealTime = MealTimeOfDay.BREAKFAST,
            savedRecipes = listOf(favShakshuka, favSalmon, nonFavPancakes),
            catalog = catalog,
            maxCount = 3
        )
        assertTrue(favBreakfast.isFromFavorites)
        assertEquals(3, favBreakfast.recipes.size)
        assertEquals("shakshuka", favBreakfast.recipes.first().id)
        assertFalse(
            "Unrelated dinner favorite should not displace breakfast catalog recipes",
            favBreakfast.recipes.any { it.id == "pan_seared_salmon" }
        )

        val favDinner = RecipeBookEngine.suggestRecipesForMealTime(
            mealTime = MealTimeOfDay.DINNER,
            savedRecipes = listOf(favShakshuka, favSalmon, nonFavPancakes),
            catalog = catalog,
            maxCount = 3
        )
        assertTrue(favDinner.isFromFavorites)
        assertEquals(3, favDinner.recipes.size)
        assertEquals("pan_seared_salmon", favDinner.recipes.first().id)
    }

    @Test
    fun suggestRecipesForMealTime_showsUpToThreeSuggestionsPerCategoryEvenWithOneOrTwoFavorites() {
        val catalog = RecipeBookEngine.BUILT_IN_RECIPES
        val favPancakes = catalog.first { it.id == "fluffy_pancakes" }.copy(isFavorite = true)

        // Only 1 Breakfast favorite saved: all 3 meal categories still return 3 distinct suggestions
        for (mealTime in MealTimeOfDay.entries) {
            val result = RecipeBookEngine.suggestRecipesForMealTime(
                mealTime = mealTime,
                savedRecipes = listOf(favPancakes),
                catalog = catalog,
                maxCount = 3
            )
            assertEquals("Expected 3 suggestions for $mealTime", 3, result.recipes.size)
            assertEquals("Expected distinct recipe IDs for $mealTime", 3, result.recipes.map { it.id }.distinct().size)
        }

        // With 2 Breakfast favorites, Breakfast includes both favorites + 1 catalog Breakfast recipe = 3
        val favShakshuka = catalog.first { it.id == "shakshuka" }.copy(isFavorite = true)
        val twoFavBreakfast = RecipeBookEngine.suggestRecipesForMealTime(
            mealTime = MealTimeOfDay.BREAKFAST,
            savedRecipes = listOf(favPancakes, favShakshuka),
            catalog = catalog,
            maxCount = 3
        )
        assertTrue(twoFavBreakfast.isFromFavorites)
        assertEquals(3, twoFavBreakfast.recipes.size)
        val returnedIds = twoFavBreakfast.recipes.map { it.id }
        assertTrue("fluffy_pancakes" in returnedIds)
        assertTrue("shakshuka" in returnedIds)
        assertTrue(twoFavBreakfast.recipes.all { it.category == RecipeCategory.BREAKFAST })
    }

    @Test
    fun recipeSuggestionsWidget_updatesAutomaticallyWithTimeOfDayAndSupportsChevronStepping() {
        RecipeBookWidgets.clearInMemoryStateForTesting()
        val tz = TimeZone.getTimeZone("UTC")
        fun calendarAt(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Calendar {
            return Calendar.getInstance(tz).apply {
                set(year, month - 1, day, hour, minute, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }

        val repo = InMemoryRecipeBookRepository()

        // 1. Morning (8:00 AM): widget defaults to Breakfast with 3 suggestions
        val morningCal = calendarAt(2026, 11, 30, 8, 0)
        val morningState = RecipeBookWidgets.resolveWidgetState(
            context = null,
            repository = repo,
            calendar = morningCal
        )
        assertEquals(MealTimeOfDay.BREAKFAST, morningState.mealTime)
        assertEquals("Breakfast Suggestions", morningState.headerTitle)
        assertEquals(3, morningState.suggestions.size)

        // 2. User steps '<' to Dinner during morning (8:15 AM): stays on Dinner within same morning window
        val morningLaterCal = calendarAt(2026, 11, 30, 8, 15)
        assertEquals(
            MealTimeOfDay.DINNER,
            RecipeBookWidgets.stepSelectedMealTime(context = null, delta = -1, calendar = morningLaterCal)
        )
        assertEquals(
            MealTimeOfDay.DINNER,
            RecipeBookWidgets.resolveWidgetState(
                context = null,
                repository = repo,
                calendar = calendarAt(2026, 11, 30, 10, 30)
            ).mealTime
        )

        // 3. Time of day reaches 11:05 AM (Lunch window): widget automatically updates itself to Lunch
        val lunchCal = calendarAt(2026, 11, 30, 11, 5)
        val lunchState = RecipeBookWidgets.resolveWidgetState(
            context = null,
            repository = repo,
            calendar = lunchCal
        )
        assertEquals(MealTimeOfDay.LUNCH, lunchState.mealTime)
        assertEquals("Lunch Suggestions", lunchState.headerTitle)
        assertEquals(3, lunchState.suggestions.size)

        // User steps '>' during Lunch to Dinner, then '>' to Breakfast
        assertEquals(
            MealTimeOfDay.DINNER,
            RecipeBookWidgets.stepSelectedMealTime(context = null, delta = 1, calendar = lunchCal)
        )
        assertEquals(
            MealTimeOfDay.BREAKFAST,
            RecipeBookWidgets.stepSelectedMealTime(context = null, delta = 1, calendar = lunchCal)
        )

        // 4. Time of day reaches 4:00 PM (Dinner window): widget automatically updates itself to Dinner
        val dinnerCal = calendarAt(2026, 11, 30, 16, 0)
        val dinnerState = RecipeBookWidgets.resolveWidgetState(
            context = null,
            repository = repo,
            calendar = dinnerCal
        )
        assertEquals(MealTimeOfDay.DINNER, dinnerState.mealTime)
        assertEquals("Dinner Suggestions", dinnerState.headerTitle)
        assertEquals(3, dinnerState.suggestions.size)

        // Overnight (1:30 AM next calendar date) belongs to the same overnight Dinner slot
        assertEquals(
            MealTimeOfDay.currentWindowSlotKey(calendarAt(2026, 11, 30, 22, 0)),
            MealTimeOfDay.currentWindowSlotKey(calendarAt(2026, 12, 1, 1, 30))
        )

        // 5. Next morning at 5:00 AM: automatically transitions back to Breakfast
        val nextMorningState = RecipeBookWidgets.resolveWidgetState(
            context = null,
            repository = repo,
            calendar = calendarAt(2026, 12, 1, 5, 0)
        )
        assertEquals(MealTimeOfDay.BREAKFAST, nextMorningState.mealTime)

        // Verify next transition timestamps (5 AM -> 11 AM -> 4 PM -> next day 5 AM)
        assertEquals(
            calendarAt(2026, 11, 30, 5, 0).timeInMillis,
            MealTimeOfDay.nextTransitionTimeMillis(calendarAt(2026, 11, 30, 2, 15).timeInMillis, tz)
        )
        assertEquals(
            calendarAt(2026, 11, 30, 11, 0).timeInMillis,
            MealTimeOfDay.nextTransitionTimeMillis(morningCal.timeInMillis, tz)
        )
        assertEquals(
            calendarAt(2026, 11, 30, 16, 0).timeInMillis,
            MealTimeOfDay.nextTransitionTimeMillis(lunchCal.timeInMillis, tz)
        )
        assertEquals(
            calendarAt(2026, 12, 1, 5, 0).timeInMillis,
            MealTimeOfDay.nextTransitionTimeMillis(dinnerCal.timeInMillis, tz)
        )

        RecipeBookWidgets.clearInMemoryStateForTesting()
    }

    @Test
    fun recipeSuggestionsWidget_togglesFavoriteAndComputesDistinctScrollableItemIds() {
        RecipeBookWidgets.clearInMemoryStateForTesting()
        val repo = InMemoryRecipeBookRepository()
        val initialBreakfast = RecipeBookWidgets.resolveWidgetState(
            context = null,
            repository = repo,
            mealTimeOverride = MealTimeOfDay.BREAKFAST
        )
        assertFalse(initialBreakfast.isFromFavorites)
        assertEquals(3, initialBreakfast.suggestions.size)

        val firstSuggestion = initialBreakfast.suggestions.first()
        assertTrue(
            RecipeBookWidgets.toggleRecipeFavoriteFromWidget(
                context = null,
                recipeId = firstSuggestion.id,
                repository = repo
            )
        )
        val afterStarState = RecipeBookWidgets.resolveWidgetState(
            context = null,
            repository = repo,
            mealTimeOverride = MealTimeOfDay.BREAKFAST
        )
        assertTrue(afterStarState.isFromFavorites)
        assertEquals(3, afterStarState.suggestions.size)
        assertTrue(firstSuggestion.id in afterStarState.favoriteRecipeIds)

        val itemIdsBreakfast = afterStarState.suggestions.mapIndexed { idx, recipe ->
            RecipeBookWidgets.computeRecipeListItemId(
                recipe = recipe,
                position = idx,
                mealTime = MealTimeOfDay.BREAKFAST,
                isFavorite = recipe.id in afterStarState.favoriteRecipeIds,
                palette = afterStarState.palette
            )
        }
        assertEquals(3, itemIdsBreakfast.distinct().size)

        val sameRecipeUnfavoritedId = RecipeBookWidgets.computeRecipeListItemId(
            recipe = firstSuggestion,
            position = 0,
            mealTime = MealTimeOfDay.BREAKFAST,
            isFavorite = false,
            palette = afterStarState.palette
        )
        val sameRecipeLunchId = RecipeBookWidgets.computeRecipeListItemId(
            recipe = firstSuggestion,
            position = 0,
            mealTime = MealTimeOfDay.LUNCH,
            isFavorite = true,
            palette = afterStarState.palette
        )
        assertFalse(itemIdsBreakfast.first() == sameRecipeUnfavoritedId)
        assertFalse(itemIdsBreakfast.first() == sameRecipeLunchId)

        // Pending widget navigation request round-trip
        RecipeBookEngine.requestWidgetNavigation(
            mealTime = MealTimeOfDay.DINNER,
            openRecipeId = "pan_seared_salmon",
            openCatalogSearch = false
        )
        val navReq = RecipeBookEngine.consumePendingWidgetNavigationRequest()
        assertEquals(MealTimeOfDay.DINNER, navReq?.mealTime)
        assertEquals("pan_seared_salmon", navReq?.openRecipeId)
        assertEquals(false, navReq?.openCatalogSearch)
        assertNull(RecipeBookEngine.consumePendingWidgetNavigationRequest())
        RecipeBookWidgets.clearInMemoryStateForTesting()
    }

    @Test
    fun getFavoriteRecipes_filtersMainListToOnlyFavorites() {
        val pancakes = RecipeBookEngine.BUILT_IN_RECIPES.first { it.id == "fluffy_pancakes" }.copy(isFavorite = true)
        val salmon = RecipeBookEngine.BUILT_IN_RECIPES.first { it.id == "pan_seared_salmon" }.copy(isFavorite = false)

        val favorites = RecipeBookEngine.getFavoriteRecipes(listOf(pancakes, salmon))
        assertEquals(1, favorites.size)
        assertEquals("fluffy_pancakes", favorites.first().id)
    }

    @Test
    fun scaleIngredientLine_handlesSmallAmountsWithoutZeroing_andFormatsEighthsAndUnicodeFractions() {
        val tinyScaled = RecipeBookEngine.scaleIngredientLine("1/4 tsp red pepper flakes", 6, 1)
        assertFalse("Scaled positive amount must never round to 0: $tinyScaled", tinyScaled.startsWith("0 "))

        assertEquals(
            "3/8 cup heavy cream",
            RecipeBookEngine.scaleIngredientLine("3/4 cup heavy cream", 4, 2),
        )
        assertEquals(
            "5/8 cup broth",
            RecipeBookEngine.scaleIngredientLine("1 1/4 cup broth", 4, 2),
        )
        assertEquals(
            "1 cup milk",
            RecipeBookEngine.scaleIngredientLine("½ cup milk", 2, 4),
        )
    }
}
