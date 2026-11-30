package com.example.toolbox.ui.tools

import com.example.toolbox.ui.theme.toolboxScreenBackground

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import com.example.toolbox.ui.theme.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.BreakfastDining
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RamenDining
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import com.example.toolbox.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.example.toolbox.ui.theme.FilledIconButton
import com.example.toolbox.ui.theme.FilledTonalButton
import com.example.toolbox.ui.theme.FilterChip
import androidx.compose.material3.FilterChipDefaults
import com.example.toolbox.ui.theme.FloatingActionButton
import com.example.toolbox.ui.theme.HorizontalHexagonShape
import com.example.toolbox.ui.theme.currentHexagonIconButtons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import com.example.toolbox.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.example.toolbox.ui.theme.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.toolbox.ui.theme.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

fun RecipeCategory.icon(): ImageVector = when (this) {
    RecipeCategory.BREAKFAST -> Icons.Default.BreakfastDining
    RecipeCategory.MAINS -> Icons.Default.DinnerDining
    RecipeCategory.PASTA_AND_GRAINS -> Icons.Default.RamenDining
    RecipeCategory.SOUPS_AND_SALADS -> Icons.Default.SoupKitchen
    RecipeCategory.SIDES_AND_SNACKS -> Icons.Default.LunchDining
    RecipeCategory.BAKING_AND_DESSERTS -> Icons.Default.BakeryDining
    RecipeCategory.SAUCES_AND_DRINKS -> Icons.Default.LocalCafe
}

fun MealTimeOfDay.icon(): ImageVector = when (this) {
    MealTimeOfDay.BREAKFAST -> Icons.Default.BreakfastDining
    MealTimeOfDay.LUNCH -> Icons.Default.LunchDining
    MealTimeOfDay.DINNER -> Icons.Default.DinnerDining
}

internal class RecipeCardActionDispatcher(
    val onDuplicateRecipe: (RecipeItem) -> Unit = {},
    val onAddIngredientsToTodo: (RecipeItem) -> Unit = {},
    val onSaveRecipeToNotes: (RecipeItem) -> Unit = {},
    val onCopyRecipe: (RecipeItem) -> Unit = {},
    val onShareRecipe: (RecipeItem) -> Unit = {},
)

internal val LocalRecipeCardActions = compositionLocalOf { RecipeCardActionDispatcher() }

