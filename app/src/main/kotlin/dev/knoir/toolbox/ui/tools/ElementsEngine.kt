package dev.knoir.toolbox.ui.tools

import kotlinx.serialization.Serializable

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

const val ELEMENTS_PREFS_NAME = "elements_tool_preferences"
private const val PREF_KEY_FAVORITE_ATOMIC_NUMBERS = "favorite_atomic_numbers"
const val PREF_KEY_SELECTED_ATOMIC_NUMBER = "selected_atomic_number"
const val PREF_KEY_WIDGET_ATOMIC_NUMBER = "elements_widget_atomic_number"
const val PREF_KEY_WIDGET_VIEW_MODE = "elements_widget_view_mode"

/**
 * Primary chemical categories of the Periodic Table of Elements.
 */
enum class ElementCategory(
  val label: String,
  val shortLabel: String,
  val description: String,
) {
  ALKALI_METAL(
    label = "Alkali Metal",
    shortLabel = "Alkali",
    description = "Group 1 highly reactive, soft, low-density metals with a single valence electron (ns¹).",
  ),
  ALKALINE_EARTH_METAL(
    label = "Alkaline Earth Metal",
    shortLabel = "Alkaline Earth",
    description = "Group 2 silvery-white, reactive metals with two valence electrons (ns²).",
  ),
  TRANSITION_METAL(
    label = "Transition Metal",
    shortLabel = "Transition",
    description = "d-block metals (Groups 3–12) characterized by variable oxidation states, high conductivity, and catalytic activity.",
  ),
  POST_TRANSITION_METAL(
    label = "Post-Transition Metal",
    shortLabel = "Post-Transition",
    description = "p-block metallic elements located between the transition metals and metalloids, typically softer with lower melting points.",
  ),
  METALLOID(
    label = "Metalloid",
    shortLabel = "Metalloid",
    description = "Semiconducting elements along the diagonal step line exhibiting intermediate properties between metals and nonmetals.",
  ),
  REACTIVE_NONMETAL(
    label = "Reactive Nonmetal",
    shortLabel = "Nonmetal",
    description = "Electronegative elements that form covalent compounds and acidic oxides, essential to organic and atmospheric chemistry.",
  ),
  HALOGEN(
    label = "Halogen",
    shortLabel = "Halogen",
    description = "Group 17 salt-forming nonmetals with seven valence electrons (ns² np⁵) that readily form −1 halide ions.",
  ),
  NOBLE_GAS(
    label = "Noble Gas",
    shortLabel = "Noble Gas",
    description = "Group 18 monatomic, odorless, colorless gases with filled valence shells and very low chemical reactivity.",
  ),
  LANTHANIDE(
    label = "Lanthanide",
    shortLabel = "Lanthanide",
    description = "4f-block rare-earth metals (Z = 57–71) prized for high-strength permanent magnets, lasers, and phosphors.",
  ),
  ACTINIDE(
    label = "Actinide",
    shortLabel = "Actinide",
    description = "5f-block radioactive heavy metals (Z = 89–103), including nuclear fuels uranium and plutonium.",
  ),
}

/**
 * Physical phase of an element at standard temperature and pressure (STP / 298.15 K, 1 atm),
 * or dynamically computed at any arbitrary temperature in Kelvin.
 */
enum class MatterPhase(
  val label: String,
  val badge: String,
) {
  SOLID("Solid", "s"),
  LIQUID("Liquid", "l"),
  GAS("Gas", "g"),
  UNKNOWN("Synthetic / Unknown", "?"),
}

/**
 * Orbital subshell block of the Periodic Table.
 */
enum class ElementBlock(
  val symbol: String,
  val label: String,
  val maxElectrons: Int,
  val orbitalBoxCount: Int,
) {
  S("s", "s-block", maxElectrons = 2, orbitalBoxCount = 1),
  P("p", "p-block", maxElectrons = 6, orbitalBoxCount = 3),
  D("d", "d-block", maxElectrons = 10, orbitalBoxCount = 5),
  F("f", "f-block", maxElectrons = 14, orbitalBoxCount = 7),
}

/**
 * Represents a populated atomic suborbital / subshell (e.g., `1s²`, `2p⁶`, `3d⁶`, `4f¹⁴`) with its
 * principal quantum number [principalShell] (`n = 1..7`), orbital [block] (`s`, `p`, `d`, `f`),
 * occupied [electrons], capacity, and Hund's-rule spin-pair orbital box distribution (`⇅` / `↑`).
 */
