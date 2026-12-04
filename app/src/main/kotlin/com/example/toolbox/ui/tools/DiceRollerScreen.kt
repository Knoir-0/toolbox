package com.example.toolbox.ui.tools

import com.example.toolbox.ui.main.Tool

import com.example.toolbox.ui.theme.toolboxScreenBackground

import android.content.Context
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import com.example.toolbox.ui.theme.CircleShape
import com.example.toolbox.ui.theme.HorizontalHexagonShape
import com.example.toolbox.ui.theme.currentHexagonIconButtons
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import com.example.toolbox.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.toolbox.ui.theme.FilledIconButton
import com.example.toolbox.ui.theme.FilledTonalButton
import com.example.toolbox.ui.theme.FilledTonalIconButton
import com.example.toolbox.ui.theme.FloatingActionButton
import com.example.toolbox.ui.theme.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import com.example.toolbox.ui.theme.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import com.example.toolbox.ui.theme.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.toolbox.ui.theme.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.toolbox.ui.theme.ToolboxTheme
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

enum class DieType(val sides: Int, val label: String, val polygonSides: Int) {
  D4(4, "d4", 3),
  D6(6, "d6", 4),
  D8(8, "d8", 4),
  D10(10, "d10", 5),
  D12(12, "d12", 10),
  D20(20, "d20", 6),
  D100(100, "d100", 8),
}

enum class RollMode(val label: String) {
  DISADVANTAGE("Disadvantage"),
  NORMAL("Normal"),
  ADVANTAGE("Advantage"),
}

enum class HistorySortOrder(val label: String) {
  NEWEST_FIRST("Newest"),
  OLDEST_FIRST("Oldest"),
  HIGHEST_TOTAL("Highest"),
  LOWEST_TOTAL("Lowest"),
}

data class DiceRollResult(
  val id: Long,
  val dieType: DieType,
  val diceCount: Int,
  val modifier: Int,
  val rollMode: RollMode,
  val keptRolls: List<Int>,
  val droppedRolls: List<Int> = emptyList(),
  val total: Int,
  val label: String? = null,
  val spellId: String? = null,
) {
  val notation: String
    get() {
      if (diceCount <= 0) return modifier.toString()
      val base = "${diceCount}${dieType.label}"
      val modeSuffix = when (rollMode) {
        RollMode.NORMAL -> ""
        RollMode.ADVANTAGE -> " (Adv)"
        RollMode.DISADVANTAGE -> " (Dis)"
      }
      val modSuffix = when {
        modifier > 0 -> " + $modifier"
        modifier < 0 -> " - ${-modifier}"
        else -> ""
      }
      return "$base$modeSuffix$modSuffix"
    }

  val breakdown: String
    get() {
      if (keptRolls.isEmpty()) {
        return "Fixed: $total"
      }
      val rollsPart = if (droppedRolls.isNotEmpty()) {
        "Kept ${keptRolls.joinToString(", ")} · Dropped ${droppedRolls.joinToString(", ")}"
      } else {
        "Rolls: ${keptRolls.joinToString(", ")}"
      }
      val modPart = when {
        modifier > 0 -> " (+$modifier)"
        modifier < 0 -> " ($modifier)"
        else -> ""
      }
      return "$rollsPart$modPart"
    }

  val isNatural20: Boolean
    get() = dieType == DieType.D20 && keptRolls.size == 1 && keptRolls.first() == 20

  val isNatural1: Boolean
    get() = dieType == DieType.D20 && keptRolls.size == 1 && keptRolls.first() == 1
}

const val DICE_JAIL_CONSECUTIVE_NAT_1_THRESHOLD = 2
const val DICE_JAIL_BADGE_TEXT = "🔒 SENT TO DICE JAIL · 2× NAT 1!"
const val DICE_JAIL_SUBTEXT = "🔒 Dice Jail! Two Nat 1s — d20 quarantined"

/**
 * Counts how many consecutive Natural 1 rolls (`1d20` resulting in a kept `1`) appear at the head
 * (most recent end) of [history].
 */
fun countConsecutiveNatural1s(history: List<DiceRollResult>): Int {
  var streak = 0
  for (roll in history) {
    if (roll.isNatural1) {
      streak++
    } else {
      break
    }
  }
  return streak
}

/**
 * Returns `true` when the most recent rolls in [history] trigger the **Dice Jail** easter egg
 * (at least [threshold] consecutive Natural 1s on a D20, defaulting to 2).
 */
fun isInDiceJail(
  history: List<DiceRollResult>,
  threshold: Int = DICE_JAIL_CONSECUTIVE_NAT_1_THRESHOLD,
): Boolean = countConsecutiveNatural1s(history) >= threshold.coerceAtLeast(2)

/**
 * Resolves the linked SRD [DndSpell.id] when saving a roll: links back to [activeSpellId] only when
 * the roll originated from a spell/weapon entry and the user saved it without changing its name.
 */
internal fun resolveLinkedSpellIdForSave(
  savedName: String,
  activeSpellId: String?,
): String? {
  if (activeSpellId.isNullOrBlank()) return null
  val spell = DndSpellCatalog.findById(activeSpellId) ?: return null
  return if (savedName.trim() == spell.name) spell.id else null
}

data class SavedDiceRoll(
  val id: String = java.util.UUID.randomUUID().toString(),
  val name: String,
  val dieType: DieType,
  val diceCount: Int,
  val modifier: Int,
  val rollMode: RollMode = RollMode.NORMAL,
  val spellId: String? = null,
) {
  val linkedSpell: DndSpell?
    get() = DndSpellCatalog.findById(spellId)

  val notation: String
    get() {
      if (diceCount <= 0) return modifier.toString()
      val base = "${diceCount}${dieType.label}"
      val modeSuffix = when (rollMode) {
        RollMode.NORMAL -> ""
        RollMode.ADVANTAGE -> " (Adv)"
        RollMode.DISADVANTAGE -> " (Dis)"
      }
      val modSuffix = when {
        modifier > 0 -> " + $modifier"
        modifier < 0 -> " - ${-modifier}"
        else -> ""
      }
      return "$base$modeSuffix$modSuffix"
    }

  fun toJson(): JSONObject {
    val obj = JSONObject()
    obj.put("id", id)
    obj.put("name", name)
    obj.put("dieType", dieType.name)
    obj.put("diceCount", diceCount)
    obj.put("modifier", modifier)
    obj.put("rollMode", rollMode.name)
    if (!spellId.isNullOrBlank()) {
      obj.put("spellId", spellId)
    }
    return obj
  }

  companion object {
    fun fromJson(obj: JSONObject): SavedDiceRoll {
      val id = obj.optString("id", java.util.UUID.randomUUID().toString())
      val name = obj.optString("name", "Custom Roll")
      val dieType = try {
        DieType.valueOf(obj.optString("dieType", DieType.D20.name))
      } catch (_: Exception) {
        DieType.D20
      }
      // 0 dice is a valid fixed-damage preset (e.g. Blowgun deals a flat 1 Piercing).
      val diceCount = obj.optInt("diceCount", 1).coerceIn(0, 20)
      val modifier = obj.optInt("modifier", 0).coerceIn(-20, 40)
      val rollMode = try {
        RollMode.valueOf(obj.optString("rollMode", RollMode.NORMAL.name))
      } catch (_: Exception) {
        RollMode.NORMAL
      }
      val spellId = obj.optString("spellId", "").takeIf { it.isNotBlank() }
      return SavedDiceRoll(
        id = id,
        name = name,
        dieType = dieType,
        diceCount = diceCount,
        modifier = modifier,
        rollMode = rollMode,
        spellId = spellId,
      )
    }
  }
}

class DiceRollerPreferences(private val sharedPreferences: SharedPreferences) {
  companion object {
    const val PREFS_NAME = "dice_roller_preferences"
    const val KEY_SAVED_ROLLS_JSON = "saved_rolls_json"
  }

  constructor(context: Context) : this(
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  )