private fun formatRecipePlainText(recipe: RecipeItem): String {
    return buildString {
        appendLine(recipe.name)
        appendLine("${recipe.subtitle} • ${recipe.category.displayName} • ${recipe.formattedTotalTime()} • ${recipe.servings} servings")
        appendLine()
        appendLine("Ingredients:")
        recipe.ingredients.forEach { ing ->
            appendLine("• $ing")
        }
        appendLine()
        appendLine("Instructions:")
        recipe.instructions.forEachIndexed { idx, step ->
            appendLine("${idx + 1}. $step")
        }
    }.trim()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecipeBookScreen(
    modifier: Modifier = Modifier,
    repository: RecipeBookRepository? = null,
    initialMealTime: MealTimeOfDay? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val repo = remember(repository) {
        repository ?: SharedPreferencesRecipeBookRepository(context)
    }

    var savedRecipes by remember { mutableStateOf(repo.getSavedRecipes()) }
    var customCatalog by remember { mutableStateOf(repo.getCustomCatalogRecipes()) }

    val allCatalog = remember(customCatalog, savedRecipes) {
        RecipeBookEngine.mergeCatalogRecipes(
            builtIn = RecipeBookEngine.BUILT_IN_RECIPES,
            customCatalog = customCatalog,
            savedRecipes = savedRecipes
        )
    }

    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCategory = selectedCategoryName?.let {
        runCatching { RecipeCategory.valueOf(it) }.getOrNull()
    }

    var selectedMealTimeName by rememberSaveable {
        mutableStateOf((initialMealTime ?: MealTimeOfDay.current()).name)
    }
    var lastObservedMealSlotKey by rememberSaveable {
        mutableStateOf(MealTimeOfDay.currentWindowSlotKey())
    }
    val selectedMealTime = remember(selectedMealTimeName) {
        runCatching { MealTimeOfDay.valueOf(selectedMealTimeName) }
            .getOrElse { MealTimeOfDay.current() }
    }

    // Multi-selection state (Section 5.5 of DESIGN_LANGUAGE.md)
    var isSelectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedIds by rememberSaveable { mutableStateOf(emptySet<String>()) }

    // Dialog states
    var isFabExpanded by remember { mutableStateOf(false) }
    var showMultiSelectOverflow by remember { mutableStateOf(false) }
    var inspectingRecipe by remember { mutableStateOf<RecipeItem?>(null) }
    var editingRecipe by remember { mutableStateOf<RecipeItem?>(null) }
    var prefillRecipe by remember { mutableStateOf<RecipeItem?>(null) }
    var isCreatingCustom by remember { mutableStateOf(false) }
    var initialCustomName by remember { mutableStateOf("") }
    var pendingDeleteRecipes by remember { mutableStateOf<List<RecipeItem>?>(null) }

    fun persistSaved(updated: List<RecipeItem>) {
        savedRecipes = updated
        repo.saveSavedRecipes(updated)
        RecipeBookWidgets.updateAllWidgets(context)
        val remainingIds = updated.filter { it.isFavorite }.map { it.id }.toSet()
        selectedIds = selectedIds.intersect(remainingIds)
        if (updated.none { it.isFavorite }) {
            isSelectionMode = false
        }
    }

    fun persistCustomCatalog(updated: List<RecipeItem>) {
        customCatalog = updated
        repo.saveCustomCatalogRecipes(updated)
        RecipeBookWidgets.updateAllWidgets(context)
    }

    fun exitSelectionMode() {
        isSelectionMode = false
        selectedIds = emptySet()
        showMultiSelectOverflow = false
    }

    fun closeSearch() {
        isSearchActive = false
        searchQuery = ""
        selectedCategoryName = null
        keyboardController?.hide()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, repo, initialMealTime) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                savedRecipes = repo.getSavedRecipes()
                customCatalog = repo.getCustomCatalogRecipes()
                if (initialMealTime == null) {
                    val currentSlot = MealTimeOfDay.currentWindowSlotKey()
                    if (currentSlot != lastObservedMealSlotKey) {
                        lastObservedMealSlotKey = currentSlot
                        selectedMealTimeName = MealTimeOfDay.current().name
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(RecipeBookEngine.pendingWidgetNavigationRequest) {
        val pending = RecipeBookEngine.consumePendingWidgetNavigationRequest() ?: return@LaunchedEffect
        val latestSaved = repo.getSavedRecipes()
        val latestCustom = repo.getCustomCatalogRecipes()
        savedRecipes = latestSaved
        customCatalog = latestCustom
        val latestAllCatalog = RecipeBookEngine.mergeCatalogRecipes(
            builtIn = RecipeBookEngine.BUILT_IN_RECIPES,
            customCatalog = latestCustom,
            savedRecipes = latestSaved
        )
        if (pending.mealTime != null) {
            selectedMealTimeName = pending.mealTime.name
            lastObservedMealSlotKey = MealTimeOfDay.currentWindowSlotKey()
        }
        if (pending.openRecipeId != null) {
            val targetRecipe = latestSaved.firstOrNull { it.id == pending.openRecipeId }
                ?: latestAllCatalog.firstOrNull { it.id == pending.openRecipeId }
            if (targetRecipe != null) {
                editingRecipe = null
                isCreatingCustom = false
                isSelectionMode = false
                selectedIds = emptySet()
                isSearchActive = false
                inspectingRecipe = targetRecipe
            }
        } else if (pending.openCatalogSearch) {
            inspectingRecipe = null
            editingRecipe = null
            isCreatingCustom = false
            exitSelectionMode()
            isSearchActive = true
        }
    }

    val isInSubScreen = isCreatingCustom || editingRecipe != null || inspectingRecipe != null

    BackHandler(enabled = !isInSubScreen && (isFabExpanded || isSelectionMode || isSearchActive)) {
        when {
            isFabExpanded -> isFabExpanded = false
            isSelectionMode -> exitSelectionMode()
            isSearchActive -> closeSearch()
        }
    }

    val matchingCatalogRecipes = remember(allCatalog, searchQuery, selectedCategory) {
        RecipeBookEngine.searchRecipes(
            catalog = allCatalog,
            query = searchQuery,
            category = selectedCategory
        )
    }

    val favoriteRecipes = remember(savedRecipes) {
        RecipeBookEngine.getFavoriteRecipes(savedRecipes)
    }

    val favoriteRecipeIds = remember(favoriteRecipes) {
        favoriteRecipes.map { it.id }.toSet()
    }

    val savedRecipeIds = remember(savedRecipes) {
        savedRecipes.map { it.id }.toSet()
    }

    val favoriteCount = favoriteRecipes.size

    val filteredFavoriteRecipes = remember(favoriteRecipes, selectedCategory) {
        if (selectedCategory == null) {
            favoriteRecipes
        } else {
            favoriteRecipes.filter { it.category == selectedCategory }
        }
    }

    val mealSuggestions = remember(selectedMealTime, savedRecipes, allCatalog) {
        RecipeBookEngine.suggestRecipesForMealTime(
            mealTime = selectedMealTime,
            savedRecipes = savedRecipes,
            catalog = allCatalog,
            maxCount = 3
        )
    }

    fun toggleRecipeFavoriteInBook(recipe: RecipeItem) {
        val (updatedSaved, updatedCustom) = RecipeBookEngine.toggleRecipeFavoriteInBookState(
            savedRecipes = savedRecipes,
            customCatalog = customCatalog,
            recipe = recipe
        )
        if (updatedCustom != customCatalog) {
            persistCustomCatalog(updatedCustom)
        }
        persistSaved(updatedSaved)
    }

    fun openDuplicateRecipeModal(recipe: RecipeItem) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        editingRecipe = null
        prefillRecipe = recipe
        initialCustomName = recipe.name
        isCreatingCustom = true
    }

    val recipeCardDispatcher = remember(savedRecipes, customCatalog, context) {
        RecipeCardActionDispatcher(
            onDuplicateRecipe = { recipe ->
                openDuplicateRecipeModal(recipe)
            },
            onAddIngredientsToTodo = { recipe ->
                CrossToolActions.saveTaskToTodoList(
                    context = context,
                    title = "Ingredients for ${recipe.name}",
                    notes = "${recipe.category.displayName} • ${recipe.servings} servings",
                    subtasks = recipe.ingredients,
                )
            },
            onSaveRecipeToNotes = { recipe ->
                CrossToolActions.saveTextToNotes(
                    context = context,
                    title = recipe.name,
                    content = formatRecipePlainText(recipe),
                    labels = listOf("Recipes"),
                )
            },
            onCopyRecipe = { recipe ->
                CrossToolActions.copyTextToClipboard(
                    context = context,
                    label = recipe.name,
                    text = formatRecipePlainText(recipe),
                )
            },
            onShareRecipe = { recipe ->
                CrossToolActions.shareText(
                    context = context,
                    title = recipe.name,
                    text = formatRecipePlainText(recipe),
                )
            },
        )
    }

    // ==================== FULL-SCREEN SUB-VIEWS ====================
    // Check editor state FIRST so tapping "Edit" from RecipeDetailFullScreenView takes over the screen,
    // and pressing Back returns cleanly to RecipeDetailFullScreenView (or root if inspectingRecipe == null).
    editingRecipe?.let { target ->
        RecipeEditorFullScreenView(
            modifier = modifier,
            initialRecipe = target,
            prefillName = target.name,
            onDismiss = { editingRecipe = null },
            onConfirm = { updated ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val favUpdated = updated.copy(isFavorite = true)
                if (savedRecipes.any { it.id == favUpdated.id }) {
                    persistSaved(RecipeBookEngine.updateSavedRecipe(savedRecipes, favUpdated))
                } else {
                    persistSaved(RecipeBookEngine.addRecipeToBook(savedRecipes, favUpdated))
                }
                val updatedCustom = if (customCatalog.any { it.id == favUpdated.id }) {
                    customCatalog.map { if (it.id == favUpdated.id) favUpdated else it }
                } else {
                    customCatalog + favUpdated
                }
                persistCustomCatalog(updatedCustom)
                if (inspectingRecipe?.id == favUpdated.id) {
                    inspectingRecipe = favUpdated
                }
                editingRecipe = null
            }
        )
        return
    }

    if (isCreatingCustom) {
        RecipeEditorFullScreenView(
            modifier = modifier,
            initialRecipe = null,
            prefillRecipe = prefillRecipe,
            prefillName = initialCustomName,
            onDismiss = {
                isCreatingCustom = false
                prefillRecipe = null
            },
            onConfirm = { created ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val favCreated = created.copy(isFavorite = true)
                persistCustomCatalog(customCatalog + favCreated)
                persistSaved(RecipeBookEngine.addRecipeToBook(savedRecipes, favCreated))
                isCreatingCustom = false
                prefillRecipe = null
            }
        )
        return
    }

    inspectingRecipe?.let { recipe ->
        val isSaved = recipe.id in savedRecipeIds
        val currentSavedVersion = savedRecipes.firstOrNull { it.id == recipe.id }
            ?: allCatalog.firstOrNull { it.id == recipe.id }
            ?: recipe
        RecipeDetailFullScreenView(
            modifier = modifier,
            recipe = currentSavedVersion,
            onDismiss = { inspectingRecipe = null },
            onToggleFavorite = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                toggleRecipeFavoriteInBook(currentSavedVersion)
                inspectingRecipe = if (currentSavedVersion.isFavorite && isSaved) {
                    currentSavedVersion.copy(isFavorite = false)
                } else {
                    currentSavedVersion.copy(isFavorite = true)
                }
            },
            onEditRecipe = {
                editingRecipe = currentSavedVersion
            }
        )
        return
    }

    CompositionLocalProvider(LocalRecipeCardActions provides recipeCardDispatcher) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .toolboxScreenBackground(MaterialTheme.colorScheme.background)
            .testTag("recipe_book_screen")
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // ==================== TOP TOOLBAR ====================
            val subtitleText = "$favoriteCount favorite${if (favoriteCount == 1) "" else "s"} • ${selectedMealTime.displayName} focus"
            val selectableRecipes = favoriteRecipes
            val allSelected = selectableRecipes.isNotEmpty() &&
                selectableRecipes.all { it.id in selectedIds }
            val deletableSelected = favoriteRecipes.filter { it.id in selectedIds }

            ToolboxTopBar(
                title = "Recipes",
                subtext = subtitleText,
                icon = Icons.Default.RestaurantMenu,
                selectionState = if (isSelectionMode) {
                    ToolboxTopBarSelectionState(
                        selectedCount = selectedIds.size,
                        totalCount = if (allSelected) selectedIds.size else selectableRecipes.size,
                        onToggleSelectAll = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedIds = if (allSelected) {
                                emptySet()
                            } else {
                                selectableRecipes.map { it.id }.toSet()
                            }
                        },
                        onCloseSelection = { exitSelectionMode() },
                        rowTestTag = "multi_select_toolbar",
                        closeButtonTestTag = "multi_select_close_button",
                        checkboxTestTag = "multi_select_all_checkbox",
                        countTextTestTag = "multi_select_count_text",
                        actions = {
                            IconButton(
                                onClick = {
                                    val selectedRecipe = (savedRecipes + allCatalog)
                                        .firstOrNull { it.id in selectedIds }
                                    if (selectedRecipe != null) {
                                        inspectingRecipe = selectedRecipe
                                    }
                                },
                                enabled = selectedIds.size == 1,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("multi_select_info_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Inspect Selected Recipe",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (deletableSelected.isNotEmpty()) {
                                        pendingDeleteRecipes = deletableSelected
                                    }
                                },
                                enabled = deletableSelected.isNotEmpty(),
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("multi_select_delete_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove Selected Recipes",
                                    tint = if (deletableSelected.isNotEmpty()) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { showMultiSelectOverflow = true },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("multi_select_overflow_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More Selection Options",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMultiSelectOverflow,
                                    onDismissRequest = { showMultiSelectOverflow = false },
                                    shape = RoundedCornerShape(16.dp),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    if (selectedIds.size == 1) {
                                        DropdownMenuItem(
                                            text = { Text("Edit Recipe") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Edit, contentDescription = null)
                                            },
                                            onClick = {
                                                showMultiSelectOverflow = false
                                                val target = (savedRecipes + allCatalog)
                                                    .firstOrNull { it.id in selectedIds }
                                                if (target != null) {
                                                    editingRecipe = target
                                                    exitSelectionMode()
                                                }
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Duplicate") },
                                            leadingIcon = {
                                                Icon(Icons.Default.ContentCopy, contentDescription = null)
                                            },
                                            onClick = {
                                                showMultiSelectOverflow = false
                                                val target = (savedRecipes + allCatalog)
                                                    .firstOrNull { it.id in selectedIds }
                                                exitSelectionMode()
                                                if (target != null) {
                                                    openDuplicateRecipeModal(target)
                                                }
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Remove Selected") },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        colors = MenuDefaults.itemColors(
                                            textColor = MaterialTheme.colorScheme.error,
                                            leadingIconColor = MaterialTheme.colorScheme.error
                                        ),
                                        enabled = deletableSelected.isNotEmpty(),
                                        onClick = {
                                            showMultiSelectOverflow = false
                                            if (deletableSelected.isNotEmpty()) {
                                                pendingDeleteRecipes = deletableSelected
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    )
                } else {
                    null
                },
                searchState = ToolboxTopBarSearchState(
                    isActive = isSearchActive,
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onOpenSearch = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isSearchActive = true
                    },
                    onCloseSearch = { closeSearch() },
                    placeholder = "Search recipes, ingredients, tags...",
                    searchContentDescription = "Search Recipe Catalog",
                    toggleButtonTestTag = "toggle_search_bar_button",
                    searchBarTestTag = "toolbar_search_bar",
                    closeButtonTestTag = "close_search_button",
                    inputTestTag = "recipe_search_input",
                    clearButtonTestTag = "recipe_search_clear",
                )
            )

            // Recipe Category Filter Pill Bar underneath the toolbar (mirrors PlantTypeFilterPillBar)
            RecipeCategoryFilterPillBar(
                selectedCategory = selectedCategory,
                onSelectCategory = { category ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedCategoryName = category?.name
                }
            )

            val recipeCategoryPillOptions = remember {
                listOf<RecipeCategory?>(null) + RecipeCategory.entries
            }

            // ==================== CONTENT AREA + SEARCH OVERLAY ====================
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                ToolboxPillHorizontalPager(
                    items = recipeCategoryPillOptions,
                    selectedItem = selectedCategory,
                    enabled = !isSelectionMode && !isSearchActive,
                    key = { _, cat -> cat?.name ?: "__ALL_RECIPES__" },
                    onSelectItem = { category ->
                        selectedCategoryName = category?.name
                    },
                    modifier = Modifier.fillMaxSize()
                ) { pageCategory ->
                    val isActivePage = pageCategory == selectedCategory
                    val pageFilteredFavorites = if (isActivePage) {
                        filteredFavoriteRecipes
                    } else {
                        remember(savedRecipes, pageCategory) {
                            val favs = savedRecipes.filter { it.isFavorite }
                            if (pageCategory == null) favs else favs.filter { it.category == pageCategory }
                        }
                    }

                    // Main Scrollable Tool Content (mirrors PlantScheduleScreen LazyColumn layout)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isActivePage) Modifier.testTag("saved_recipes_list") else Modifier),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 14.dp,
                            end = 16.dp,
                            bottom = 88.dp // Extra bottom padding for FAB
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 1. Time-of-Day Meal Suggestions Card (at the top, inspired by MonthActivitySummaryCard in Plants)
                        item(key = "meal_time_suggestions_card") {
                            MealTimeSuggestionsCard(
                                suggestionsResult = mealSuggestions,
                                favoriteRecipeIds = favoriteRecipeIds,
                                onSelectMealTime = { nextMealTime ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedMealTimeName = nextMealTime.name
                                },
                                onInspectRecipe = { recipe ->
                                    inspectingRecipe = recipe
                                },
                                onToggleFavoriteRecipe = { recipe ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    toggleRecipeFavoriteInBook(recipe)
                                }
                            )
                        }

                        // 2. Favorite Recipes Main List Card (inspired by YearViewScheduleCard in Plants)
                        item(key = "favorite_recipes_main_card") {
                            FavoriteRecipesScheduleCard(
                                favoriteRecipes = pageFilteredFavorites,
                                totalFavoriteCount = favoriteCount,
                                selectedCategory = pageCategory,
                                isSelectionMode = isSelectionMode,
                                selectedIds = selectedIds,
                                onClickRecipe = { recipe ->
                                    if (isSelectionMode) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedIds = if (recipe.id in selectedIds) {
                                            selectedIds - recipe.id
                                        } else {
                                            selectedIds + recipe.id
                                        }
                                        if (selectedIds.isEmpty()) {
                                            isSelectionMode = false
                                        }
                                    } else {
                                        inspectingRecipe = recipe
                                    }
                                },
                                onLongClickRecipe = { recipe ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (!isSelectionMode) {
                                        isSelectionMode = true
                                        selectedIds = setOf(recipe.id)
                                    } else {
                                        selectedIds = if (recipe.id in selectedIds) {
                                            selectedIds - recipe.id
                                        } else {
                                            selectedIds + recipe.id
                                        }
                                    }
                                },
                                onToggleFavorite = { recipe ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    toggleRecipeFavoriteInBook(recipe)
                                },
                                onEditRecipe = { recipe ->
                                    editingRecipe = recipe
                                },
                                onRemoveRecipe = { recipe ->
                                    pendingDeleteRecipes = listOf(recipe)
                                },
                                onBrowseCatalog = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isSearchActive = true
                                }
                            )
                        }
                    }
                }

                // Animated Search Overlay (Mirrors PlantScheduleScreen CatalogSearchOverlay)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isSearchActive && !isSelectionMode,
                    enter = fadeIn(animationSpec = tween(200)) + expandVertically(expandFrom = Alignment.Top),
                    exit = fadeOut(animationSpec = tween(180)) + shrinkVertically(shrinkTowards = Alignment.Top),
                    modifier = Modifier.fillMaxSize()
                ) {
                    ToolboxPillHorizontalPager(
                        items = recipeCategoryPillOptions,
                        selectedItem = selectedCategory,
                        key = { _, cat -> "search_${cat?.name ?: "ALL"}" },
                        onSelectItem = { category ->
                            selectedCategoryName = category?.name
                        },
                        modifier = Modifier.fillMaxSize()
                    ) { pageSearchCat ->
                        val pageMatchingRecipes = if (pageSearchCat == selectedCategory) {
                            matchingCatalogRecipes
                        } else {
                            remember(allCatalog, searchQuery, pageSearchCat) {
                                RecipeBookEngine.searchRecipes(
                                    catalog = allCatalog,
                                    query = searchQuery,
                                    category = pageSearchCat
                                )
                            }
                        }
                        RecipeCatalogSearchOverlay(
                            query = searchQuery,
                            selectedCategory = pageSearchCat,
                            matchingRecipes = pageMatchingRecipes,
                            favoriteRecipeIds = favoriteRecipeIds,
                            onToggleRecipe = { recipe ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                toggleRecipeFavoriteInBook(recipe)
                            },
                            onInspectRecipe = { recipe ->
                                inspectingRecipe = recipe
                            },
                            onCreateCustomWithName = { prefillName ->
                                prefillRecipe = null
                                initialCustomName = prefillName
                                isCreatingCustom = true
                            }
                        )
                    }
                }
            }
        }

        // Scrim overlay when speed dial FAB is expanded
        AnimatedVisibility(
            visible = isFabExpanded && !isSelectionMode,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        isFabExpanded = false
                    }
            )
        }

        // Speed dial FAB menu (hidden during multi-select, mirrors PlantScheduleScreen)
        if (!isSelectionMode) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedVisibility(
                    visible = isFabExpanded,
                    enter = fadeIn(tween(160)) + slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + expandVertically(),
                    exit = fadeOut(tween(120)) + slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(140)
                    ) + shrinkVertically()
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RecipeMiniFab(
                            label = "Add Recipe",
                            icon = Icons.Default.Add,
                            testTag = "add_custom_recipe_fab_button",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                isFabExpanded = false
                                prefillRecipe = null
                                initialCustomName = searchQuery.trim()
                                isCreatingCustom = true
                            }
                        )
                        RecipeMiniFab(
                            label = "Select Recipes",
                            icon = Icons.Default.Check,
                            testTag = "select_recipes_fab_button",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                isFabExpanded = false
                                isSearchActive = false
                                isSelectionMode = true
                                selectedIds = emptySet()
                            }
                        )
                    }
                }

                val addIconRotation by animateFloatAsState(
                    targetValue = if (isFabExpanded) 135f else 0f,
                    label = "recipe_fab_rotation"
                )

                FloatingActionButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isFabExpanded = !isFabExpanded
                    },
                    shape = CircleShape,
                    containerColor = if (isFabExpanded) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (isFabExpanded) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.testTag("recipe_fab_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = if (isFabExpanded) "Close recipe actions" else "Recipe actions",
                        modifier = Modifier.rotate(addIconRotation)
                    )
                }
            }
        }
    }

    // ==================== DIALOGS ====================
    pendingDeleteRecipes?.let { targets ->
        val isSingle = targets.size == 1
        AlertDialog(
            onDismissRequest = { pendingDeleteRecipes = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.errorContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isSingle) "Remove Recipe" else "Remove ${targets.size} Recipes",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            text = {
                val message = if (isSingle) {
                    "Remove \"${targets.first().name}\" from your saved recipes? You can always add it back from the recipe search catalog."
                } else {
                    "Remove ${targets.size} selected recipes from your saved recipes?"
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idsToRemove = targets.map { it.id }.toSet()
                        val removedItems = savedRecipes.filter { it.id in idsToRemove }
                        var nextCustom = customCatalog
                        for (removed in removedItems) {
                            val builtInMatch = RecipeBookEngine.BUILT_IN_RECIPES.firstOrNull { it.id == removed.id }
                            val hasCustomEdits = removed.isCustom ||
                                nextCustom.any { it.id == removed.id } ||
                                (builtInMatch != null && removed.copy(isFavorite = false) != builtInMatch.copy(isFavorite = false))
                            if (hasCustomEdits) {
                                val preserved = removed.copy(isFavorite = false)
                                nextCustom = if (nextCustom.any { it.id == preserved.id }) {
                                    nextCustom.map { if (it.id == preserved.id) preserved else it }
                                } else {
                                    nextCustom + preserved
                                }
                            }
                        }
                        if (nextCustom != customCatalog) {
                            persistCustomCatalog(nextCustom)
                        }
                        persistSaved(savedRecipes.filterNot { it.id in idsToRemove })
                        pendingDeleteRecipes = null
                        exitSelectionMode()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_recipe_button")
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteRecipes = null },
                    shape = CircleShape
                ) {
                    Text("Cancel")
                }
            }
        )
    }
    }
}