data class ElementSuborbital(
  val principalShell: Int,
  val block: ElementBlock,
  val electrons: Int,
  val isCore: Boolean = false,
) {
  val subshellLabel: String
    get() = "$principalShell${block.symbol}"

  val maxElectrons: Int
    get() = block.maxElectrons

  val orbitalBoxCount: Int
    get() = block.orbitalBoxCount

  val formattedNotation: String
    get() = "$subshellLabel${PeriodicTableEngine.toSuperscriptDigits(electrons)}"

  /**
   * Computes the electron occupancy (`0`, `1`, or `2`) in each spatial orbital box of this subshell
   * according to Hund's Rule of Maximum Multiplicity (each orbital box receives 1 spin-up `↑`
   * electron first before pairing with a spin-down `↓` electron `⇅`).
   */
  val orbitalBoxOccupancies: List<Int>
    get() {
      val boxes = orbitalBoxCount
      val clamped = electrons.coerceIn(0, maxElectrons)
      return List(boxes) { boxIdx ->
        when {
          clamped > boxes + boxIdx -> 2 // paired spin-up + spin-down (⇅)
          clamped > boxIdx -> 1         // single unpaired spin-up (↑)
          else -> 0                     // empty orbital (□)
        }
      }
    }

  val unpairedElectrons: Int
    get() = orbitalBoxOccupancies.count { it == 1 }

  /**
   * Formats the Hund's rule orbital spin box diagram for this suborbital (e.g., `[⇅][↑][↑][↑][↑]`).
   */
  val spinBoxesFormatted: String
    get() = orbitalBoxOccupancies.joinToString("") { occ ->
      when (occ) {
        2 -> "[⇅]"
        1 -> "[↑]"
        else -> "[ ]"
      }
    }
}

/**
 * Temperature display unit for melting/boiling points and the interactive phase simulator.
 */
enum class ElementTempUnit(
  val symbol: String,
  val label: String,
) {
  KELVIN("K", "Kelvin"),
  CELSIUS("°C", "Celsius"),
  FAHRENHEIT("°F", "Fahrenheit"),
  ;

  fun next(): ElementTempUnit = when (this) {
    KELVIN -> CELSIUS
    CELSIUS -> FAHRENHEIT
    FAHRENHEIT -> KELVIN
  }

  fun fromKelvin(kelvin: Double): Double = when (this) {
    KELVIN -> kelvin
    CELSIUS -> kelvin - 273.15
    FAHRENHEIT -> (kelvin - 273.15) * 9.0 / 5.0 + 32.0
  }

  fun formatKelvin(kelvin: Double?): String {
    if (kelvin == null) return "—"
    val converted = fromKelvin(kelvin)
    return if (abs(converted - converted.toLong()) < 0.05) {
      String.format(Locale.US, "%d %s", converted.toLong(), symbol)
    } else {
      String.format(Locale.US, "%.2f %s", converted, symbol)
    }
  }
}

/**
 * Comprehensive data model for a single chemical element (Z = 1..118).
 *
 * Grid coordinates:
 * - [gridRow] (1..7 for main table periods 1–7; 9 for Lanthanides 57–71; 10 for Actinides 89–103)
 * - [gridCol] (1..18)
 */