  fun loadSavedRolls(): List<SavedDiceRoll> {
    val jsonString = sharedPreferences.getString(KEY_SAVED_ROLLS_JSON, null) ?: return emptyList()
    return try {
      val array = JSONArray(jsonString)
      val list = mutableListOf<SavedDiceRoll>()
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        list.add(SavedDiceRoll.fromJson(obj))
      }
      list
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun saveSavedRolls(savedRolls: List<SavedDiceRoll>) {
    val array = JSONArray()
    savedRolls.forEach { array.put(it.toJson()) }
    sharedPreferences.edit().putString(KEY_SAVED_ROLLS_JSON, array.toString()).apply()
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiceRollerScreen(modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val preferences = remember(context, isInspection) {
    if (isInspection) null else runCatching { DiceRollerPreferences(context) }.getOrNull()
  }
  val initialSavedRolls = remember(preferences) {
    preferences?.loadSavedRolls() ?: emptyList()
  }

  DiceRollerScreen(
    modifier = modifier,
    initialSheetValue = SheetValue.PartiallyExpanded,
    initialHistory = emptyList(),
    initialSavedRolls = initialSavedRolls,
    onSaveRolls = { rolls ->
      preferences?.saveSavedRolls(rolls)
    },
  )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun DiceRollerScreen(
  modifier: Modifier = Modifier,
  initialSheetValue: SheetValue,
  initialHistory: List<DiceRollResult> = emptyList(),
  initialSavedRolls: List<SavedDiceRoll> = emptyList(),
  onSaveRolls: (List<SavedDiceRoll>) -> Unit = {},
  imeBottomInsetOverridePx: Int? = null,
) {
  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val initialCounter = remember(context, isInspection, initialHistory) {
    val fromHistory = initialHistory.maxOfOrNull { it.id.toInt() } ?: 0
    val fromWidget = if (isInspection) 0 else DiceRollerWidgets.loadRollCounter(context)
    maxOf(fromHistory, fromWidget)
  }
  var selectedDie by rememberSaveable { mutableStateOf(DieType.D20) }
  var diceCount by rememberSaveable { mutableIntStateOf(1) }
  var modifierValue by rememberSaveable { mutableIntStateOf(0) }
  var rollMode by rememberSaveable { mutableStateOf(RollMode.NORMAL) }
  var rollCounter by rememberSaveable { mutableIntStateOf(initialCounter) }
  var currentRollLabel by rememberSaveable { mutableStateOf<String?>(null) }
  var currentSpellId by rememberSaveable { mutableStateOf(initialHistory.firstOrNull()?.spellId) }
  var showSaveDialog by rememberSaveable { mutableStateOf(false) }
  var showSavedRollsSheet by rememberSaveable { mutableStateOf(false) }
  var showSpellInfoModal by rememberSaveable { mutableStateOf(false) }

  // Top Toolbar Search state for D&D Spells
  var isSearchActive by rememberSaveable { mutableStateOf(false) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedSpellCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
  val selectedSpellCategory = remember(selectedSpellCategoryName) {
    selectedSpellCategoryName?.let { name ->
      DndSpellCategory.entries.firstOrNull { it.name == name }
    }
  }

  fun closeSearch() {
    isSearchActive = false
    searchQuery = ""
    selectedSpellCategoryName = null
  }

  BackHandler(enabled = isSearchActive) {
    closeSearch()
  }

  val matchingSpells = remember(searchQuery, selectedSpellCategory) {
    DndSpellCatalog.searchSpells(
      query = searchQuery,
      category = selectedSpellCategory,
    )
  }

  val savedRolls = remember {
    mutableStateListOf<SavedDiceRoll>().apply {
      addAll(initialSavedRolls)
    }
  }

  val history = remember {
    mutableStateListOf<DiceRollResult>().apply {
      addAll(initialHistory)
    }
  }

  val effectiveRollMode = if (selectedDie == DieType.D20 && diceCount == 1) rollMode else RollMode.NORMAL

  fun performRoll() {
    rollCounter++
    val kept: List<Int>
    val dropped: List<Int>

    if (diceCount <= 0) {
      kept = emptyList()
      dropped = emptyList()
    } else if (effectiveRollMode != RollMode.NORMAL) {
      val r1 = Random.nextInt(1, selectedDie.sides + 1)
      val r2 = Random.nextInt(1, selectedDie.sides + 1)
      if (effectiveRollMode == RollMode.ADVANTAGE) {
        kept = listOf(maxOf(r1, r2))
        dropped = listOf(minOf(r1, r2))
      } else {
        kept = listOf(minOf(r1, r2))
        dropped = listOf(maxOf(r1, r2))
      }
    } else {
      kept = List(diceCount) { Random.nextInt(1, selectedDie.sides + 1) }
      dropped = emptyList()
    }

    val total = kept.sum() + modifierValue
    val result = DiceRollResult(
      id = rollCounter.toLong(),
      dieType = selectedDie,
      diceCount = diceCount,
      modifier = modifierValue,
      rollMode = effectiveRollMode,
      keptRolls = kept,
      droppedRolls = dropped,
      total = total,
      label = currentRollLabel,
      spellId = currentSpellId,
    )
    history.add(0, result)
    if (!isInspection) {
      DiceRollerWidgets.recordAppRoll(context, result, rollCounter)
    }
  }

  fun rollPreset(savedRoll: SavedDiceRoll) {
    selectedDie = savedRoll.dieType
    diceCount = savedRoll.diceCount
    modifierValue = savedRoll.modifier
    rollMode = savedRoll.rollMode
    currentRollLabel = savedRoll.name
    currentSpellId = savedRoll.spellId

    rollCounter++
    val kept: List<Int>
    val dropped: List<Int>

    val effectiveMode = if (savedRoll.dieType == DieType.D20 && savedRoll.diceCount == 1) savedRoll.rollMode else RollMode.NORMAL

    if (savedRoll.diceCount <= 0) {
      kept = emptyList()
      dropped = emptyList()
    } else if (effectiveMode != RollMode.NORMAL) {
      val r1 = Random.nextInt(1, savedRoll.dieType.sides + 1)
      val r2 = Random.nextInt(1, savedRoll.dieType.sides + 1)
      if (effectiveMode == RollMode.ADVANTAGE) {
        kept = listOf(maxOf(r1, r2))
        dropped = listOf(minOf(r1, r2))
      } else {
        kept = listOf(minOf(r1, r2))
        dropped = listOf(maxOf(r1, r2))
      }
    } else {
      kept = List(savedRoll.diceCount) { Random.nextInt(1, savedRoll.dieType.sides + 1) }
      dropped = emptyList()
    }

    val total = kept.sum() + savedRoll.modifier
    val result = DiceRollResult(
      id = rollCounter.toLong(),
      dieType = savedRoll.dieType,
      diceCount = savedRoll.diceCount,
      modifier = savedRoll.modifier,
      rollMode = effectiveMode,
      keptRolls = kept,
      droppedRolls = dropped,
      total = total,
      label = savedRoll.name,
      spellId = savedRoll.spellId,
    )
    history.add(0, result)
    if (!isInspection) {
      DiceRollerWidgets.recordAppRoll(context, result, rollCounter)
    }
  }

  fun rollSpell(spell: DndSpell) {
    selectedDie = spell.dieType
    diceCount = spell.diceCount
    modifierValue = spell.modifier
    rollMode = RollMode.NORMAL
    currentRollLabel = spell.name
    currentSpellId = spell.id

    rollCounter++
    val kept = if (spell.diceCount <= 0) {
      emptyList()
    } else {
      List(spell.diceCount) { Random.nextInt(1, spell.dieType.sides + 1) }
    }
    val total = kept.sum() + spell.modifier
    val result = DiceRollResult(
      id = rollCounter.toLong(),
      dieType = spell.dieType,
      diceCount = spell.diceCount,
      modifier = spell.modifier,
      rollMode = RollMode.NORMAL,
      keptRolls = kept,
      droppedRolls = emptyList(),
      total = total,
      label = spell.name,
      spellId = spell.id,
    )
    history.add(0, result)
    if (!isInspection) {
      DiceRollerWidgets.recordAppRoll(context, result, rollCounter)
    }
  }

  val currentNotation = remember(selectedDie, diceCount, modifierValue, effectiveRollMode) {
    if (diceCount <= 0) {
      modifierValue.toString()
    } else {
      val base = "${diceCount}${selectedDie.label}"
      val modeSuffix = when (effectiveRollMode) {
        RollMode.NORMAL -> ""
        RollMode.ADVANTAGE -> " (Adv)"
        RollMode.DISADVANTAGE -> " (Dis)"
      }
      val modSuffix = when {
        modifierValue > 0 -> " + $modifierValue"
        modifierValue < 0 -> " - ${-modifierValue}"
        else -> ""
      }
      "$base$modeSuffix$modSuffix"
    }
  }

  val coroutineScope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current

  val initialExpandedFraction = if (initialSheetValue == SheetValue.Expanded) 1f else 0f
  val historyExpandAnimatable = remember { Animatable(initialExpandedFraction) }
  var historyTargetExpanded by remember(initialSheetValue) {
    mutableStateOf(initialSheetValue == SheetValue.Expanded)
  }
  val historyFraction = historyExpandAnimatable.value.coerceIn(0f, 1f)
  val isHistoryExpanded = historyTargetExpanded || historyFraction > 0.5f

  fun animateHistoryTo(expanded: Boolean) {
    if (historyTargetExpanded != expanded) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    historyTargetExpanded = expanded
    coroutineScope.launch {
      historyExpandAnimatable.animateTo(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioNoBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      )
    }
  }

  fun toggleHistoryPanel() {
    animateHistoryTo(!historyTargetExpanded)
  }

  BackHandler(enabled = isHistoryExpanded && !isSearchActive) {
    animateHistoryTo(false)
  }

  val defaultDragRangePx = with(density) { 260.dp.toPx() }
  val collapsedHandleBottomPaddingPx = with(density) { 4.dp.toPx() }
  var maxHeroHeightPx by remember { mutableFloatStateOf(0f) }
  var settledHistoryHeightPx by remember { mutableIntStateOf(0) }
  val historyDragRangePx = when {
    maxHeroHeightPx > 80f -> maxHeroHeightPx + collapsedHandleBottomPaddingPx
    settledHistoryHeightPx > 80 -> settledHistoryHeightPx.toFloat()
    else -> defaultDragRangePx
  }
  val currentHistoryDragRangePx by rememberUpdatedState(historyDragRangePx)
  val targetHistoryHeightPx = when {
    settledHistoryHeightPx > 0 -> settledHistoryHeightPx
    maxHeroHeightPx > 0f -> (maxHeroHeightPx + collapsedHandleBottomPaddingPx).roundToInt()
    else -> 0
  }

  val diceJailed = isInDiceJail(history)

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .testTag("dice_roller_screen"),
  ) {
    ToolboxTopBar(
      title = Tool.DICE_ROLLER.title,
      subtext = if (diceJailed) DICE_JAIL_SUBTEXT else "Polyhedral dice & SRD 5.2 roller",
      icon = Icons.Default.Casino,
      modifier = Modifier.testTag("dice_roller_top_bar"),
      searchState = ToolboxTopBarSearchState(
        isActive = isSearchActive,
        query = searchQuery,
        onQueryChange = { searchQuery = it },
        onOpenSearch = { isSearchActive = true },
        onCloseSearch = { closeSearch() },
        placeholder = "Search SRD 5.2 spells & weapons...",
        searchContentDescription = "Search",
        closeContentDescription = "Close search",
        clearContentDescription = "Clear search",
        toggleButtonTestTag = "toggle_search_bar_button",
        searchBarTestTag = "toolbar_search_bar",
        closeButtonTestTag = "close_search_button",
        inputTestTag = "spell_search_input",
        clearButtonTestTag = "spell_search_clear",
      ),
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

    if (isSearchActive) {
      DndSpellSearchView(
        allSpellsCount = DndSpellCatalog.COMMON_SPELLS.size,
        query = searchQuery,
        selectedCategory = selectedSpellCategory,
        matchingSpells = matchingSpells,
        onSelectCategory = { category ->
          selectedSpellCategoryName = category?.name
        },
        onSelectSpell = { spell ->
          closeSearch()
          rollSpell(spell)
        },
        imeBottomInsetOverridePx = imeBottomInsetOverridePx,
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
      )
    } else {
      val showHeroCard = historyFraction < 0.999f
      val showHistoryPanel = historyFraction > 0.001f
      val heroWeight = (1f - historyFraction).coerceAtLeast(0.0001f)
      val historyWeight = historyFraction.coerceAtLeast(0.0001f)

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // 1. Upper Flexible Zone: Central Roll Result Hero (smoothly pushed out as Roll History slides up, matching Music Player Queue)
        if (showHeroCard) {
          val heroVisibilityFraction = (1f - historyFraction).coerceIn(0f, 1f)
          Box(
            modifier = Modifier
              .weight(heroWeight)
              .fillMaxWidth()
              .padding(
                start = 16.dp,
                end = 16.dp,
                top = (6f * heroVisibilityFraction).dp,
                bottom = (6f * heroVisibilityFraction).dp,
              )
              .onSizeChanged { size ->
                if (historyFraction <= 0.001f && size.height > 0) {
                  maxHeroHeightPx = size.height.toFloat()
                }
              }
              .graphicsLayer {
                alpha = (1f - historyFraction * 1.15f).coerceIn(0f, 1f)
                val collapseScale = 0.78f + 0.22f * heroVisibilityFraction
                scaleX = collapseScale
                scaleY = collapseScale
              },
            contentAlignment = Alignment.Center,
          ) {
            val latestRoll = history.firstOrNull()
            val activeSpellId = currentSpellId ?: latestRoll?.spellId
            val activeLinkedSpell = remember(activeSpellId) {
              DndSpellCatalog.findById(activeSpellId)
            }
            val visibleHeroLabel = if (showSaveDialog || showSavedRollsSheet || showSpellInfoModal) {
              null
            } else {
              currentRollLabel ?: latestRoll?.label
            }
            RollResultHero(
              latestRoll = latestRoll,
              selectedDie = selectedDie,
              diceCount = diceCount,
              modifierValue = modifierValue,
              currentNotation = currentNotation,
              rollLabel = visibleHeroLabel,
              linkedSpell = activeLinkedSpell,
              onShowSpellInfo = if (activeLinkedSpell != null) {
                { showSpellInfoModal = true }
              } else {
                null
              },
              isDiceJailed = diceJailed,
              onTapToRoll = ::performRoll,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("dice_roller_hero_card"),
            )
          }
        }

        // 2. Fixed Interactive Controls + Integrated Roll History Grab Handle Bar (never covered or dimmed when History opens)
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(
              start = 16.dp,
              end = 16.dp,
              top = 8.dp,
            ),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AnimatedVisibility(visible = selectedDie == DieType.D20 && diceCount == 1) {
            SingleChoiceSegmentedButtonRow(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("dice_roller_advantage_selector"),
            ) {
              RollMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                  selected = rollMode == mode,
                  onClick = { rollMode = mode },
                  modifier = Modifier.testTag("dice_roller_mode_${mode.name.lowercase()}"),
                  shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = RollMode.entries.size,
                  ),
                ) {
                  Text(
                    text = mode.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val totalDice = DieType.entries.size
            val targetSpacing = if (maxWidth < 320.dp) 2.dp else 4.dp
            val maxButtonSize = 40.dp
            val calculatedSize = (maxWidth - (targetSpacing * (totalDice - 1))) / totalDice
            val buttonSize = minOf(maxButtonSize, calculatedSize)
            val spacing = if (totalDice > 1) {
              minOf(targetSpacing, (maxWidth - (buttonSize * totalDice)) / (totalDice - 1))
            } else {
              targetSpacing
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              DieType.entries.forEach { die ->
                DieSelectionButton(
                  die = die,
                  isSelected = die == selectedDie,
                  onClick = {
                    selectedDie = die
                    if (diceCount <= 0) diceCount = 1
                  },
                  size = buttonSize,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            StepperCard(
              label = "Dice Count",
              inlinePrefix = "Count",
              valueText = "${diceCount}${selectedDie.label}",
              onDecrement = { if (diceCount > 1) diceCount-- },
              onIncrement = { if (diceCount < 20) diceCount++ },
              modifier = Modifier.weight(1f),
            )
            StepperCard(
              label = "Modifier",
              inlinePrefix = "Mod",
              valueText = if (modifierValue >= 0) "+$modifierValue" else "$modifierValue",
              onDecrement = { if (modifierValue > -20) modifierValue-- },
              onIncrement = { if (modifierValue < 40) modifierValue++ },
              modifier = Modifier.weight(1f),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            // Load button: load (folder open) icon, rounded corners, no text
            FilledTonalIconButton(
              onClick = { showSavedRollsSheet = true },
              modifier = Modifier
                .size(56.dp)
                .semantics { contentDescription = "Load saved rolls" }
                .testTag("dice_roller_load_button"),
              shape = CircleShape,
              colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.primary,
              ),
            ) {
              Icon(
                imageVector = Icons.Default.FolderOpen,
                contentDescription = "Load saved rolls",
                modifier = Modifier.size(24.dp),
              )
            }

            // Roll button: rounded corners
            Button(
              onClick = ::performRoll,
              modifier = Modifier
                .weight(1f)
                .height(56.dp)
                .testTag("dice_roller_roll_button"),
              shape = CircleShape,
              elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
            ) {
              PolyhedralDieIcon(
                dieType = selectedDie,
                color = LocalContentColor.current,
                modifier = Modifier
                  .padding(end = 8.dp)
                  .size(22.dp),
              )
              Text(
                text = "Roll $currentNotation",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            // Save button: floppy disk icon, rounded corners, no text
            FilledTonalIconButton(
              onClick = { showSaveDialog = true },
              modifier = Modifier
                .size(56.dp)
                .semantics { contentDescription = "Save roll" }
                .testTag("dice_roller_save_button"),
              shape = CircleShape,
              colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.primary,
              ),
            ) {
              Icon(
                imageVector = Icons.Default.Save,
                contentDescription = "Save roll",
                modifier = Modifier.size(24.dp),
              )
            }
          }

          // Integrated Roll History Grab Handle Bar (modeled after Music Player Queue grab handle)
          val arrowRotation by animateFloatAsState(
            targetValue = if (isHistoryExpanded) 180f else 0f,
            label = "HistoryChevronRotation",
          )
          var handleLayoutCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = ((1f - historyFraction) * 4f).dp)
              .onGloballyPositioned { coords ->
                handleLayoutCoordinates = coords
              }
              .pointerInput(Unit) {
                var dragStartFraction = 0f
                var dragStartRootY = 0f
                var totalRootDragY = 0f
                var lastStepRootDeltaY = 0f
                detectVerticalDragGestures(
                  onDragStart = { startOffset ->
                    dragStartFraction = historyExpandAnimatable.value
                    dragStartRootY = handleLayoutCoordinates?.localToRoot(startOffset)?.y ?: startOffset.y
                    totalRootDragY = 0f
                    lastStepRootDeltaY = 0f
                    coroutineScope.launch {
                      historyExpandAnimatable.stop()
                    }
                  },
                  onVerticalDrag = { change, dragAmount ->
                    change.consume()
                    val currentRootY = handleLayoutCoordinates?.localToRoot(change.position)?.y
                    val newTotalRootDragY = if (currentRootY != null) {
                      currentRootY - dragStartRootY
                    } else {
                      totalRootDragY + dragAmount
                    }
                    val stepDelta = newTotalRootDragY - totalRootDragY
                    if (abs(stepDelta) > 0.5f) {
                      lastStepRootDeltaY = stepDelta
                    }
                    totalRootDragY = newTotalRootDragY
                    val rangePx = currentHistoryDragRangePx.coerceAtLeast(1f)
                    val nextFraction = (dragStartFraction - (totalRootDragY / rangePx)).coerceIn(0f, 1f)
                    coroutineScope.launch {
                      historyExpandAnimatable.snapTo(nextFraction)
                    }
                  },
                  onDragEnd = {
                    val cur = historyExpandAnimatable.value
                    val shouldExpand = when {
                      lastStepRootDeltaY < -6f || (totalRootDragY < -24f && lastStepRootDeltaY <= 0f) -> true
                      lastStepRootDeltaY > 6f || (totalRootDragY > 24f && lastStepRootDeltaY >= 0f) -> false
                      else -> cur >= 0.5f
                    }
                    animateHistoryTo(shouldExpand)
                  },
                  onDragCancel = {
                    animateHistoryTo(historyExpandAnimatable.value >= 0.5f)
                  },
                )
              }
              .pointerInput(Unit) {
                detectTapGestures(
                  onTap = { toggleHistoryPanel() },
                )
              }
              .semantics {
                onClick {
                  toggleHistoryPanel()
                  true
                }
              }
              .testTag("dice_history_panel_toggle"),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp)
                .heightIn(min = 22.dp),
              contentAlignment = Alignment.Center,
            ) {
              // Left: History icon, label, and roll count badge
              Row(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.History,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "Roll History",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (history.isNotEmpty()) {
                  Badge(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  ) {
                    Text(
                      text = history.size.toString(),
                      modifier = Modifier.padding(horizontal = 4.dp),
                    )
                  }
                }
              }

              // Center: Drag bar pill
              Box(
                modifier = Modifier
                  .align(Alignment.Center)
                  .width(36.dp)
                  .height(4.dp)
                  .background(
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    shape = CircleShape,
                  )
                  .testTag("dice_history_grab_handle"),
              )

              // Right: Last roll preview & rotating chevron
              Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                if (!isHistoryExpanded && history.isNotEmpty()) {
                  val last = history.first()
                  val previewText = if (!last.label.isNullOrBlank()) {
                    "Last: ${last.label} (${last.total})"
                  } else {
                    "Last: ${last.total}"
                  }
                  Text(
                    text = previewText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 132.dp),
                  )
                }
                Icon(
                  imageVector = Icons.Default.KeyboardArrowUp,
                  contentDescription = "Toggle history panel",
                  modifier = Modifier
                    .size(18.dp)
                    .rotate(arrowRotation),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // 3. Lower Flexible Zone: Integrated Slide-Up Roll History Panel (shares flexible height with Hero Card while keeping controls live)
        if (showHistoryPanel) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(historyWeight)
              .onSizeChanged { size ->
                if (historyFraction >= 0.999f && size.height > 0) {
                  settledHistoryHeightPx = size.height
                }
              }
              .clipToBounds()
              .graphicsLayer {
                alpha = (historyFraction * 1.35f).coerceIn(0f, 1f)
              }
              .layout { measurable, constraints ->
                val hasBoundedHeight = constraints.hasBoundedHeight
                val boxHeight = if (hasBoundedHeight) constraints.maxHeight else 0
                val desiredHeight = if (hasBoundedHeight && targetHistoryHeightPx > 0 && historyFraction < 0.999f) {
                  targetHistoryHeightPx.coerceAtLeast(boxHeight)
                } else {
                  boxHeight
                }
                val childConstraints = if (hasBoundedHeight) {
                  constraints.copy(
                    minHeight = desiredHeight.coerceAtLeast(0),
                    maxHeight = desiredHeight.coerceAtLeast(0),
                  )
                } else {
                  constraints
                }
                val placeable = measurable.measure(childConstraints)
                val layoutHeight = if (hasBoundedHeight) boxHeight else placeable.height
                layout(placeable.width, layoutHeight) {
                  placeable.placeRelative(0, 0)
                }
              },
          ) {
            RollHistoryPanelContent(
              history = history,
              onSelectRoll = { item ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedDie = item.dieType
                diceCount = item.diceCount
                modifierValue = item.modifier
                rollMode = item.rollMode
                currentRollLabel = item.label
                currentSpellId = item.spellId
              },
              onShowSpellInfo = { spellId ->
                currentSpellId = spellId
                showSpellInfoModal = true
              },
              onClearHistory = {
                history.clear()
                currentRollLabel = null
                currentSpellId = null
                showSpellInfoModal = false
                if (!isInspection) {
                  DiceRollerWidgets.saveLatestRoll(context, null, rollCounter)
                  DiceRollerWidgets.updateAllWidgets(context)
                }
              },
            )
          }
        }
      }
    }
  }

  if (showSaveDialog) {
    val activeLabelForSave = currentRollLabel ?: history.firstOrNull()?.label
    val activeSpellIdForSave = currentSpellId ?: history.firstOrNull()?.spellId
    SaveRollDialog(
      dieType = selectedDie,
      diceCount = diceCount,
      modifierValue = modifierValue,
      rollMode = effectiveRollMode,
      currentNotation = currentNotation,
      initialName = activeLabelForSave.orEmpty(),
      onDismiss = { showSaveDialog = false },
      onSave = { name ->
        val linkedSpellId = resolveLinkedSpellIdForSave(
          savedName = name,
          activeSpellId = activeSpellIdForSave,
        )
        val newSavedRoll = SavedDiceRoll(
          id = java.util.UUID.randomUUID().toString(),
          name = name,
          dieType = selectedDie,
          diceCount = diceCount,
          modifier = modifierValue,
          rollMode = effectiveRollMode,
          spellId = linkedSpellId,
        )
        savedRolls.add(0, newSavedRoll)
        onSaveRolls(savedRolls.toList())
        if (currentRollLabel != null || history.isNotEmpty()) {
          currentRollLabel = name
          currentSpellId = linkedSpellId
        }
        showSaveDialog = false
      },
    )
  }

  val modalSpellId = currentSpellId ?: history.firstOrNull()?.spellId
  val modalSpell = remember(modalSpellId) {
    DndSpellCatalog.findById(modalSpellId)
  }
  if (showSpellInfoModal && modalSpell != null) {
    SpellInfoDialog(
      spell = modalSpell,
      onDismiss = { showSpellInfoModal = false },
    )
  }

  if (showSavedRollsSheet) {
    SavedRollsSheet(
      savedRolls = savedRolls,
      onRollSaved = { savedRoll ->
        showSavedRollsSheet = false
        rollPreset(savedRoll)
      },
      onDeleteSaved = { id ->
        savedRolls.removeAll { it.id == id }
        onSaveRolls(savedRolls.toList())
      },
      onDismiss = { showSavedRollsSheet = false },
    )
  }
}

@Composable
private fun DndSpellSearchView(
  allSpellsCount: Int,
  query: String,
  selectedCategory: DndSpellCategory?,
  matchingSpells: List<DndSpell>,
  onSelectCategory: (DndSpellCategory?) -> Unit,
  onSelectSpell: (DndSpell) -> Unit,
  modifier: Modifier = Modifier,
  imeBottomInsetOverridePx: Int? = null,
) {
  var showAttributionDialog by rememberSaveable { mutableStateOf(false) }
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current
  var rootBottomInsetPx by remember { mutableIntStateOf(0) }
  val imeBottomPx = imeBottomInsetOverridePx ?: WindowInsets.ime.getBottom(density)
  val extraImeBottomPadding = with(density) {
    (imeBottomPx - rootBottomInsetPx).coerceAtLeast(0).toDp()
  }

  Surface(
    color = Color.Transparent,
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .onGloballyPositioned { coords ->
        val rootHeight = coords.findRootCoordinates().size.height
        val bottomInRoot = (coords.positionInRoot().y + coords.size.height).roundToInt()
        rootBottomInsetPx = (rootHeight - bottomInRoot).coerceAtLeast(0)
      }
      .testTag("catalog_search_overlay"),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = extraImeBottomPadding)
        .testTag("dice_roller_spell_search_view"),
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
      ) {
        ToolboxPillNavigationBar(
          rowTestTag = "spell_category_pills",
        ) {
          ToolboxPillNavigationItem(
            selected = selectedCategory == null,
            onClick = { onSelectCategory(null) },
            label = "All ($allSpellsCount)",
            testTag = "spell_category_chip_ALL",
          )
          DndSpellCategory.entries.forEach { category ->
            val isSelected = selectedCategory == category
            val categoryIcon = when (category) {
              DndSpellCategory.DAMAGE -> Icons.Default.LocalFireDepartment
              DndSpellCategory.HEALING -> Icons.Default.Favorite
              DndSpellCategory.BUFF_UTILITY -> Icons.Default.AutoAwesome
              DndSpellCategory.WEAPONS -> Icons.Default.Gavel
            }
            ToolboxPillNavigationItem(
              selected = isSelected,
              onClick = { onSelectCategory(if (isSelected) null else category) },
              leadingIcon = categoryIcon,
              label = category.displayName,
              testTag = "spell_category_chip_${category.name}",
            )
          }
        }

        val spellCategoryPillOptions = remember {
          listOf<DndSpellCategory?>(null) + DndSpellCategory.entries
        }

        ToolboxPillHorizontalPager(
          items = spellCategoryPillOptions,
          selectedItem = selectedCategory,
          key = { _, cat -> cat?.name ?: "__ALL_SPELLS__" },
          onSelectItem = { category ->
            onSelectCategory(category)
          },
          modifier = Modifier
            .fillMaxSize()
            .weight(1f),
        ) { pageCategory ->
          val isActivePage = pageCategory == selectedCategory
          val pageSpells = if (isActivePage) {
            matchingSpells
          } else {
            remember(query, pageCategory) {
              DndSpellCatalog.searchSpells(
                query = query,
                category = pageCategory,
              )
            }
          }

          LazyColumn(
            modifier = Modifier
              .fillMaxSize()
              .then(if (isActivePage) Modifier.testTag("spell_search_results_list") else Modifier),
            contentPadding = PaddingValues(
              start = 16.dp,
              top = 12.dp,
              end = 16.dp,
              bottom = 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            item(key = "spells_header") {
              Column {
                Text(
                  text = when {
                    query.isNotBlank() -> "Search Results (${pageSpells.size})"
                    pageCategory == DndSpellCategory.WEAPONS -> "SRD 5.2.1 Weapons (${pageSpells.size})"
                    pageCategory != null -> "${pageCategory.displayName} Spells (${pageSpells.size})"
                    else -> "SRD 5.2.1 Spells & Weapons (${pageSpells.size})"
                  },
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Tap a spell or weapon to return to the roller and roll it immediately",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            if (pageSpells.isEmpty()) {
              item(key = "spells_empty") {
                Card(
                  shape = RoundedCornerShape(14.dp),
                  colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                  ),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                  modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isActivePage) Modifier.testTag("spell_search_empty_card") else Modifier),
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = if (query.isNotBlank()) {
                        "No spells or weapons found matching \"$query\""
                      } else {
                        "No matching entries"
                      },
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "Try searching by spell or weapon name (e.g. Fireball, Cure Wounds, Longsword), damage type, or dice notation.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      textAlign = TextAlign.Center,
                    )
                  }
                }
              }
            } else {
              items(
                items = pageSpells,
                key = { it.id },
              ) { spell ->
                DndSpellCard(
                  spell = spell,
                  onClick = { onSelectSpell(spell) },
                  modifier = if (isActivePage) Modifier.testTag("spell_card_${spell.id}") else Modifier,
                )
              }
            }
          }
        }
      }

      FloatingActionButton(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          showAttributionDialog = true
        },
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(end = 16.dp, bottom = 16.dp)
          .testTag("srd_attribution_fab"),
      ) {
        Icon(
          imageVector = Icons.Default.Info,
          contentDescription = "SRD 5.2.1 Attribution",
          modifier = Modifier.size(24.dp),
        )
      }
    }
  }

  if (showAttributionDialog) {
    SrdAttributionDialog(
      onDismiss = { showAttributionDialog = false },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DndSpellCard(
  spell: DndSpell,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val weapon = spell.weaponDetails
  Card(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          PolyhedralDieIcon(
            dieType = spell.dieType,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = spell.name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = listOf(spell.levelLabel, spell.schoolOrTypeLabel, spell.damageType)
              .filter { it.isNotBlank() }
              .joinToString(" • "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (spell.classes.isNotEmpty()) {
            Text(
              text = spell.classesLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            )
          }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            PolyhedralDieIcon(
              dieType = spell.dieType,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = spell.notation,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      if (weapon != null) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          weapon.properties.forEach { property ->
            SpellMetadataBadge(label = property)
          }
          weapon.weight?.let { weight ->
            SpellMetadataBadge(label = "Weight: $weight")
          }
          SpellMetadataBadge(label = "Cost: ${weapon.cost}")
        }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = "Mastery • ${weapon.mastery}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = spell.description,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        val hasStatChips = spell.castingTime != null ||
          spell.isRitual ||
          spell.isConcentration ||
          spell.range != null ||
          spell.components.isNotEmpty() ||
          spell.duration != null

        if (hasStatChips) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            spell.castingTime?.let { ct ->
              SpellMetadataBadge(label = "Cast: $ct")
            }
            if (spell.isRitual) {
              SpellMetadataBadge(label = "Ritual", isAccent = true)
            }
            if (spell.isConcentration) {
              SpellMetadataBadge(label = "Concentration", isAccent = true)
            }
            spell.range?.let { range ->
              SpellMetadataBadge(label = "Range: $range")
            }
            if (spell.components.isNotEmpty()) {
              SpellMetadataBadge(label = "Comp: ${spell.componentsLabel}")
            }
            spell.duration?.let { dur ->
              SpellMetadataBadge(label = "Duration: $dur")
            }
          }
        }

        spell.castingTrigger?.let { trigger ->
          Text(
            text = "Trigger: $trigger",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        spell.materialComponent?.let { material ->
          Text(
            text = if (spell.isMaterialConsumed) {
              "Material (consumed): $material"
            } else {
              "Material: $material"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Text(
          text = spell.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
        )

        val higherTitle = spell.higherLevelTitle
        val higherBody = spell.higherLevelDescription
        if (higherTitle != null && higherBody != null) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = higherTitle,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = higherBody,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SpellMetadataBadge(
  label: String,
  isAccent: Boolean = false,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = if (isAccent) {
      MaterialTheme.colorScheme.tertiaryContainer
    } else {
      MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
    },
    border = BorderStroke(
      width = 1.dp,
      color = if (isAccent) {
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
      } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
      },
    ),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Medium,
      color = if (isAccent) {
        MaterialTheme.colorScheme.onTertiaryContainer
      } else {
        MaterialTheme.colorScheme.onSurfaceVariant
      },
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
private fun SrdAttributionDialog(
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("srd_attribution_dialog"),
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
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = "SRD 5.2.1 Attribution",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Creative Commons Attribution 4.0 (CC-BY-4.0)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "System Reference Document 5.2.1",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "5E Compatible • Licensed under CC-BY-4.0",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Text(
          text = DndSpellCatalog.SRD_ATTRIBUTION_TEXT,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.testTag("srd_attribution_text"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        shape = CircleShape,
        modifier = Modifier.testTag("srd_attribution_close_button"),
      ) {
        Text("Close")
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpellInfoDialog(
  spell: DndSpell,
  onDismiss: () -> Unit,
) {
  val weapon = spell.weaponDetails
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("spell_info_dialog"),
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
          PolyhedralDieIcon(
            dieType = spell.dieType,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = spell.name,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = listOf(spell.levelLabel, spell.schoolOrTypeLabel, spell.damageType)
              .filter { it.isNotBlank() }
              .joinToString(" • "),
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
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                PolyhedralDieIcon(
                  dieType = spell.dieType,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = spell.notation,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${spell.damageType} • ${spell.category.displayName}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              val secondarySummary = if (spell.classes.isNotEmpty()) {
                "Classes: ${spell.classesLabel}"
              } else if (weapon != null) {
                weapon.weaponType.displayName
              } else {
                spell.levelLabel
              }
              Text(
                text = secondarySummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (weapon != null) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            weapon.properties.forEach { property ->
              SpellMetadataBadge(label = property)
            }
            weapon.weight?.let { weight ->
              SpellMetadataBadge(label = "Weight: $weight")
            }
            SpellMetadataBadge(label = "Cost: ${weapon.cost}")
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = "Mastery • ${weapon.mastery}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = spell.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        } else {
          val hasStatChips = spell.castingTime != null ||
            spell.isRitual ||
            spell.isConcentration ||
            spell.range != null ||
            spell.components.isNotEmpty() ||
            spell.duration != null

          if (hasStatChips) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              spell.castingTime?.let { ct ->
                SpellMetadataBadge(label = "Cast: $ct")
              }
              if (spell.isRitual) {
                SpellMetadataBadge(label = "Ritual", isAccent = true)
              }
              if (spell.isConcentration) {
                SpellMetadataBadge(label = "Concentration", isAccent = true)
              }
              spell.range?.let { range ->
                SpellMetadataBadge(label = "Range: $range")
              }
              if (spell.components.isNotEmpty()) {
                SpellMetadataBadge(label = "Comp: ${spell.componentsLabel}")
              }
              spell.duration?.let { dur ->
                SpellMetadataBadge(label = "Duration: $dur")
              }
            }
          }

          spell.castingTrigger?.let { trigger ->
            Text(
              text = "Trigger: $trigger",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          spell.materialComponent?.let { material ->
            Text(
              text = if (spell.isMaterialConsumed) {
                "Material (consumed): $material"
              } else {
                "Material: $material"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Text(
            text = spell.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          val higherTitle = spell.higherLevelTitle
          val higherBody = spell.higherLevelDescription
          if (higherTitle != null && higherBody != null) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = higherTitle,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = higherBody,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        shape = CircleShape,
        modifier = Modifier.testTag("spell_info_close_button"),
      ) {
        Text("Close")
      }
    },
  )
}

@Composable
private fun SaveRollDialog(
  dieType: DieType,
  diceCount: Int,
  modifierValue: Int,
  rollMode: RollMode,
  currentNotation: String,
  initialName: String = "",
  onDismiss: () -> Unit,
  onSave: (name: String) -> Unit,
) {
  var rollName by rememberSaveable(initialName) { mutableStateOf(initialName) }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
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
            imageVector = Icons.Default.Save,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = "Save Roll",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Enter a name to save this roll preset",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Context Preview Card
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              PolyhedralDieIcon(
                dieType = dieType,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = currentNotation,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              val detailText = buildString {
                append("${diceCount}x ${dieType.label.uppercase()}")
                if (modifierValue != 0) {
                  append(if (modifierValue > 0) " (+$modifierValue)" else " ($modifierValue)")
                }
                if (rollMode != RollMode.NORMAL) {
                  append(" • ${rollMode.label}")
                }
              }
              Text(
                text = detailText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Input Field
        OutlinedTextField(
          value = rollName,
          onValueChange = { rollName = it },
          label = { Text("Roll Name") },
          placeholder = { Text("e.g., Attack Roll, Sneak Attack, Fireball") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          leadingIcon = {
            Icon(
              imageVector = Icons.Default.Save,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          trailingIcon = {
            if (rollName.isNotEmpty()) {
              IconButton(onClick = { rollName = "" }) {
                Icon(
                  imageVector = Icons.Default.Clear,
                  contentDescription = "Clear text",
                )
              }
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("save_roll_name_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(rollName.trim()) },
        enabled = rollName.trim().isNotEmpty(),
        shape = CircleShape,
        modifier = Modifier.testTag("save_roll_confirm_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Check,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        shape = CircleShape,
        modifier = Modifier.testTag("save_roll_dismiss_button"),
      ) {
        Text("Cancel")
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedRollsSheet(
  savedRolls: List<SavedDiceRoll>,
  onRollSaved: (SavedDiceRoll) -> Unit,
  onDeleteSaved: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    dragHandle = {
      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        BottomSheetDefaults.DragHandle()
      }
    },
    modifier = Modifier.testTag("saved_rolls_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(bottom = 32.dp),
    ) {
      // Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.FolderOpen,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Saved Rolls",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Tap a roll to quickly roll it",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(32.dp)
            .testTag("saved_rolls_close_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        modifier = Modifier.padding(bottom = 12.dp),
      )

      if (savedRolls.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.FolderOpen,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
              modifier = Modifier.size(48.dp),
            )
            Text(
              text = "No saved rolls yet",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Configure your dice and tap the Save button to save frequent rolls for fast access.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 24.dp),
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_rolls_list"),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(savedRolls, key = { it.id }) { savedRoll ->
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onRollSaved(savedRoll) }
                .testTag("saved_roll_item_${savedRoll.id}"),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              ),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  PolyhedralDieIcon(
                    dieType = savedRoll.dieType,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                  )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = savedRoll.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = savedRoll.notation,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }

                Button(
                  onClick = { onRollSaved(savedRoll) },
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier
                    .height(36.dp)
                    .testTag("saved_roll_action_${savedRoll.id}"),
                ) {
                  Text(
                    text = "Roll",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                  onClick = { onDeleteSaved(savedRoll.id) },
                  modifier = Modifier
                    .size(36.dp)
                    .testTag("saved_roll_delete_${savedRoll.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete ${savedRoll.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RollResultHero(
  latestRoll: DiceRollResult?,
  selectedDie: DieType,
  diceCount: Int = 1,
  modifierValue: Int = 0,
  currentNotation: String,
  rollLabel: String? = latestRoll?.label,
  linkedSpell: DndSpell? = null,
  onShowSpellInfo: (() -> Unit)? = null,
  isDiceJailed: Boolean = false,
  onTapToRoll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isNat20 = latestRoll?.isNatural20 == true
  val isNat1 = latestRoll?.isNatural1 == true
  val displayLabel = rollLabel

  val containerColor = when {
    isNat20 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    isNat1 -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
    else -> MaterialTheme.colorScheme.surfaceContainerHigh
  }
  val accentColor = when {
    isNat20 -> MaterialTheme.colorScheme.primary
    isNat1 -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.tertiary
  }
  val dieFaceBaseColor = when {
    isNat20 -> MaterialTheme.colorScheme.primary
    isNat1 -> MaterialTheme.colorScheme.error
    latestRoll != null -> MaterialTheme.colorScheme.primaryContainer
    else -> MaterialTheme.colorScheme.secondaryContainer
  }
  val dieStrokeColor = when {
    isNat20 -> MaterialTheme.colorScheme.primary
    isNat1 -> MaterialTheme.colorScheme.error
    latestRoll != null -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.65f)
  }
  val inscribedTextColor = when {
    isNat20 -> MaterialTheme.colorScheme.onPrimary
    isNat1 -> MaterialTheme.colorScheme.onError
    latestRoll != null -> MaterialTheme.colorScheme.onPrimaryContainer
    else -> MaterialTheme.colorScheme.onSecondaryContainer
  }

  // Animated tumble & bounce when a new roll arrives
  val rotationAnim = remember { Animatable(0f) }
  val scaleAnim = remember { Animatable(1f) }
  var previousRollId by remember { mutableStateOf(latestRoll?.id) }

  LaunchedEffect(latestRoll?.id) {
    if (latestRoll != null && latestRoll.id != previousRollId) {
      previousRollId = latestRoll.id
      launch {
        rotationAnim.snapTo(-180f)
        rotationAnim.animateTo(
          targetValue = 0f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
          ),
        )
      }
      launch {
        scaleAnim.snapTo(0.68f)
        scaleAnim.animateTo(
          targetValue = 1f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
          ),
        )
      }
    }
  }

  Card(
    onClick = onTapToRoll,
    modifier = modifier.padding(vertical = 2.dp),
    shape = RoundedCornerShape(28.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = BorderStroke(
      width = if (isNat20 || isNat1) 2.dp else 1.dp,
      color = if (isNat20 || isNat1) {
        accentColor
      } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
      },
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.radialGradient(
            colors = listOf(
              accentColor.copy(alpha = if (isNat20 || isNat1) 0.22f else 0.10f),
              Color.Transparent,
            ),
          ),
        ),
    ) {
      val hasMiniDiceRow = latestRoll != null
      val totalDiceShown = if (latestRoll != null) {
        latestRoll.keptRolls.size + latestRoll.droppedRolls.size
      } else {
        0
      }
      val miniRowEstimate = when {
        !hasMiniDiceRow -> 0.dp
        totalDiceShown > 7 -> 66.dp
        else -> 42.dp
      }
      val nonDieChromeEstimate = 112.dp + miniRowEstimate
      val dieBoxSize = if (maxHeight != Dp.Infinity) {
        (maxHeight - nonDieChromeEstimate).coerceIn(72.dp, 136.dp)
      } else {
        136.dp
      }
      val isCompactDie = dieBoxSize < 104.dp

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = if (isCompactDie) 10.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (isCompactDie) 6.dp else 8.dp),
      ) {
        // Top Header: Notation Pill (Start) + Optional Roll Label (Top Center) + Mode / Crit Badges (End)
        val heroPillShape = if (currentHexagonIconButtons()) HorizontalHexagonShape else RoundedCornerShape(50)
        Box(
          modifier = Modifier.fillMaxWidth(),
        ) {
          Surface(
            modifier = Modifier.align(Alignment.CenterStart),
            shape = heroPillShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              PolyhedralDieIcon(
                dieType = latestRoll?.dieType ?: selectedDie,
                color = accentColor,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = latestRoll?.notation ?: currentNotation,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          if (!displayLabel.isNullOrBlank()) {
            Surface(
              modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 68.dp)
                .semantics(mergeDescendants = true) {}
                .testTag("dice_roller_hero_label"),
              shape = heroPillShape,
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            ) {
              Text(
                text = displayLabel,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
              )
            }
          }

          val haptic = LocalHapticFeedback.current
          Box(
            modifier = Modifier.align(Alignment.CenterEnd),
          ) {
            when {
              linkedSpell != null && onShowSpellInfo != null -> {
                FilledTonalIconButton(
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onShowSpellInfo()
                  },
                  modifier = Modifier
                    .size(32.dp)
                    .testTag("dice_roller_hero_spell_info_button"),
                  shape = CircleShape,
                  colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    contentColor = MaterialTheme.colorScheme.primary,
                  ),
                ) {
                  Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "View ${linkedSpell.name} info",
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              isDiceJailed -> {
                Badge(
                  containerColor = MaterialTheme.colorScheme.error,
                  contentColor = MaterialTheme.colorScheme.onError,
                  modifier = Modifier.testTag("dice_jail_badge"),
                ) {
                  Text(
                    text = DICE_JAIL_BADGE_TEXT,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                  )
                }
              }
              isNat20 -> {
                Badge(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                  Text(
                    text = "★ CRITICAL HIT · NAT 20!",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                  )
                }
              }
              isNat1 -> {
                Badge(
                  containerColor = MaterialTheme.colorScheme.error,
                  contentColor = MaterialTheme.colorScheme.onError,
                ) {
                  Text(
                    text = "✦ CRITICAL MISS · NAT 1!",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                  )
                }
              }
              latestRoll != null && latestRoll.rollMode != RollMode.NORMAL -> {
                Badge(
                  containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                  contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ) {
                  Text(
                    text = latestRoll.rollMode.label.uppercase(),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              else -> {
                Text(
                  text = if (latestRoll == null) "TAP TO ROLL" else "ROLL #${latestRoll.id}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // Centerpiece: Large Shaded Polyhedral Die with Inscribed Total
        val activeDie = latestRoll?.dieType ?: selectedDie
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.size(dieBoxSize),
        ) {
          CentralInscribedDieCanvas(
            dieType = activeDie,
            baseColor = dieFaceBaseColor,
            strokeColor = dieStrokeColor,
            glowColor = accentColor,
            isCritical = isNat20 || isNat1,
            modifier = Modifier
              .fillMaxSize()
              .graphicsLayer {
                rotationZ = rotationAnim.value
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
              },
          )

          AnimatedContent(
            targetState = latestRoll,
            transitionSpec = {
              (scaleIn(
                initialScale = 0.55f,
                animationSpec = spring(
                  dampingRatio = Spring.DampingRatioMediumBouncy,
                  stiffness = Spring.StiffnessMedium,
                ),
              ) + fadeIn(tween(180))) togetherWith (scaleOut(targetScale = 0.8f) + fadeOut(tween(120)))
            },
            label = "InscribedDieResultAnimation",
          ) { roll ->
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.offset(
                y = if (activeDie == DieType.D4) (dieBoxSize * 0.045f) else 0.dp,
              ),
            ) {
              if (roll == null) {
                Text(
                  text = selectedDie.label.uppercase(),
                  style = if (isCompactDie) {
                    MaterialTheme.typography.headlineSmall
                  } else {
                    MaterialTheme.typography.headlineMedium
                  },
                  fontWeight = FontWeight.Black,
                  color = inscribedTextColor,
                  textAlign = TextAlign.Center,
                )
              } else {
                val isWideNumber = roll.total >= 100 || roll.total <= -10
                Text(
                  text = roll.total.toString(),
                  style = when {
                    isCompactDie && isWideNumber -> MaterialTheme.typography.headlineSmall
                    isCompactDie -> MaterialTheme.typography.headlineLarge
                    isWideNumber -> MaterialTheme.typography.headlineLarge
                    else -> MaterialTheme.typography.displayMedium
                  },
                  fontWeight = FontWeight.Black,
                  color = inscribedTextColor,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }

        // Breakdown Section: Mini Dice Tokens + Modifier OR Ready Range Indicator
        if (latestRoll == null) {
          val minPossible = diceCount * 1 + modifierValue
          val maxPossible = diceCount * selectedDie.sides + modifierValue
          val avgPossible = diceCount * (selectedDie.sides + 1) / 2.0 + modifierValue
          RollRangeIndicator(
            minTotal = minPossible,
            maxTotal = maxPossible,
            avgTotal = avgPossible,
            currentTotal = null,
            accentColor = accentColor,
          )
        } else {
          RollMiniDiceRow(roll = latestRoll)

          val minPossible = latestRoll.diceCount * 1 + latestRoll.modifier
          val maxPossible = latestRoll.diceCount * latestRoll.dieType.sides + latestRoll.modifier
          val avgPossible = latestRoll.diceCount * (latestRoll.dieType.sides + 1) / 2.0 + latestRoll.modifier
          RollRangeIndicator(
            minTotal = minPossible,
            maxTotal = maxPossible,
            avgTotal = avgPossible,
            currentTotal = latestRoll.total,
            accentColor = accentColor,
          )
        }
      }
    }
  }
}

@Composable
private fun CentralInscribedDieCanvas(
  dieType: DieType,
  baseColor: Color,
  strokeColor: Color,
  glowColor: Color,
  isCritical: Boolean,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val cx = size.width / 2f
    val cy = when (dieType) {
      DieType.D4 -> size.height * 0.56f
      else -> size.height / 2f
    }
    val outerRadius = when (dieType) {
      DieType.D4, DieType.D6 -> size.minDimension * 0.44f
      else -> size.minDimension * 0.42f
    }

    // Soft outer glow halo
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          glowColor.copy(alpha = if (isCritical) 0.40f else 0.24f),
          glowColor.copy(alpha = 0.06f),
          Color.Transparent,
        ),
        center = Offset(cx, cy),
        radius = size.minDimension * 0.50f,
      ),
      radius = size.minDimension * 0.50f,
      center = Offset(cx, cy),
    )

    val sides = dieType.polygonSides
    val rotationOffset = when (dieType) {
      DieType.D6 -> Math.PI / 4.0
      else -> -Math.PI / 2.0
    }

    val outerVertices = List(sides) { i ->
      val angle = rotationOffset + (2.0 * Math.PI * i / sides)
      Offset(
        x = cx + (outerRadius * cos(angle)).toFloat(),
        y = cy + (outerRadius * sin(angle)).toFloat(),
      )
    }

    // Inner face vertices create 3D beveled perimeter facets and a spacious central face for the number
    val innerRadius = outerRadius * when (dieType) {
      DieType.D4 -> 0.66f
      DieType.D8 -> 0.68f
      DieType.D6 -> 0.66f
      else -> 0.64f
    }
    val innerVertices = List(sides) { i ->
      val angle = rotationOffset + (2.0 * Math.PI * i / sides)
      Offset(
        x = cx + (innerRadius * cos(angle)).toFloat(),
        y = cy + (innerRadius * sin(angle)).toFloat(),
      )
    }

    // Light direction from top-left (-135 degrees) for 3D facet shading
    val lightAngle = -3.0 * Math.PI / 4.0

    // Draw each perimeter bevel facet with directional lighting
    for (i in 0 until sides) {
      val next = (i + 1) % sides
      val o1 = outerVertices[i]
      val o2 = outerVertices[next]
      val in2 = innerVertices[next]
      val in1 = innerVertices[i]

      val midX = (o1.x + o2.x + in1.x + in2.x) / 4f
      val midY = (o1.y + o2.y + in1.y + in2.y) / 4f
      val facetAngle = atan2((midY - cy).toDouble(), (midX - cx).toDouble())
      val alignment = cos(facetAngle - lightAngle).toFloat() // -1f (shadow) to +1f (highlight)

      val facetColor = if (alignment >= 0f) {
        lerp(baseColor, Color.White, 0.12f + 0.22f * alignment)
      } else {
        lerp(baseColor, Color.Black, 0.10f + 0.26f * (-alignment))
      }

      val facetPath = Path().apply {
        moveTo(o1.x, o1.y)
        lineTo(o2.x, o2.y)
        lineTo(in2.x, in2.y)
        lineTo(in1.x, in1.y)
        close()
      }
      drawPath(path = facetPath, color = facetColor, style = Fill)
      drawPath(
        path = facetPath,
        color = strokeColor.copy(alpha = 0.45f),
        style = Stroke(
          width = size.minDimension * 0.014f,
          join = StrokeJoin.Round,
        ),
      )
    }

    // Central inscribed table face with radial depth gradient
    val innerPath = Path().apply {
      innerVertices.forEachIndexed { index, pt ->
        if (index == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
      }
      close()
    }
    val centerHighlight = lerp(baseColor, Color.White, 0.16f)
    val centerEdge = lerp(baseColor, Color.Black, 0.12f)
    drawPath(
      path = innerPath,
      brush = Brush.radialGradient(
        colors = listOf(centerHighlight, baseColor, centerEdge),
        center = Offset(cx - innerRadius * 0.18f, cy - innerRadius * 0.18f),
        radius = innerRadius * 1.15f,
      ),
      style = Fill,
    )

    // Inner table outline
    drawPath(
      path = innerPath,
      color = strokeColor.copy(alpha = 0.7f),
      style = Stroke(
        width = size.minDimension * 0.02f,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
      ),
    )

    // Outer silhouette stroke
    val outerPath = Path().apply {
      outerVertices.forEachIndexed { index, pt ->
        if (index == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
      }
      close()
    }
    drawPath(
      path = outerPath,
      color = strokeColor,
      style = Stroke(
        width = size.minDimension * 0.032f,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
      ),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RollMiniDiceRow(
  roll: DiceRollResult,
  modifier: Modifier = Modifier,
) {
  val totalDiceShown = roll.keptRolls.size + roll.droppedRolls.size
  val tokenSize = if (totalDiceShown > 7) 30.dp else 36.dp

  FlowRow(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    roll.keptRolls.forEach { dieValue ->
      MiniDieToken(
        dieType = roll.dieType,
        value = dieValue,
        isDropped = false,
        isMaxFace = dieValue == roll.dieType.sides,
        isMinFace = dieValue == 1 && roll.dieType == DieType.D20,
        size = tokenSize,
      )
    }

    roll.droppedRolls.forEach { droppedValue ->
      MiniDieToken(
        dieType = roll.dieType,
        value = droppedValue,
        isDropped = true,
        isMaxFace = false,
        isMinFace = false,
        size = tokenSize,
      )
    }

    if (roll.modifier != 0) {
      val modText = if (roll.modifier > 0) "+${roll.modifier}" else "${roll.modifier}"
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
        modifier = Modifier.height(tokenSize),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.padding(horizontal = 10.dp),
        ) {
          Text(
            text = modText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
          )
        }
      }
    }
  }
}

@Composable
private fun MiniDieToken(
  dieType: DieType,
  value: Int,
  isDropped: Boolean,
  isMaxFace: Boolean,
  isMinFace: Boolean,
  size: Dp,
  modifier: Modifier = Modifier,
) {
  val fillColor = when {
    isDropped -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)
    isMaxFace -> MaterialTheme.colorScheme.primaryContainer
    isMinFace -> MaterialTheme.colorScheme.errorContainer
    else -> MaterialTheme.colorScheme.secondaryContainer
  }
  val strokeColor = when {
    isDropped -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    isMaxFace -> MaterialTheme.colorScheme.primary
    isMinFace -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.65f)
  }
  val textColor = when {
    isDropped -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    isMaxFace -> MaterialTheme.colorScheme.onPrimaryContainer
    isMinFace -> MaterialTheme.colorScheme.onErrorContainer
    else -> MaterialTheme.colorScheme.onSecondaryContainer
  }

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .size(size)
      .alpha(if (isDropped) 0.6f else 1f),
  ) {
    PolyhedralDieIcon(
      dieType = dieType,
      color = strokeColor,
      fillColor = fillColor,
      facetColor = strokeColor.copy(alpha = 0.2f),
      strokeWidthFraction = if (isMaxFace || isMinFace) 0.085f else 0.065f,
      modifier = Modifier.fillMaxSize(),
    )
    Text(
      text = value.toString(),
      style = if (value >= 100) {
        MaterialTheme.typography.labelSmall
      } else {
        MaterialTheme.typography.labelMedium
      },
      fontWeight = FontWeight.ExtraBold,
      color = textColor,
      textDecoration = if (isDropped) TextDecoration.LineThrough else TextDecoration.None,
      modifier = when (dieType) {
        DieType.D4 -> Modifier.offset(y = 2.dp)
        DieType.D10 -> Modifier.offset(y = 1.dp)
        else -> Modifier
      },
    )
    if (isDropped) {
      val strikeColor = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
      Canvas(modifier = Modifier.fillMaxSize()) {
        val pad = this.size.minDimension * 0.22f
        drawLine(
          color = strikeColor,
          start = Offset(pad, this.size.height - pad),
          end = Offset(this.size.width - pad, pad),
          strokeWidth = this.size.minDimension * 0.07f,
          cap = StrokeCap.Round,
        )
      }
    }
  }
}

@Composable
private fun RollRangeIndicator(
  minTotal: Int,
  maxTotal: Int,
  avgTotal: Double,
  currentTotal: Int?,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val span = (maxTotal - minTotal).coerceAtLeast(1)
  val rawFraction = if (currentTotal != null) {
    ((currentTotal - minTotal).toFloat() / span.toFloat()).coerceIn(0f, 1f)
  } else {
    0.5f
  }
  val animatedFraction by animateFloatAsState(
    targetValue = rawFraction,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessMediumLow,
    ),
    label = "RangeFractionAnimation",
  )

  val avgFormatted = if (avgTotal % 1.0 == 0.0) {
    avgTotal.toInt().toString()
  } else {
    String.format(java.util.Locale.US, "%.1f", avgTotal)
  }

  val percentileText = if (currentTotal != null) {
    val pct = (rawFraction * 100f).roundToInt()
    val tier = when {
      currentTotal == maxTotal -> "MAX!"
      currentTotal == minTotal -> "MIN"
      pct >= 75 -> "HIGH"
      pct <= 25 -> "LOW"
      else -> "AVG"
    }
    "$pct% · $tier"
  } else {
    null
  }

  val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
  val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
  val thumbCenterColor = MaterialTheme.colorScheme.surface

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Box(
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "Min $minTotal",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
          text = "Avg $avgFormatted",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.align(Alignment.Center),
        )
        Row(
          modifier = Modifier.align(Alignment.CenterEnd),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (percentileText != null) {
            Surface(
              shape = RoundedCornerShape(50),
              color = accentColor.copy(alpha = 0.15f),
            ) {
              Text(
                text = percentileText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
              )
            }
          }
          Text(
            text = "Max $maxTotal",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Custom Range Bar with Midpoint Tick and Glowing Marker
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp),
      ) {
        val barHeight = size.height * 0.65f
        val barTop = (size.height - barHeight) / 2f
        val cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)

        // Full track
        drawRoundRect(
          color = trackColor,
          topLeft = Offset(0f, barTop),
          size = Size(size.width, barHeight),
          cornerRadius = cornerRadius,
        )

        if (currentTotal != null) {
          val fillWidth = (size.width * animatedFraction).coerceAtLeast(barHeight)
          drawRoundRect(
            brush = Brush.horizontalGradient(
              colors = listOf(
                accentColor.copy(alpha = 0.45f),
                accentColor,
              ),
              startX = 0f,
              endX = fillWidth,
            ),
            topLeft = Offset(0f, barTop),
            size = Size(fillWidth, barHeight),
            cornerRadius = cornerRadius,
          )
        }

        // Midpoint (Average) tick mark
        val midX = size.width * 0.5f
        drawLine(
          color = tickColor,
          start = Offset(midX, 0f),
          end = Offset(midX, size.height),
          strokeWidth = 2.dp.toPx(),
          cap = StrokeCap.Round,
        )

        // Thumb indicator for current roll
        if (currentTotal != null) {
          val thumbRadius = size.height * 0.6f
          val thumbX = (size.width * animatedFraction).coerceIn(thumbRadius, size.width - thumbRadius)
          drawCircle(
            color = accentColor.copy(alpha = 0.3f),
            radius = thumbRadius * 1.4f,
            center = Offset(thumbX, size.height / 2f),
          )
          drawCircle(
            color = accentColor,
            radius = thumbRadius,
            center = Offset(thumbX, size.height / 2f),
          )
          drawCircle(
            color = thumbCenterColor,
            radius = thumbRadius * 0.42f,
            center = Offset(thumbX, size.height / 2f),
          )
        }
      }
    }
  }
}

@Composable
private fun RollHistoryPanelContent(
  history: List<DiceRollResult>,
  onSelectRoll: (DiceRollResult) -> Unit = {},
  onShowSpellInfo: (String) -> Unit = {},
  onClearHistory: () -> Unit,
) {
  var sortOrder by rememberSaveable { mutableStateOf(HistorySortOrder.NEWEST_FIRST) }
  var filterDie by rememberSaveable { mutableStateOf<DieType?>(null) }
  var sortMenuExpanded by remember { mutableStateOf(false) }
  var filterMenuExpanded by remember { mutableStateOf(false) }
  val listState = rememberLazyListState()
  val haptic = LocalHapticFeedback.current

  val availableDice = remember(history.toList()) {
    DieType.entries.filter { die -> history.any { it.dieType == die } }
  }

  val activeFilterDie = filterDie?.takeIf { it in availableDice }
  val latestRollId = history.firstOrNull()?.id

  val displayedHistory = remember(history.toList(), sortOrder, activeFilterDie) {
    val filtered = if (activeFilterDie != null) {
      history.filter { it.dieType == activeFilterDie }
    } else {
      history
    }
    when (sortOrder) {
      HistorySortOrder.NEWEST_FIRST -> filtered.sortedByDescending { it.id }
      HistorySortOrder.OLDEST_FIRST -> filtered.sortedBy { it.id }
      HistorySortOrder.HIGHEST_TOTAL -> filtered.sortedByDescending { it.total }
      HistorySortOrder.LOWEST_TOTAL -> filtered.sortedBy { it.total }
    }
  }

  LaunchedEffect(latestRollId, sortOrder) {
    if (latestRollId != null && sortOrder == HistorySortOrder.NEWEST_FIRST && displayedHistory.isNotEmpty()) {
      listState.animateScrollToItem(0)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .testTag("dice_history_panel"),
  ) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

    if (history.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "No rolls yet — tap Roll above to start your roll log!",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    } else {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Sort Button
          Box {
            FilterChip(
              selected = sortOrder != HistorySortOrder.NEWEST_FIRST,
              onClick = { sortMenuExpanded = true },
              label = { Text(text = sortOrder.label) },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Default.SwapVert,
                  contentDescription = "Sort rolls",
                  modifier = Modifier.size(16.dp),
                )
              },
              trailingIcon = {
                Icon(
                  imageVector = Icons.Default.ArrowDropDown,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              },
            )
            DropdownMenu(
              expanded = sortMenuExpanded,
              onDismissRequest = { sortMenuExpanded = false },
            ) {
              HistorySortOrder.entries.forEach { option ->
                DropdownMenuItem(
                  text = { Text(option.label) },
                  onClick = {
                    sortOrder = option
                    sortMenuExpanded = false
                  },
                  trailingIcon = if (sortOrder == option) {
                    {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  } else {
                    null
                  },
                )
              }
            }
          }

          // Filter Button
          Box {
            FilterChip(
              selected = activeFilterDie != null,
              onClick = { filterMenuExpanded = true },
              label = { Text(text = activeFilterDie?.label ?: "All Dice") },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Default.FilterList,
                  contentDescription = "Filter rolls by die",
                  modifier = Modifier.size(16.dp),
                )
              },
              trailingIcon = {
                Icon(
                  imageVector = Icons.Default.ArrowDropDown,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              },
            )
            DropdownMenu(
              expanded = filterMenuExpanded,
              onDismissRequest = { filterMenuExpanded = false },
            ) {
              DropdownMenuItem(
                text = { Text("All Dice") },
                onClick = {
                  filterDie = null
                  filterMenuExpanded = false
                },
                trailingIcon = if (activeFilterDie == null) {
                  {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                } else {
                  null
                },
              )
              availableDice.forEach { die ->
                DropdownMenuItem(
                  text = { Text(die.label) },
                  onClick = {
                    filterDie = die
                    filterMenuExpanded = false
                  },
                  trailingIcon = if (activeFilterDie == die) {
                    {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  } else {
                    null
                  },
                )
              }
            }
          }
        }

        IconButton(
          onClick = {
            filterDie = null
            onClearHistory()
          },
          modifier = Modifier.testTag("dice_history_clear_button"),
        ) {
          Icon(
            imageVector = Icons.Default.DeleteSweep,
            contentDescription = "Clear roll history",
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }

      if (displayedHistory.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "No ${activeFilterDie?.label ?: ""} rolls in history.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
      } else {
        LazyColumn(
          state = listState,
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .testTag("dice_history_list"),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(displayedHistory, key = { it.id }) { item ->
            val isLatest = item.id == latestRollId
            val linkedSpell = remember(item.spellId) { DndSpellCatalog.findById(item.spellId) }
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (isLatest) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              },
              border = BorderStroke(
                width = 1.dp,
                color = if (isLatest) {
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                } else {
                  MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                },
              ),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onSelectRoll(item) }
                .animateItem()
                .testTag("dice_history_item_${item.id}"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(40.dp)
                      .clip(CircleShape)
                      .background(
                        if (isLatest) {
                          MaterialTheme.colorScheme.primaryContainer
                        } else {
                          MaterialTheme.colorScheme.secondaryContainer
                        }
                      ),
                    contentAlignment = Alignment.Center,
                  ) {
                    PolyhedralDieIcon(
                      dieType = item.dieType,
                      color = if (isLatest) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                      },
                      modifier = Modifier.size(22.dp),
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = if (!item.label.isNullOrBlank()) {
                          "${item.label} • ${item.notation}"
                        } else {
                          item.notation
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                      )
                      if (item.isNatural20) {
                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                          Text("NAT 20")
                        }
                      } else if (item.isNatural1) {
                        Badge(containerColor = MaterialTheme.colorScheme.error) {
                          Text("NAT 1")
                        }
                      }
                    }
                    Text(
                      text = "#${item.id} · ${item.breakdown}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  if (linkedSpell != null) {
                    FilledTonalIconButton(
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onShowSpellInfo(linkedSpell.id)
                      },
                      modifier = Modifier
                        .size(28.dp)
                        .testTag("dice_history_spell_info_${item.id}"),
                      shape = CircleShape,
                      colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.primary,
                      ),
                    ) {
                      Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "View ${linkedSpell.name} info",
                        modifier = Modifier.size(15.dp),
                      )
                    }
                  }

                  Text(
                    text = item.total.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = when {
                      item.isNatural20 -> MaterialTheme.colorScheme.primary
                      item.isNatural1 -> MaterialTheme.colorScheme.error
                      isLatest -> MaterialTheme.colorScheme.primary
                      else -> MaterialTheme.colorScheme.onSurface
                    },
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
private fun StepperCard(
  label: String,
  inlinePrefix: String,
  valueText: String,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val currentOnDecrement by rememberUpdatedState(onDecrement)
  val currentOnIncrement by rememberUpdatedState(onIncrement)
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
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
      FilledIconButton(
        onClick = onDecrement,
        interactionSource = decrementInteractionSource,
        modifier = Modifier.size(32.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
      ) {
        Icon(
          imageVector = Icons.Default.Remove,
          contentDescription = "Decrease $label",
          modifier = Modifier.size(16.dp),
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = inlinePrefix,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
        Text(
          text = valueText,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
        )
      }
      FilledIconButton(
        onClick = onIncrement,
        interactionSource = incrementInteractionSource,
        modifier = Modifier.size(32.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
      ) {
        Icon(
          imageVector = Icons.Default.Add,
          contentDescription = "Increase $label",
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun DieSelectionButton(
  die: DieType,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  size: Dp = 40.dp,
) {
  val fillColor = if (isSelected) {
    MaterialTheme.colorScheme.primary
  } else {
    MaterialTheme.colorScheme.surfaceContainerHigh
  }
  val strokeColor = if (isSelected) {
    MaterialTheme.colorScheme.primary
  } else {
    MaterialTheme.colorScheme.onSurfaceVariant
  }
  val textColor = if (isSelected) {
    MaterialTheme.colorScheme.onPrimary
  } else {
    MaterialTheme.colorScheme.onSurface
  }
  val facetColor = if (isSelected) {
    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
  } else {
     strokeColor.copy(alpha = 0.15f)
  }

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .clickable(
        role = Role.Button,
        onClickLabel = "Select ${die.label}",
        onClick = onClick,
      )
      .semantics {
        contentDescription = die.label
        selected = isSelected
      },
    contentAlignment = Alignment.Center,
  ) {
    PolyhedralDieIcon(
      dieType = die,
      color = strokeColor,
      fillColor = fillColor,
      facetColor = facetColor,
      strokeWidthFraction = if (isSelected) 0.075f else 0.055f,
      modifier = Modifier.fillMaxSize(),
    )
    val textStyle = when {
      die == DieType.D100 -> MaterialTheme.typography.labelSmall
      size < 36.dp -> MaterialTheme.typography.labelSmall
      else -> MaterialTheme.typography.labelMedium
    }
    Text(
      text = die.sides.toString(),
      style = textStyle,
      fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
      color = textColor,
      textAlign = TextAlign.Center,
      modifier = when (die) {
        DieType.D4 -> Modifier.offset(y = (size * 0.05f).coerceAtLeast(1.dp))
        DieType.D10 -> Modifier.offset(y = (size * 0.02f).coerceAtLeast(0.5.dp))
        else -> Modifier
      },
    )
  }
}

@Composable
private fun PolyhedralDieIcon(
  dieType: DieType,
  color: Color,
  modifier: Modifier = Modifier,
  fillColor: Color = Color.Transparent,
  facetColor: Color = color.copy(alpha = color.alpha * 0.65f),
  strokeWidthFraction: Float = 0.08f,
) {
  Canvas(modifier = modifier) {
    val cx = size.width / 2f
    val cy = when (dieType) {
      DieType.D4 -> size.height * 0.58f
      else -> size.height / 2f
    }
    val radius = when (dieType) {
      DieType.D4, DieType.D6 -> size.minDimension * 0.47f
      else -> size.minDimension * 0.44f
    }
    val sides = dieType.polygonSides
    val rotationOffset = when (dieType) {
      DieType.D6 -> Math.PI / 4.0
      else -> -Math.PI / 2.0
    }

    val vertices = List(sides) { i ->
      val angle = rotationOffset + (2.0 * Math.PI * i / sides)
      Offset(
        x = cx + (radius * cos(angle)).toFloat(),
        y = cy + (radius * sin(angle)).toFloat(),
      )
    }

    val outlinePath = Path().apply {
      vertices.forEachIndexed { index, pt ->
        if (index == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
      }
      close()
    }

    if (fillColor != Color.Transparent) {
      drawPath(
        path = outlinePath,
        color = fillColor,
        style = Fill,
      )
    }

    // Draw subtle inner facet lines for d8, d12, d20
    if (dieType == DieType.D20 || dieType == DieType.D8 || dieType == DieType.D12) {
      val innerRadius = radius * 0.52f
      val innerVertices = List(3) { i ->
        val angle = -Math.PI / 2.0 + (2.0 * Math.PI * i / 3.0)
        Offset(
          x = cx + (innerRadius * cos(angle)).toFloat(),
          y = cy + (innerRadius * sin(angle)).toFloat(),
        )
      }
      val innerPath = Path().apply {
        innerVertices.forEachIndexed { index, pt ->
          if (index == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
        }
        close()
      }
      drawPath(
        path = innerPath,
        color = facetColor,
        style = Stroke(
          width = size.minDimension * 0.05f,
          cap = StrokeCap.Round,
          join = StrokeJoin.Round,
        ),
      )
    }

    drawPath(
      path = outlinePath,
      color = color,
      style = Stroke(
        width = size.minDimension * strokeWidthFraction,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
      ),
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
fun DiceRollerScreenPreview() {
  ToolboxTheme {
    DiceRollerScreen()
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true, widthDp = 320, name = "Dice Roller - Narrow Screen 320dp")
@Composable
fun DiceRollerScreenNarrowPreview() {
  ToolboxTheme {
    DiceRollerScreen()
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true, name = "Dice Roller - History Sheet Expanded")
@Composable
fun DiceRollerScreenExpandedPreview() {
  ToolboxTheme {
    DiceRollerScreen(
      initialSheetValue = SheetValue.Expanded,
      initialHistory = listOf(
        DiceRollResult(
          id = 3L,
          dieType = DieType.D20,
          diceCount = 1,
          modifier = 3,
          rollMode = RollMode.NORMAL,
          keptRolls = listOf(17),
          droppedRolls = emptyList(),
          total = 20,
        ),
        DiceRollResult(
          id = 2L,
          dieType = DieType.D6,
          diceCount = 2,
          modifier = 0,
          rollMode = RollMode.NORMAL,
          keptRolls = listOf(4, 5),
          droppedRolls = emptyList(),
          total = 9,
        ),
        DiceRollResult(
          id = 1L,
          dieType = DieType.D20,
          diceCount = 1,
          modifier = 0,
          rollMode = RollMode.ADVANTAGE,
          keptRolls = listOf(20),
          droppedRolls = listOf(7),
          total = 20,
        ),
      ),
    )
  }
}

@Preview(showBackground = true, name = "Roll Result - Empty Ready State")
@Composable
fun RollResultHeroEmptyPreview() {
  ToolboxTheme {
    Surface(modifier = Modifier.padding(16.dp)) {
      RollResultHero(
        latestRoll = null,
        selectedDie = DieType.D20,
        diceCount = 1,
        modifierValue = 3,
        currentNotation = "1d20 + 3",
        onTapToRoll = {},
      )
    }
  }
}

@Preview(showBackground = true, name = "Roll Result - Multi-Die Roll")
@Composable
fun RollResultHeroMultiDiePreview() {
  ToolboxTheme {
    Surface(modifier = Modifier.padding(16.dp)) {
      RollResultHero(
        latestRoll = DiceRollResult(
          id = 4L,
          dieType = DieType.D8,
          diceCount = 4,
          modifier = 4,
          rollMode = RollMode.NORMAL,
          keptRolls = listOf(8, 6, 5, 3),
          droppedRolls = emptyList(),
          total = 26,
        ),
        selectedDie = DieType.D8,
        diceCount = 4,
        modifierValue = 4,
        currentNotation = "4d8 + 4",
        onTapToRoll = {},
      )
    }
  }
}

@Preview(showBackground = true, name = "Roll Result - Natural 20 Advantage")
@Composable
fun RollResultHeroNat20Preview() {
  ToolboxTheme {
    Surface(modifier = Modifier.padding(16.dp)) {
      RollResultHero(
        latestRoll = DiceRollResult(
          id = 7L,
          dieType = DieType.D20,
          diceCount = 1,
          modifier = 5,
          rollMode = RollMode.ADVANTAGE,
          keptRolls = listOf(20),
          droppedRolls = listOf(8),
          total = 25,
        ),
        selectedDie = DieType.D20,
        diceCount = 1,
        modifierValue = 5,
        currentNotation = "1d20 (Adv) + 5",
        onTapToRoll = {},
      )
    }
  }
}

@Preview(showBackground = true, name = "Roll Result - Natural 1 Disadvantage")
@Composable
fun RollResultHeroNat1Preview() {
  ToolboxTheme {
    Surface(modifier = Modifier.padding(16.dp)) {
      RollResultHero(
        latestRoll = DiceRollResult(
          id = 8L,
          dieType = DieType.D20,
          diceCount = 1,
          modifier = -1,
          rollMode = RollMode.DISADVANTAGE,
          keptRolls = listOf(1),
          droppedRolls = listOf(16),
          total = 0,
        ),
        selectedDie = DieType.D20,
        diceCount = 1,
        modifierValue = -1,
        currentNotation = "1d20 (Dis) - 1",
        onTapToRoll = {},
      )
    }
  }
}