@Composable
private fun RecipeMiniFab(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
        SmallFloatingActionButton(
            onClick = onClick,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(icon, contentDescription = label)
        }
    }
}

@Composable
private fun RecipeCategoryFilterPillBar(
    selectedCategory: RecipeCategory?,
    onSelectCategory: (RecipeCategory?) -> Unit
) {
    ToolboxPillNavigationBar(
        barTestTag = "recipe_category_filter_bar",
        rowTestTag = "catalog_category_pills",
    ) {
        ToolboxPillNavigationItem(
            selected = selectedCategory == null,
            onClick = { onSelectCategory(null) },
            label = "All",
            testTag = "category_chip_ALL",
        )
        RecipeCategory.entries.forEach { category ->
            val isSelected = selectedCategory == category
            ToolboxPillNavigationItem(
                selected = isSelected,
                onClick = {
                    onSelectCategory(if (isSelected) null else category)
                },
                leadingIcon = category.icon(),
                label = category.displayName,
                testTag = "category_chip_${category.name}",
            )
        }
    }
}

@Composable
private fun MealTimeSuggestionsCard(
    suggestionsResult: MealTimeSuggestionsResult,
    favoriteRecipeIds: Set<String>,
    onSelectMealTime: (MealTimeOfDay) -> Unit,
    onInspectRecipe: (RecipeItem) -> Unit,
    onToggleFavoriteRecipe: (RecipeItem) -> Unit
) {
    val mealTime = suggestionsResult.mealTime
    val prevMeal = mealTime.previous()
    val nextMeal = mealTime.next()

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("meal_time_suggestions_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Chevron Header Row (mirrors MonthActivitySummaryCard in Plants)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onSelectMealTime(prevMeal) },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("prev_meal_time_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Previous meal (${prevMeal.displayName})",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "${mealTime.displayName} Suggestions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (suggestionsResult.isFromFavorites) {
                            "From your favorites • ${mealTime.timeWindowLabel}"
                        } else {
                            "From recipe book • ${mealTime.timeWindowLabel}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { onSelectMealTime(nextMeal) },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("next_meal_time_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Next meal (${nextMeal.displayName})",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick-Switch Meal Time Segment Row (Breakfast, Lunch, Dinner)
            val hexagonMealTabs = currentHexagonIconButtons()
            if (hexagonMealTabs) {
                Surface(
                    shape = HorizontalHexagonShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meal_time_selector_row"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.5.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MealTimeOfDay.entries.forEach { option ->
                            val isSelected = option == mealTime
                            Surface(
                                shape = HorizontalHexagonShape,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                },
                                border = if (isSelected) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(HorizontalHexagonShape)
                                    .clickable { onSelectMealTime(option) }
                                    .testTag("meal_time_tab_${option.name}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = option.icon(),
                                        contentDescription = null,
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = option.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meal_time_selector_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MealTimeOfDay.entries.forEach { option ->
                        val isSelected = option == mealTime
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectMealTime(option) }
                                .testTag("meal_time_tab_${option.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = option.icon(),
                                    contentDescription = null,
                                    tint = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = option.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Suggested Recipes Container (Primary/Theme colored when from Favorites, Tertiary/Accent when from Recipe Book)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (suggestionsResult.isFromFavorites) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (suggestionsResult.isFromFavorites) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_suggestions_list")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (suggestionsResult.isFromFavorites) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.tertiary
                                    }
                                )
                        )
                        Text(
                            text = if (suggestionsResult.isFromFavorites) {
                                "Suggested from Favorites"
                            } else {
                                "Suggested from Recipe Book"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (suggestionsResult.isFromFavorites) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                            modifier = Modifier.testTag("meal_suggestions_source_label")
                        )
                    }

                    suggestionsResult.recipes.forEach { recipe ->
                        val isFavorite = recipe.id in favoriteRecipeIds
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            border = BorderStroke(
                                width = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onInspectRecipe(recipe) }
                                .testTag("suggested_recipe_item_${recipe.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isFavorite) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = recipe.category.icon(),
                                        contentDescription = null,
                                        tint = if (isFavorite) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = recipe.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${recipe.subtitle} • ${recipe.formattedTotalTime()} • ${recipe.servings} servings",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = { onToggleFavoriteRecipe(recipe) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("suggested_favorite_button_${recipe.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isFavorite) {
                                            Icons.Default.Star
                                        } else {
                                            Icons.Default.StarBorder
                                        },
                                        contentDescription = if (isFavorite) {
                                            "Remove ${recipe.name} from Favorites"
                                        } else {
                                            "Add ${recipe.name} to Favorites"
                                        },
                                        tint = if (isFavorite) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteRecipesScheduleCard(
    favoriteRecipes: List<RecipeItem>,
    totalFavoriteCount: Int,
    selectedCategory: RecipeCategory?,
    isSelectionMode: Boolean,
    selectedIds: Set<String>,
    onClickRecipe: (RecipeItem) -> Unit,
    onLongClickRecipe: (RecipeItem) -> Unit,
    onToggleFavorite: (RecipeItem) -> Unit,
    onEditRecipe: (RecipeItem) -> Unit,
    onRemoveRecipe: (RecipeItem) -> Unit,
    onBrowseCatalog: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("favorite_recipes_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header (mirrors YearViewScheduleCard in Plants)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Favorite Recipes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap any recipe to cook • Long-press to multi-select",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (favoriteRecipes.isEmpty()) {
                // Empty Favorites State (mirrors schedule_empty_state in Plants)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("favorites_empty_state")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = selectedCategory?.icon() ?: Icons.Default.RestaurantMenu,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = if (selectedCategory != null && totalFavoriteCount > 0) {
                                "No favorite ${selectedCategory.displayName.lowercase()} recipes"
                            } else {
                                "No favorite recipes yet"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (selectedCategory != null && totalFavoriteCount > 0) {
                                "You have no favorite ${selectedCategory.displayName.lowercase()} recipes yet. Browse the recipe book to star some or select another category above."
                            } else {
                                "Star recipes from today's suggestions above or browse the recipe book catalog to build your personal favorites list."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = onBrowseCatalog,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("browse_recipe_catalog_button")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Browse Recipe Book")
                        }
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("favorite_recipes_list")
                ) {
                    favoriteRecipes.forEach { recipe ->
                        val isSelected = recipe.id in selectedIds
                        SavedRecipeCard(
                            recipe = recipe,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onClick = { onClickRecipe(recipe) },
                            onLongClick = { onLongClickRecipe(recipe) },
                            onToggleFavorite = { onToggleFavorite(recipe) },
                            onEdit = { onEditRecipe(recipe) },
                            onRemove = { onRemoveRecipe(recipe) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeCatalogSearchOverlay(
    query: String,
    selectedCategory: RecipeCategory?,
    matchingRecipes: List<RecipeItem>,
    favoriteRecipeIds: Set<String>,
    onToggleRecipe: (RecipeItem) -> Unit,
    onInspectRecipe: (RecipeItem) -> Unit,
    onCreateCustomWithName: (String) -> Unit
) {
    Surface(
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxSize()
            .toolboxScreenBackground(MaterialTheme.colorScheme.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("catalog_search_overlay")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .testTag("catalog_results_section"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 12.dp,
                    end = 16.dp,
                    bottom = 88.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "catalog_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            val headerTitle = when {
                                query.isNotBlank() -> "Search Results (${matchingRecipes.size})"
                                selectedCategory != null -> "${selectedCategory.displayName} (${matchingRecipes.size})"
                                else -> "Recipe Catalog (${matchingRecipes.size})"
                            }
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap ★ to add recipes to your favorites list",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (matchingRecipes.isEmpty()) {
                    item(key = "catalog_empty") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No recipes found matching \"$query\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Create a custom recipe with your own ingredients and steps.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                FilledTonalButton(
                                    onClick = { onCreateCustomWithName(query.trim()) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("create_custom_from_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Create \"${query.trim()}\"")
                                }
                            }
                        }
                    }
                } else {
                    items(matchingRecipes, key = { "catalog_${it.id}" }) { recipe ->
                        val isAlreadyAdded = recipe.id in favoriteRecipeIds
                        CatalogRecipeResultCard(
                            recipe = recipe,
                            isAlreadyAdded = isAlreadyAdded,
                            onToggle = { onToggleRecipe(recipe) },
                            onInspect = { onInspectRecipe(recipe) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CatalogRecipeResultCard(
    recipe: RecipeItem,
    isAlreadyAdded: Boolean,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggle: () -> Unit,
    onInspect: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onInspect,
                onLongClick = onLongClick
            )
            .testTag("catalog_recipe_card_${recipe.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            }
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = when {
                isSelected -> MaterialTheme.colorScheme.primary
                isAlreadyAdded -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onInspect() },
                    modifier = Modifier.testTag("select_checkbox_${recipe.id}")
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = recipe.category.icon(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = recipe.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f)
                    ) {
                        Text(
                            text = recipe.category.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "${recipe.subtitle} • ${recipe.formattedTotalTime()} • ${recipe.servings} servings",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${recipe.ingredients.size} ingredients: ${recipe.ingredients.take(3).joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isSelectionMode) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggle,
                        modifier = Modifier.testTag(
                            if (isAlreadyAdded) {
                                "added_recipe_button_${recipe.id}"
                            } else {
                                "add_recipe_button_${recipe.id}"
                            }
                        )
                    ) {
                        Icon(
                            imageVector = if (isAlreadyAdded) {
                                Icons.Default.Star
                            } else {
                                Icons.Default.StarBorder
                            },
                            contentDescription = if (isAlreadyAdded) {
                                "Remove ${recipe.name} from Recipe Book"
                            } else {
                                "Add ${recipe.name} to Recipe Book"
                            },
                            tint = if (isAlreadyAdded) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.testTag("catalog_overflow_${recipe.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Recipe Options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            val recipeActions = LocalRecipeCardActions.current
                            DropdownMenuItem(
                                text = { Text("Info") },
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onInspect()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isAlreadyAdded) "Remove" else "Add to Recipes"
                                    )
                                },
                                leadingIcon = {
                                    if (isAlreadyAdded) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.StarBorder,
                                            contentDescription = null
                                        )
                                    }
                                },
                                colors = if (isAlreadyAdded) {
                                    MenuDefaults.itemColors(
                                        textColor = MaterialTheme.colorScheme.error,
                                        leadingIconColor = MaterialTheme.colorScheme.error
                                    )
                                } else {
                                    MenuDefaults.itemColors()
                                },
                                onClick = {
                                    showMenu = false
                                    onToggle()
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Duplicate") },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    recipeActions.onDuplicateRecipe(recipe)
                                },
                                modifier = Modifier.testTag("duplicate_catalog_recipe_${recipe.id}")
                            )
                            DropdownMenuItem(
                                text = { Text("Add Ingredients to To Do") },
                                leadingIcon = { Icon(Icons.Default.Checklist, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    recipeActions.onAddIngredientsToTodo(recipe)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Save Recipe to Notes") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    recipeActions.onSaveRecipeToNotes(recipe)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Copy Recipe") },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    recipeActions.onCopyRecipe(recipe)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Share") },
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    recipeActions.onShareRecipe(recipe)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun SavedRecipeCard(
    recipe: RecipeItem,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit
) {
    var showOverflow by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("saved_recipe_card_${recipe.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            }
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isSelectionMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onClick() },
                        modifier = Modifier.testTag("select_checkbox_${recipe.id}")
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = recipe.category.icon(),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = recipe.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (recipe.isCustom) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Custom",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "${recipe.subtitle} • ${recipe.category.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isSelectionMode) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("favorite_recipe_button_${recipe.id}")
                    ) {
                        Icon(
                            imageVector = if (recipe.isFavorite) {
                                Icons.Default.Star
                            } else {
                                Icons.Default.StarBorder
                            },
                            contentDescription = if (recipe.isFavorite) {
                                "Remove from Favorites"
                            } else {
                                "Add to Favorites"
                            },
                            tint = if (recipe.isFavorite) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showOverflow = true },
                            modifier = Modifier.testTag("saved_recipe_overflow_${recipe.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflow,
                            onDismissRequest = { showOverflow = false },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            val recipeActions = LocalRecipeCardActions.current
                            DropdownMenuItem(
                                text = { Text("Cook") },
                                leadingIcon = {
                                    Icon(Icons.Default.Restaurant, contentDescription = null)
                                },
                                onClick = {
                                    showOverflow = false
                                    onClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (recipe.isFavorite) "Remove from Favorites" else "Add to Favorites") },
                                leadingIcon = {
                                    Icon(
                                        if (recipe.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showOverflow = false
                                    onToggleFavorite()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit") },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                },
                                onClick = {
                                    showOverflow = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Duplicate") },
                                leadingIcon = {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                                },
                                onClick = {
                                    showOverflow = false
                                    recipeActions.onDuplicateRecipe(recipe)
                                },
                                modifier = Modifier.testTag("duplicate_saved_recipe_${recipe.id}")
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Add Ingredients to To Do") },
                                leadingIcon = {
                                    Icon(Icons.Default.Checklist, contentDescription = null)
                                },
                                onClick = {
                                    showOverflow = false
                                    recipeActions.onAddIngredientsToTodo(recipe)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Save Recipe to Notes") },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null)
                                },
                                onClick = {
                                    showOverflow = false
                                    recipeActions.onSaveRecipeToNotes(recipe)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Copy Recipe") },
                                leadingIcon = {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                                },
                                onClick = {
                                    showOverflow = false
                                    recipeActions.onCopyRecipe(recipe)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Share") },
                                leadingIcon = {
                                    Icon(Icons.Default.Share, contentDescription = null)
                                },
                                onClick = {
                                    showOverflow = false
                                    recipeActions.onShareRecipe(recipe)
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Remove") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                colors = MenuDefaults.itemColors(
                                    textColor = MaterialTheme.colorScheme.error,
                                    leadingIconColor = MaterialTheme.colorScheme.error
                                ),
                                onClick = {
                                    showOverflow = false
                                    onRemove()
                                },
                                modifier = Modifier.testTag("menu_remove_recipe_${recipe.id}")
                            )
                        }
                    }
                }
            }

            // Metadata Badges Row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RecipeMetricPill(
                    icon = Icons.Default.Timer,
                    label = "Total ${recipe.formattedTotalTime()}"
                )
                RecipeMetricPill(
                    icon = Icons.Default.Restaurant,
                    label = "${recipe.servings} servings"
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = "${recipe.ingredients.size} ingredients • ${recipe.instructions.size} steps • ${recipe.difficulty.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeMetricPill(
    icon: ImageVector,
    label: String
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecipeDetailFullScreenView(
    recipe: RecipeItem,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditRecipe: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var activeServings by remember(recipe.id, recipe.servings) {
        mutableIntStateOf(recipe.servings)
    }
    val checkedIngredients = remember(recipe.id) { mutableStateListOf<Int>() }
    val completedSteps = remember(recipe.id) { mutableStateListOf<Int>() }
    val scaledIngredients = remember(recipe, activeServings) {
        recipe.scaledIngredients(activeServings)
    }

    BackHandler(onBack = onDismiss)

    Column(
        modifier = modifier
            .fillMaxSize()
            .toolboxScreenBackground(MaterialTheme.colorScheme.background)
            .testTag("recipe_detail_dialog")
    ) {
        ToolboxTopBar(
            title = recipe.name,
            subtext = "${recipe.subtitle} • ${recipe.category.displayName}",
            icon = recipe.category.icon(),
            onNavigateBack = onDismiss,
            additionalBackButtonTestTag = "close_recipe_detail_button",
            actions = {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("detail_favorite_button")
                ) {
                    Icon(
                        imageVector = if (recipe.isFavorite) {
                            Icons.Default.Star
                        } else {
                            Icons.Default.StarBorder
                        },
                        contentDescription = "Toggle Favorite",
                        tint = if (recipe.isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onEditRecipe,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("detail_edit_recipe_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Recipe",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Time & Difficulty Overview Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Prep",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                        )
                        Text(
                            text = recipe.formattedPrepTime(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Cook",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                        )
                        Text(
                            text = recipe.formattedCookTime(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Total",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                        )
                        Text(
                            text = recipe.formattedTotalTime(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Difficulty",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                        )
                        Text(
                            text = recipe.difficulty.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // Interactive Servings Scaler
            val decrementServings = {
                if (activeServings > 1) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeServings -= 1
                }
            }
            val incrementServings = {
                if (activeServings < 50) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeServings += 1
                }
            }
            val currentOnDecrement by rememberUpdatedState(decrementServings)
            val currentOnIncrement by rememberUpdatedState(incrementServings)
            val decrementInteractionSource = remember { MutableInteractionSource() }
            val incrementInteractionSource = remember { MutableInteractionSource() }
            val isDecrementPressed by decrementInteractionSource.collectIsPressedAsState()
            val isIncrementPressed by incrementInteractionSource.collectIsPressedAsState()

            LaunchedEffect(isDecrementPressed) {
                if (isDecrementPressed) {
                    delay(400L)
                    while (true) {
                        currentOnDecrement()
                        delay(80L)
                    }
                }
            }

            LaunchedEffect(isIncrementPressed) {
                if (isIncrementPressed) {
                    delay(400L)
                    while (true) {
                        currentOnIncrement()
                        delay(80L)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Servings Scaler",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (activeServings == recipe.servings) {
                                "Original recipe yield"
                            } else {
                                "Scaled from ${recipe.servings} servings"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledIconButton(
                            onClick = decrementServings,
                            enabled = activeServings > 1,
                            interactionSource = decrementInteractionSource,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("servings_decrease_button"),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Decrease Servings",
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Box(
                            modifier = Modifier.widthIn(min = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$activeServings",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.testTag("active_servings_text")
                            )
                        }

                        FilledIconButton(
                            onClick = incrementServings,
                            enabled = activeServings < 50,
                            interactionSource = incrementInteractionSource,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("servings_increase_button"),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Increase Servings",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Ingredients Section (Interactive Checklist)
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Ingredients (${scaledIngredients.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    scaledIngredients.forEachIndexed { index, line ->
                        val isChecked = index in checkedIngredients
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isChecked) {
                                        checkedIngredients.remove(index)
                                    } else {
                                        checkedIngredients.add(index)
                                    }
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                                .testTag("ingredient_row_$index"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (isChecked) {
                                    TextDecoration.LineThrough
                                } else {
                                    TextDecoration.None
                                },
                                color = if (isChecked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }

            // Step-by-Step Instructions Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Instructions (${recipe.instructions.size} steps)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                recipe.instructions.forEachIndexed { idx, step ->
                    val isStepDone = idx in completedSteps
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isStepDone) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isStepDone) {
                                    completedSteps.remove(idx)
                                } else {
                                    completedSteps.add(idx)
                                }
                            }
                            .testTag("instruction_step_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isStepDone) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isStepDone) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (isStepDone) {
                                    TextDecoration.LineThrough
                                } else {
                                    TextDecoration.None
                                },
                                color = if (isStepDone) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Chef's Notes
            if (recipe.notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Chef's Note",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = recipe.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            // Tags
            if (recipe.tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    recipe.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeEditorFullScreenView(
    initialRecipe: RecipeItem?,
    prefillRecipe: RecipeItem? = null,
    prefillName: String,
    onDismiss: () -> Unit,
    onConfirm: (RecipeItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val isEditing = initialRecipe != null
    val templateRecipe = initialRecipe ?: prefillRecipe
    val startName = templateRecipe?.name ?: prefillName
    var nameField by remember {
        mutableStateOf(
            TextFieldValue(
                text = startName,
                selection = TextRange(0, startName.length)
            )
        )
    }
    var subtitle by remember { mutableStateOf(templateRecipe?.subtitle ?: "Homemade Recipe") }
    var category by remember { mutableStateOf(templateRecipe?.category ?: RecipeCategory.MAINS) }
    var difficulty by remember { mutableStateOf(templateRecipe?.difficulty ?: RecipeDifficulty.EASY) }
    var prepMinutesText by remember {
        mutableStateOf((templateRecipe?.prepTimeMinutes ?: 15).toString())
    }
    var cookMinutesText by remember {
        mutableStateOf((templateRecipe?.cookTimeMinutes ?: 20).toString())
    }
    var servingsText by remember {
        mutableStateOf((templateRecipe?.servings ?: 4).toString())
    }
    var ingredientsText by remember {
        mutableStateOf(
            templateRecipe?.ingredients?.joinToString("\n")
                ?: "2 cups flour\n1 tsp kosher salt\n2 tbsp olive oil"
        )
    }
    var instructionsText by remember {
        mutableStateOf(
            templateRecipe?.instructions?.joinToString("\n")
                ?: "Prep and measure all ingredients.\nCook over medium heat until golden and tender.\nSeason to taste and serve warm."
        )
    }
    var notesText by remember {
        mutableStateOf(templateRecipe?.notes ?: "")
    }

    val nameFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(80)
        runCatching { nameFocusRequester.requestFocus() }
        keyboardController?.show()
    }

    val parsedIngredients = ingredientsText
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val parsedInstructions = instructionsText
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    val prepVal = prepMinutesText.toIntOrNull()?.coerceIn(0, 1440) ?: 0
    val cookVal = cookMinutesText.toIntOrNull()?.coerceIn(0, 1440) ?: 0
    val servingsVal = servingsText.toIntOrNull()?.coerceIn(1, 100) ?: 4

    val isValid = nameField.text.trim().isNotEmpty() &&
        parsedIngredients.isNotEmpty() &&
        parsedInstructions.isNotEmpty()

    BackHandler(onBack = onDismiss)

    Column(
        modifier = modifier
            .fillMaxSize()
            .toolboxScreenBackground(MaterialTheme.colorScheme.background)
            .imePadding()
            .testTag("recipe_editor_dialog")
    ) {
        ToolboxTopBar(
            title = if (isEditing) "Edit Recipe" else "Add Recipe",
            subtext = "Customize ingredients, steps, and cook times",
            icon = if (isEditing) Icons.Default.Edit else Icons.Default.Add,
            onNavigateBack = onDismiss
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Context Preview Card (Section 5.2 of DESIGN_LANGUAGE.md)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = category.icon(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = nameField.text.trim().ifEmpty { "Recipe Name" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${category.displayName} • ${RecipeBookEngine.formatDurationMinutes(prepVal + cookVal)} • $servingsVal servings",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = nameField,
                onValueChange = { nameField = it },
                label = { Text("Recipe Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    if (nameField.text.isNotEmpty()) {
                        IconButton(onClick = { nameField = TextFieldValue("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear recipe name")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(nameFocusRequester)
                    .testTag("custom_recipe_name_input")
            )

            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { Text("Cuisine or Subtitle") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_recipe_subtitle_input")
            )

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RecipeCategory.entries) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.displayName) },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.icon(),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = RoundedCornerShape(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = prepMinutesText,
                    onValueChange = { prepMinutesText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Prep (min)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_recipe_prep_input")
                )
                OutlinedTextField(
                    value = cookMinutesText,
                    onValueChange = { cookMinutesText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Cook (min)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_recipe_cook_input")
                )
                OutlinedTextField(
                    value = servingsText,
                    onValueChange = { servingsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Servings") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_recipe_servings_input")
                )
            }

            Text(
                text = "Difficulty",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecipeDifficulty.entries.forEach { diff ->
                    FilterChip(
                        selected = difficulty == diff,
                        onClick = { difficulty = diff },
                        label = { Text(diff.displayName) },
                        shape = RoundedCornerShape(20.dp)
                    )
                }
            }

            OutlinedTextField(
                value = ingredientsText,
                onValueChange = { ingredientsText = it },
                label = { Text("Ingredients (one per line)") },
                minLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_recipe_ingredients_input")
            )

            OutlinedTextField(
                value = instructionsText,
                onValueChange = { instructionsText = it },
                label = { Text("Instructions (one step per line)") },
                minLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_recipe_instructions_input")
            )

            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Chef's Notes (optional)") },
                minLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_recipe_notes_input")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    shape = CircleShape
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        val result = RecipeItem(
                            id = initialRecipe?.id ?: "custom_recipe_${java.util.UUID.randomUUID()}",
                            name = nameField.text.trim(),
                            subtitle = subtitle.trim().ifEmpty { "Homemade Recipe" },
                            category = category,
                            prepTimeMinutes = prepVal,
                            cookTimeMinutes = cookVal,
                            servings = servingsVal,
                            difficulty = difficulty,
                            ingredients = parsedIngredients,
                            instructions = parsedInstructions,
                            tags = templateRecipe?.tags ?: setOf("Custom"),
                            notes = notesText.trim(),
                            isFavorite = initialRecipe?.isFavorite ?: true,
                            isCustom = initialRecipe?.isCustom ?: true
                        )
                        onConfirm(result)
                    },
                    enabled = isValid,
                    shape = CircleShape,
                    modifier = Modifier.testTag("save_custom_recipe_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isEditing) "Save Changes" else "Add Recipe",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