@Serializable
data class ChemicalElement(
  val atomicNumber: Int,
  val symbol: String,
  val name: String,
  val atomicMass: Double,
  val category: ElementCategory,
  val group: Int?, // 1..18 (null for f-block lanthanides/actinides 58-71 & 90-103)
  val period: Int, // 1..7
  val block: ElementBlock,
  val gridRow: Int,
  val gridCol: Int,
  val electronConfiguration: String,
  val electronShells: List<Int>,
  val electronegativity: Double?, // Pauling scale
  val density: Double?, // g/cm³ at STP (or g/L for gases noted in formatted output)
  val meltingPointK: Double?, // Kelvin
  val boilingPointK: Double?, // Kelvin
  val atomicRadiusPm: Int?, // Picometers (empirical/calculated)
  val ionizationEnergyKjMol: Double?, // First ionization energy in kJ/mol
  val oxidationStates: String,
  val standardPhase: MatterPhase,
  val discoveryYear: String,
  val discoveredBy: String,
  val summary: String,
) {
  val isRadioactive: Boolean
    get() = atomicNumber == 43 || atomicNumber == 61 || atomicNumber >= 84

  val formattedAtomicMass: String
    get() = if (atomicMass == atomicMass.toLong().toDouble()) {
      "[${atomicMass.toLong()}] u"
    } else {
      String.format(Locale.US, "%.4f u", atomicMass).trimEnd('0').trimEnd('.').let {
        if (it.endsWith(" u")) it else "$it u"
      }
    }

  val compactAtomicMass: String
    get() = if (atomicMass == atomicMass.toLong().toDouble()) {
      "[${atomicMass.toLong()}]"
    } else {
      String.format(Locale.US, "%.3f", atomicMass).trimEnd('0').trimEnd('.')
    }

  val shellsFormatted: String
    get() = electronShells.joinToString(" · ")

  /**
   * All populated atomic suborbitals from `1s` up to the outermost subshell, expanding any
   * noble-gas core (`[He]`, `[Ne]`, `[Ar]`, `[Kr]`, `[Xe]`, `[Rn]`) with [ElementSuborbital.isCore] = `true`.
   */
  val suborbitals: List<ElementSuborbital>
    get() = PeriodicTableEngine.parseElementSuborbitals(this)

  /**
   * The outer / valence suborbitals beyond the preceding noble-gas core (or all suborbitals for H and He).
   */
  val valenceSuborbitals: List<ElementSuborbital>
    get() = suborbitals.filter { !it.isCore }.ifEmpty { suborbitals }

  /**
   * Complete expanded suborbital electron configuration without noble-gas shorthand
   * (e.g. `"1s² 2s² 2p⁶ 3s² 3p⁶ 3d⁶ 4s²"`).
   */
  val fullElectronConfiguration: String
    get() = suborbitals.joinToString(" ") { it.formattedNotation }

  /**
   * Compact Hund's-rule orbital spin box representation of the outer/valence suborbitals
   * (e.g. `"3d⁶ [⇅][↑][↑][↑][↑] • 4s² [⇅]"`).
   */
  val valenceSuborbitalsSpinSummary: String
    get() = valenceSuborbitals.joinToString(" • ") { "${it.formattedNotation} ${it.spinBoxesFormatted}" }

  val groupLabel: String
    get() = group?.let { "Group $it" } ?: when (category) {
      ElementCategory.LANTHANIDE -> "Lanthanides (f-block)"
      ElementCategory.ACTINIDE -> "Actinides (f-block)"
      else -> "f-block"
    }

  /**
   * Computes the physical phase of this element at [temperatureK] Kelvin.
   */
  fun phaseAtTemperature(temperatureK: Double): MatterPhase {
    if (standardPhase == MatterPhase.UNKNOWN) return MatterPhase.UNKNOWN
    val melt = meltingPointK
    val boil = boilingPointK
    if (melt == null && boil == null) return standardPhase
    if (boil != null && temperatureK >= boil) return MatterPhase.GAS
    if (melt != null && temperatureK >= melt) return MatterPhase.LIQUID
    if (melt != null && temperatureK < melt) return MatterPhase.SOLID
    return standardPhase
  }
}

/**
 * Breakdown of a single element's contribution inside a parsed chemical formula (e.g. H₂O, C₆H₁₂O₆, Ca(OH)₂).
 */
data class MolarMassElementComponent(
  val element: ChemicalElement,
  val count: Int,
  val subtotalMass: Double,
  val massPercentage: Double,
)

/**
 * Result of parsing and evaluating a chemical formula for molar mass & elemental composition.
 */
sealed class MolarMassResult {
  data class Success(
    val formula: String,
    val totalMolarMass: Double,
    val totalAtoms: Int,
    val components: List<MolarMassElementComponent>,
  ) : MolarMassResult() {
    val formattedMolarMass: String
      get() = String.format(Locale.US, "%.4f g/mol", totalMolarMass)
  }

  data class Error(val message: String) : MolarMassResult()
}

/**
 * Persistence interface for user-favorited elements.
 */
interface ElementsRepository {
  fun loadFavoriteAtomicNumbers(): Set<Int>
  fun saveFavoriteAtomicNumbers(favorites: Set<Int>)
  fun toggleFavorite(atomicNumber: Int): Set<Int> {
    val current = loadFavoriteAtomicNumbers().toMutableSet()
    if (atomicNumber in current) {
      current.remove(atomicNumber)
    } else {
      current.add(atomicNumber)
    }
    saveFavoriteAtomicNumbers(current)
    return current
  }
}

class InMemoryElementsRepository(
  initialFavorites: Set<Int> = emptySet(),
) : ElementsRepository {
  private var favorites: Set<Int> = initialFavorites.toSet()

  override fun loadFavoriteAtomicNumbers(): Set<Int> = favorites

  override fun saveFavoriteAtomicNumbers(favorites: Set<Int>) {
    this.favorites = favorites.filter { it in 1..118 }.toSet()
  }
}

class SharedPreferencesElementsRepository(
  private val prefs: SharedPreferences,
  private val appContext: Context? = null,
) : ElementsRepository {
  constructor(context: Context) : this(
    prefs = context.getSharedPreferences(ELEMENTS_PREFS_NAME, Context.MODE_PRIVATE),
    appContext = context.applicationContext ?: context,
  )

  override fun loadFavoriteAtomicNumbers(): Set<Int> {
    val raw = prefs.getString(PREF_KEY_FAVORITE_ATOMIC_NUMBERS, null) ?: return emptySet()
    if (raw.isBlank()) return emptySet()
    return raw.split(",")
      .mapNotNull { it.trim().toIntOrNull() }
      .filter { it in 1..118 }
      .toSet()
  }

  override fun saveFavoriteAtomicNumbers(favorites: Set<Int>) {
    val cleaned = favorites.filter { it in 1..118 }.sorted().joinToString(",")
    prefs.edit().putString(PREF_KEY_FAVORITE_ATOMIC_NUMBERS, cleaned).apply()
    ElementsWidgets.updateAllWidgets(appContext)
  }
}

/**
 * Computed layout metrics (in pixels) for the 18-column Periodic Table grid at a given
 * viewport width and zoom multiplier.
 *
 * At [PeriodicTableEngine.DEFAULT_TABLE_ZOOM] (`1.0f`), the full 18-group table + period badge
 * column fits within [viewportWidthPx] across the full device width.
 */
data class PeriodicTableGridMetrics(
  val viewportWidthPx: Int,
  val tableWidthPx: Int,
  val contentWidthPx: Int,
  val horizontalPaddingPx: Int,
  val periodColumnWidthPx: Int,
  val tileWidthPx: Int,
  val tileHeightPx: Int,
  val tileSpacingPx: Int,
)

/**
 * Core engine and complete IUPAC 118-element database for the Periodic Table of Elements tool.
 */
object PeriodicTableEngine {

  const val STP_TEMPERATURE_K = 298.15
  const val MIN_SIMULATOR_TEMP_K = 0f
  const val MAX_SIMULATOR_TEMP_K = 6000f

  const val DEFAULT_TABLE_ZOOM = 1.0f
  const val MIN_TABLE_ZOOM = 1.0f
  const val MAX_TABLE_ZOOM = 4.0f

  data class PendingWidgetNavigationRequest(
    val atomicNumber: Int? = null,
    val openInspector: Boolean = false,
    val openSearch: Boolean = false,
    val openMolarMass: Boolean = false,
    val requestId: Long = System.nanoTime(),
  )

  var pendingWidgetNavigationRequest by mutableStateOf<PendingWidgetNavigationRequest?>(null)
    private set

  fun requestWidgetNavigation(
    atomicNumber: Int? = null,
    openInspector: Boolean = false,
    openSearch: Boolean = false,
    openMolarMass: Boolean = false,
  ) {
    pendingWidgetNavigationRequest = PendingWidgetNavigationRequest(
      atomicNumber = atomicNumber?.coerceIn(1, 118),
      openInspector = openInspector,
      openSearch = openSearch,
      openMolarMass = openMolarMass,
    )
  }

  fun consumePendingWidgetNavigationRequest(): PendingWidgetNavigationRequest? {
    val current = pendingWidgetNavigationRequest
    pendingWidgetNavigationRequest = null
    return current
  }

  const val BASE_TILE_WIDTH_DP = 52f
  const val BASE_TILE_HEIGHT_DP = 58f
  const val BASE_TILE_SPACING_DP = 3f
  const val BASE_PERIOD_COLUMN_WIDTH_DP = 22f
  const val BASE_TABLE_CONTENT_WIDTH_DP =
    BASE_PERIOD_COLUMN_WIDTH_DP + (18f * BASE_TILE_WIDTH_DP) + (18f * BASE_TILE_SPACING_DP) // 1012f

  val ALL_ELEMENTS: List<ChemicalElement> by lazy {
    ToolboxCatalogLoader.loadJsonResource("catalogs/elements_catalog.json")
  }

  private val BY_ATOMIC_NUMBER: Map<Int, ChemicalElement> =
    ALL_ELEMENTS.associateBy { it.atomicNumber }

  private val BY_SYMBOL_CASE_SENSITIVE: Map<String, ChemicalElement> =
    ALL_ELEMENTS.associateBy { it.symbol }

  private val BY_SYMBOL_LOWER: Map<String, ChemicalElement> =
    ALL_ELEMENTS.associateBy { it.symbol.lowercase(Locale.ROOT) }

  private val BY_GRID_CELL: Map<Pair<Int, Int>, ChemicalElement> =
    ALL_ELEMENTS.associateBy { it.gridRow to it.gridCol }

  fun byAtomicNumber(atomicNumber: Int): ChemicalElement? = BY_ATOMIC_NUMBER[atomicNumber]

  fun bySymbol(symbol: String): ChemicalElement? =
    BY_SYMBOL_LOWER[symbol.trim().lowercase(Locale.ROOT)]

  fun byGridPosition(row: Int, col: Int): ChemicalElement? = BY_GRID_CELL[row to col]

  private val SUPERSCRIPT_DIGITS = charArrayOf('⁰', '¹', '²', '³', '⁴', '⁵', '⁶', '⁷', '⁸', '⁹')

  fun toSuperscriptDigits(number: Int): String {
    return number.toString().map { ch ->
      if (ch in '0'..'9') SUPERSCRIPT_DIGITS[ch - '0'] else ch
    }.joinToString("")
  }

  private fun parseSuperscriptOrAsciiInt(raw: String): Int? {
    if (raw.isEmpty()) return null
    var acc = 0
    for (ch in raw) {
      val digit = when (ch) {
        in '0'..'9' -> ch - '0'
        '⁰' -> 0
        '¹' -> 1
        '²' -> 2
        '³' -> 3
        '⁴' -> 4
        '⁵' -> 5
        '⁶' -> 6
        '⁷' -> 7
        '⁸' -> 8
        '⁹' -> 9
        else -> return null
      }
      acc = acc * 10 + digit
    }
    return acc
  }

  private val SUBORBITALS_CACHE: Map<Int, List<ElementSuborbital>> by lazy {
    val cache = HashMap<Int, List<ElementSuborbital>>(128)
    fun resolveFor(element: ChemicalElement): List<ElementSuborbital> {
      cache[element.atomicNumber]?.let { return it }
      val result = ArrayList<ElementSuborbital>()
      val tokens = element.electronConfiguration.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
      for (token in tokens) {
        if (token.startsWith("[") && token.endsWith("]") && token.length > 2) {
          val coreSymbol = token.substring(1, token.length - 1)
          val coreElement = BY_SYMBOL_CASE_SENSITIVE[coreSymbol] ?: bySymbol(coreSymbol)
          if (coreElement != null && coreElement.atomicNumber != element.atomicNumber) {
            resolveFor(coreElement).forEach { sub ->
              result.add(sub.copy(isCore = true))
            }
          }
        } else {
          var idx = 0
          while (idx < token.length && token[idx].isDigit()) {
            idx++
          }
          val shell = token.substring(0, idx).toIntOrNull() ?: continue
          if (idx >= token.length) continue
          val blockChar = token[idx].lowercaseChar()
          val block = when (blockChar) {
            's' -> ElementBlock.S
            'p' -> ElementBlock.P
            'd' -> ElementBlock.D
            'f' -> ElementBlock.F
            else -> continue
          }
          val countStr = token.substring(idx + 1)
          val electrons = parseSuperscriptOrAsciiInt(countStr) ?: 1
          result.add(
            ElementSuborbital(
              principalShell = shell,
              block = block,
              electrons = electrons,
              isCore = false,
            )
          )
        }
      }
      cache[element.atomicNumber] = result
      return result
    }
    for (el in ALL_ELEMENTS) {
      resolveFor(el)
    }
    cache
  }

  /**
   * Returns the complete ordered list of populated [ElementSuborbital]s for [element],
   * expanding any noble-gas core (`[He]`, `[Ne]`, `[Ar]`, `[Kr]`, `[Xe]`, `[Rn]`).
   */
  fun parseElementSuborbitals(element: ChemicalElement): List<ElementSuborbital> {
    return SUBORBITALS_CACHE[element.atomicNumber].orEmpty()
  }

  /**
   * Filters and sorts elements according to optional search query, category filter, phase filter,
   * block filter, and favorites-only flag.
   */
  fun filterElements(
    query: String = "",
    category: ElementCategory? = null,
    phase: MatterPhase? = null,
    block: ElementBlock? = null,
    favoritesOnly: Boolean = false,
    favoriteAtomicNumbers: Set<Int> = emptySet(),
    temperatureK: Double? = null,
  ): List<ChemicalElement> {
    val trimmed = query.trim()
    val queryLower = trimmed.lowercase(Locale.ROOT)
    val queryAtomicNum = trimmed.toIntOrNull()

    return ALL_ELEMENTS.filter { element ->
      if (favoritesOnly && element.atomicNumber !in favoriteAtomicNumbers) return@filter false
      if (category != null && element.category != category) return@filter false
      if (block != null && element.block != block) return@filter false
      if (phase != null) {
        val activePhase = if (temperatureK != null) {
          element.phaseAtTemperature(temperatureK)
        } else {
          element.standardPhase
        }
        if (activePhase != phase) return@filter false
      }
      if (queryLower.isEmpty()) return@filter true

      if (queryAtomicNum != null && element.atomicNumber == queryAtomicNum) return@filter true
      element.symbol.lowercase(Locale.ROOT) == queryLower ||
        element.name.lowercase(Locale.ROOT).contains(queryLower) ||
        element.symbol.lowercase(Locale.ROOT).contains(queryLower) ||
        element.atomicNumber.toString().startsWith(queryLower) ||
        element.category.label.lowercase(Locale.ROOT).contains(queryLower) ||
        element.electronConfiguration.lowercase(Locale.ROOT).contains(queryLower) ||
        element.discoveredBy.lowercase(Locale.ROOT).contains(queryLower) ||
        element.discoveryYear.lowercase(Locale.ROOT).contains(queryLower) ||
        element.summary.lowercase(Locale.ROOT).contains(queryLower)
    }.sortedWith(
      compareBy<ChemicalElement> { element ->
        if (queryLower.isEmpty()) {
          0
        } else {
          when {
            element.symbol.equals(trimmed, ignoreCase = true) -> 0
            queryAtomicNum != null && element.atomicNumber == queryAtomicNum -> 1
            element.name.equals(trimmed, ignoreCase = true) -> 2
            element.name.lowercase(Locale.ROOT).startsWith(queryLower) -> 3
            element.symbol.lowercase(Locale.ROOT).startsWith(queryLower) -> 4
            else -> 5
          }
        }
      }.thenBy { it.atomicNumber }
    )
  }

  private const val MAX_FORMULA_ATOM_COUNT = 1_000_000L

  private val DIGIT_DOT_DIGIT_REGEX = Regex("""(\d+)\.(\d+)""")

  /**
   * Distinguishes non-stoichiometric decimal subscripts (e.g. `Fe0.95O`, `C6H12O6.5`) from ASCII
   * hydrate separators (e.g. `CuSO4.5H2O`). A `digits.digits` run is treated as a decimal when the
   * whole part is zero or when the fractional digits are not followed by a new formula term.
   */
  private fun looksLikeDecimalStoichiometry(formula: String): Boolean {
    return DIGIT_DOT_DIGIT_REGEX.findAll(formula).any { match ->
      val wholePart = match.groupValues[1]
      val nextChar = formula.getOrNull(match.range.last + 1)
      wholePart.all { it == '0' } ||
        nextChar == null ||
        !(nextChar.isUpperCase() || nextChar == '(' || nextChar == '[')
    }
  }

  /**
   * Parses a chemical formula (supporting nested parentheses/brackets, subscript digits `₀–₉`,
   * and hydrate middle dots `·` / `*`, e.g., `"H2O"`, `"C6H12O6"`, `"Ca(OH)2"`, `"CuSO4·5H2O"`)
   * and computes its total molar mass and per-element mass percentages.
   */
  fun calculateMolarMass(rawFormula: String): MolarMassResult {
    val normalized = normalizeChemicalFormula(rawFormula)
    if (normalized.isEmpty()) {
      return MolarMassResult.Error("Enter a chemical formula (e.g. H2O, C6H12O6, Ca(OH)2)")
    }

    if (
      normalized.startsWith('.') ||
      normalized.endsWith('.') ||
      normalized.contains("..") ||
      looksLikeDecimalStoichiometry(normalized)
    ) {
      return MolarMassResult.Error(
        "Decimal stoichiometry is not supported; use whole-number subscripts or '·' for hydrates"
      )
    }

    // Support hydrates separated by '·', '*', or unambiguous '.'
    val rawParts = normalized.split('.', '·', '*')
    if (rawParts.any { it.trim().isEmpty() }) {
      return MolarMassResult.Error("Invalid chemical formula")
    }
    val parts = rawParts.map { it.trim() }
    if (parts.isEmpty()) {
      return MolarMassResult.Error("Invalid chemical formula")
    }

    val totalCounts = linkedMapOf<ChemicalElement, Long>()
    for (part in parts) {
      var idx = 0
      var leadingMultiplier = 1L
      if (idx < part.length && part[idx].isDigit()) {
        val start = idx
        while (idx < part.length && part[idx].isDigit()) idx++
        leadingMultiplier = part.substring(start, idx).toLongOrNull()
          ?: return MolarMassResult.Error("Multiplier too large in '$part'")
        if (leadingMultiplier <= 0L) {
          return MolarMassResult.Error("Formula multiplier must be positive")
        }
        if (leadingMultiplier > MAX_FORMULA_ATOM_COUNT) {
          return MolarMassResult.Error("Multiplier too large in '$part'")
        }
      }
      val subFormula = part.substring(idx)
      if (subFormula.isEmpty()) {
        return MolarMassResult.Error("Missing elements after multiplier in '$part'")
      }

      when (val subResult = parseSingleFormulaTerm(subFormula)) {
        is FormulaTermParseResult.Error -> return MolarMassResult.Error(subResult.message)
        is FormulaTermParseResult.Success -> {
          for ((el, count) in subResult.counts) {
            val scaled = count * leadingMultiplier
            if (scaled > MAX_FORMULA_ATOM_COUNT) {
              return MolarMassResult.Error("Atom count exceeds maximum limit ($MAX_FORMULA_ATOM_COUNT)")
            }
            val updated = (totalCounts[el] ?: 0L) + scaled
            if (updated > MAX_FORMULA_ATOM_COUNT) {
              return MolarMassResult.Error("Atom count exceeds maximum limit ($MAX_FORMULA_ATOM_COUNT)")
            }
            totalCounts[el] = updated
          }
        }
      }
    }

    if (totalCounts.isEmpty()) {
      return MolarMassResult.Error("No valid chemical elements found in '$rawFormula'")
    }

    val totalAtomsLong = totalCounts.values.sum()
    if (totalAtomsLong <= 0L || totalAtomsLong > MAX_FORMULA_ATOM_COUNT) {
      return MolarMassResult.Error("Total atom count exceeds maximum limit ($MAX_FORMULA_ATOM_COUNT)")
    }

    val totalMass = totalCounts.entries.sumOf { (el, count) -> el.atomicMass * count.toDouble() }
    val totalAtoms = totalAtomsLong.toInt()
    val components = totalCounts.entries
      .sortedBy { it.key.atomicNumber }
      .map { (el, count) ->
        val countInt = count.toInt()
        val sub = el.atomicMass * count.toDouble()
        val pct = if (totalMass > 0.0) (sub / totalMass) * 100.0 else 0.0
        MolarMassElementComponent(
          element = el,
          count = countInt,
          subtotalMass = sub,
          massPercentage = pct,
        )
      }

    return MolarMassResult.Success(
      formula = normalized,
      totalMolarMass = totalMass,
      totalAtoms = totalAtoms,
      components = components,
    )
  }

  private fun normalizeChemicalFormula(raw: String): String {
    val sb = StringBuilder()
    for (ch in raw.trim()) {
      when (ch) {
        '₀' -> sb.append('0')
        '₁' -> sb.append('1')
        '₂' -> sb.append('2')
        '₃' -> sb.append('3')
        '₄' -> sb.append('4')
        '₅' -> sb.append('5')
        '₆' -> sb.append('6')
        '₇' -> sb.append('7')
        '₈' -> sb.append('8')
        '₉' -> sb.append('9')
        '[', '{' -> sb.append('(')
        ']', '}' -> sb.append(')')
        ' ' -> {}
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  private sealed class FormulaTermParseResult {
    data class Success(val counts: Map<ChemicalElement, Long>) : FormulaTermParseResult()
    data class Error(val message: String) : FormulaTermParseResult()
  }

  private fun parseSingleFormulaTerm(formula: String): FormulaTermParseResult {
    val stack = ArrayDeque<MutableMap<ChemicalElement, Long>>()
    stack.addLast(linkedMapOf())
    var i = 0

    while (i < formula.length) {
      val ch = formula[i]
      when {
        ch == '(' -> {
          stack.addLast(linkedMapOf())
          i++
        }
        ch == ')' -> {
          if (stack.size <= 1) {
            return FormulaTermParseResult.Error("Unmatched closing parenthesis ')'")
          }
          i++
          val numStart = i
          while (i < formula.length && formula[i].isDigit()) i++
          val groupMultiplier = if (i > numStart) {
            formula.substring(numStart, i).toLongOrNull()
              ?: return FormulaTermParseResult.Error("Subscript number too large")
          } else {
            1L
          }
          if (groupMultiplier <= 0L) {
            return FormulaTermParseResult.Error("Subscript must be at least 1")
          }
          if (groupMultiplier > MAX_FORMULA_ATOM_COUNT) {
            return FormulaTermParseResult.Error("Subscript number too large")
          }
          val popped = stack.removeLast()
          if (popped.isEmpty()) {
            return FormulaTermParseResult.Error("Empty parentheses '()' in formula")
          }
          val top = stack.last()
          for ((el, count) in popped) {
            val scaled = count * groupMultiplier
            if (scaled > MAX_FORMULA_ATOM_COUNT) {
              return FormulaTermResultTooLarge()
            }
            val updated = (top[el] ?: 0L) + scaled
            if (updated > MAX_FORMULA_ATOM_COUNT) {
              return FormulaTermResultTooLarge()
            }
            top[el] = updated
          }
        }
        ch.isUpperCase() -> {
          val symStart = i
          i++
          while (i < formula.length && formula[i].isLowerCase()) i++
          val symbol = formula.substring(symStart, i)
          val element = BY_SYMBOL_CASE_SENSITIVE[symbol]
            ?: return FormulaTermParseResult.Error("Unknown element symbol '$symbol'")

          val numStart = i
          while (i < formula.length && formula[i].isDigit()) i++
          val count = if (i > numStart) {
            formula.substring(numStart, i).toLongOrNull()
              ?: return FormulaTermResultTooLarge()
          } else {
            1L
          }
          if (count <= 0L) {
            return FormulaTermParseResult.Error("Element count must be at least 1")
          }
          if (count > MAX_FORMULA_ATOM_COUNT) {
            return FormulaTermResultTooLarge()
          }
          val top = stack.last()
          val updated = (top[element] ?: 0L) + count
          if (updated > MAX_FORMULA_ATOM_COUNT) {
            return FormulaTermResultTooLarge()
          }
          top[element] = updated
        }
        else -> {
          return FormulaTermParseResult.Error("Unexpected character '$ch' in formula")
        }
      }
    }

    if (stack.size != 1) {
      return FormulaTermParseResult.Error("Unclosed opening parenthesis '('")
    }
    return FormulaTermParseResult.Success(stack.last())
  }

  private fun FormulaTermResultTooLarge(): FormulaTermParseResult =
    FormulaTermParseResult.Error("Subscript count is too large")

  /**
   * Common sample formulas for quick one-tap testing in the Molar Mass Calculator.
   */
  val SAMPLE_FORMULAS: List<Pair<String, String>> = listOf(
    "H2O" to "Water",
    "NaCl" to "Sodium Chloride",
    "C6H12O6" to "Glucose",
    "Ca(OH)2" to "Calcium Hydroxide",
    "H2SO4" to "Sulfuric Acid",
    "C8H10N4O2" to "Caffeine",
    "Fe2O3" to "Iron(III) Oxide",
    "CuSO4·5H2O" to "Copper(II) Sulfate Pentahydrate",
  )

  /**
   * Applies a multiplicative pinch [zoomChange] to [currentZoom], clamped within
   * [MIN_TABLE_ZOOM] (`1.0f`, full device width) and [MAX_TABLE_ZOOM] (`4.0f`).
   */
  fun calculateTableZoom(currentZoom: Float, zoomChange: Float): Float {
    val base = currentZoom.coerceIn(MIN_TABLE_ZOOM, MAX_TABLE_ZOOM)
    if (zoomChange <= 0f || zoomChange.isNaN()) return base
    return (base * zoomChange).coerceIn(MIN_TABLE_ZOOM, MAX_TABLE_ZOOM)
  }

  /**
   * Computes pixel dimensions for the 18-column Periodic Table grid so that at
   * [DEFAULT_TABLE_ZOOM] (`1.0f`) the entire 18-column table + period column spans the full
   * [viewportWidthPx] without overflowing, and scales monotonically as [zoom] increases.
   */
  fun calculateTableGridMetrics(
    viewportWidthPx: Int,
    zoom: Float = DEFAULT_TABLE_ZOOM,
    horizontalPaddingPx: Int = 0,
  ): PeriodicTableGridMetrics {
    val clampedZoom = zoom.coerceIn(MIN_TABLE_ZOOM, MAX_TABLE_ZOOM)
    val safeViewportWidthPx = viewportWidthPx.coerceAtLeast(19)
    val safePaddingPx = horizontalPaddingPx.coerceAtLeast(0).coerceAtMost(safeViewportWidthPx / 8)
    val baseContentWidthPx = (safeViewportWidthPx - 2 * safePaddingPx).coerceAtLeast(19)

    val baseSpacingPx =
      ((baseContentWidthPx * BASE_TILE_SPACING_DP) / BASE_TABLE_CONTENT_WIDTH_DP)
        .roundToInt()
        .coerceAtLeast(1)
    val basePeriodWidthPx =
      ((baseContentWidthPx * BASE_PERIOD_COLUMN_WIDTH_DP) / BASE_TABLE_CONTENT_WIDTH_DP)
        .roundToInt()
        .coerceAtLeast(1)
    val baseTileWidthPx =
      ((baseContentWidthPx - basePeriodWidthPx - 18 * baseSpacingPx) / 18)
        .coerceAtLeast(1)
    val baseTileHeightPx =
      ((baseTileWidthPx * BASE_TILE_HEIGHT_DP) / BASE_TILE_WIDTH_DP)
        .roundToInt()
        .coerceAtLeast(1)

    val tileWidthPx = (baseTileWidthPx * clampedZoom).roundToInt().coerceAtLeast(1)
    val tileHeightPx = (baseTileHeightPx * clampedZoom).roundToInt().coerceAtLeast(1)
    val periodColumnWidthPx = (basePeriodWidthPx * clampedZoom).roundToInt().coerceAtLeast(1)
    val tileSpacingPx = (baseSpacingPx * clampedZoom).roundToInt().coerceAtLeast(1)

    val contentWidthPx = periodColumnWidthPx + (18 * tileWidthPx) + (18 * tileSpacingPx)
    val tableWidthPx = maxOf(safeViewportWidthPx, contentWidthPx + (2 * safePaddingPx))

    return PeriodicTableGridMetrics(
      viewportWidthPx = safeViewportWidthPx,
      tableWidthPx = tableWidthPx,
      contentWidthPx = contentWidthPx,
      horizontalPaddingPx = safePaddingPx,
      periodColumnWidthPx = periodColumnWidthPx,
      tileWidthPx = tileWidthPx,
      tileHeightPx = tileHeightPx,
      tileSpacingPx = tileSpacingPx,
    )
  }
}
