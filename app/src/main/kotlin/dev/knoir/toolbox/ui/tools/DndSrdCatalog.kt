package dev.knoir.toolbox.ui.tools

import kotlinx.serialization.Serializable

enum class DndSpellCategory(val displayName: String) {
  DAMAGE("Damage"),
  HEALING("Healing"),
  BUFF_UTILITY("Buff & Utility"),
  WEAPONS("Weapons"),
}

enum class DndSpellSchool(val displayName: String) {
  ABJURATION("Abjuration"),
  CONJURATION("Conjuration"),
  DIVINATION("Divination"),
  ENCHANTMENT("Enchantment"),
  EVOCATION("Evocation"),
  ILLUSION("Illusion"),
  NECROMANCY("Necromancy"),
  TRANSMUTATION("Transmutation"),
}

enum class DndCharacterClass(val displayName: String) {
  BARD("Bard"),
  CLERIC("Cleric"),
  DRUID("Druid"),
  PALADIN("Paladin"),
  RANGER("Ranger"),
  SORCERER("Sorcerer"),
  WARLOCK("Warlock"),
  WIZARD("Wizard"),
}

enum class DndSpellComponent(val code: String, val displayName: String) {
  VERBAL("V", "Verbal"),
  SOMATIC("S", "Somatic"),
  MATERIAL("M", "Material"),
}

enum class DndWeaponType(val displayName: String) {
  SIMPLE_MELEE("Simple Melee"),
  SIMPLE_RANGED("Simple Ranged"),
  MARTIAL_MELEE("Martial Melee"),
  MARTIAL_RANGED("Martial Ranged"),
}

@Serializable
data class DndWeaponDetails(
  val weaponType: DndWeaponType,
  val properties: List<String> = emptyList(),
  val mastery: String,
  val weight: String? = null,
  val cost: String,
)

@Serializable
data class DndSpell(
  val id: String,
  val name: String,
  val level: Int,
  val school: DndSpellSchool? = null,
  val classes: List<DndCharacterClass> = emptyList(),
  val category: DndSpellCategory,
  val dieType: DieType,
  val diceCount: Int,
  val modifier: Int = 0,
  val damageType: String,
  val castingTime: String? = null,
  val castingTrigger: String? = null,
  val isRitual: Boolean = false,
  val range: String? = null,
  val components: List<DndSpellComponent> = emptyList(),
  val materialComponent: String? = null,
  val isMaterialConsumed: Boolean = false,
  val duration: String? = null,
  val isConcentration: Boolean = false,
  val description: String,
  val higherLevelDescription: String? = null,
  val weaponDetails: DndWeaponDetails? = null,
) {
  val isWeapon: Boolean
    get() = category == DndSpellCategory.WEAPONS || weaponDetails != null

  val levelLabel: String
    get() = when {
      level < 0 -> "Weapon"
      level == 0 -> "Cantrip"
      level == 1 -> "1st Level"
      level == 2 -> "2nd Level"
      level == 3 -> "3rd Level"
      else -> "${level}th Level"
    }

  val schoolOrTypeLabel: String
    get() = school?.displayName ?: weaponDetails?.weaponType?.displayName.orEmpty()

  val classesLabel: String
    get() = classes.joinToString(", ") { it.displayName }

  val componentsLabel: String
    get() = components.joinToString(", ") { it.code }

  val durationLabel: String?
    get() = when {
      duration == null -> null
      isConcentration -> "Concentration, ${duration.replaceFirstChar { it.lowercase() }}"
      else -> duration
    }

  val higherLevelTitle: String?
    get() = when {
      higherLevelDescription == null -> null
      level == 0 -> "Cantrip Upgrade"
      else -> "Using a Higher-Level Spell Slot"
    }

  val notation: String
    get() {
      if (diceCount <= 0) return modifier.toString()
      val base = "${diceCount}${dieType.label}"
      val modSuffix = when {
        modifier > 0 -> " + $modifier"
        modifier < 0 -> " - ${-modifier}"
        else -> ""
      }
      return "$base$modSuffix"
    }

  fun matches(query: String): Boolean {
    val terms = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (terms.isEmpty()) return true
    val haystack = buildString {
      append(name).append(' ')
      append(levelLabel).append(' ')
      append(schoolOrTypeLabel).append(' ')
      append(classesLabel).append(' ')
      append(category.displayName).append(' ')
      append(notation).append(' ')
      append(notation.replace(" ", "")).append(' ')
      append(damageType).append(' ')
      castingTime?.let { append(it).append(' ') }
      castingTrigger?.let { append(it).append(' ') }
      if (isRitual) append("ritual ")
      range?.let { append(it).append(' ') }
      if (components.isNotEmpty()) {
        append(componentsLabel).append(' ')
        components.forEach { append(it.displayName).append(' ') }
      }
      materialComponent?.let { append(it).append(' ') }
      if (isMaterialConsumed) append("consumed ")
      duration?.let { append(it).append(' ') }
      if (isConcentration) append("concentration ")
      append(description).append(' ')
      higherLevelTitle?.let { append(it).append(' ') }
      higherLevelDescription?.let { append(it).append(' ') }
      weaponDetails?.let { w ->
        w.properties.forEach { append(it).append(' ') }
        append(w.mastery).append(' ')
        w.weight?.let { append(it).append(' ') }
        append(w.cost).append(' ')
      }
    }.lowercase()
    return terms.all { haystack.contains(it) }
  }
}

object DndSpellCatalog {
  const val SRD_ATTRIBUTION_TEXT: String =
    "This work includes material from the System Reference Document 5.2.1 (“SRD 5.2.1”) by Wizards of the Coast LLC, available at https://www.dndbeyond.com/srd. The SRD 5.2.1 is licensed under the Creative Commons Attribution 4.0 International License, available at https://creativecommons.org/licenses/by/4.0/legalcode."

  val COMMON_SPELLS: List<DndSpell> by lazy {
    ToolboxCatalogLoader.loadJsonResource("catalogs/dnd_srd_catalog.json")
  }

  private val SPELLS_BY_ID: Map<String, DndSpell> by lazy {
    COMMON_SPELLS.associateBy { it.id }
  }

  fun findById(id: String?): DndSpell? {
    if (id.isNullOrBlank()) return null
    return SPELLS_BY_ID[id]
  }

  fun searchSpells(
    query: String = "",
    category: DndSpellCategory? = null,
    catalog: List<DndSpell> = COMMON_SPELLS,
  ): List<DndSpell> {
    val filtered = catalog.filter { spell ->
      (category == null || spell.category == category) && spell.matches(query)
    }
    val trimmed = query.trim().lowercase()
    if (trimmed.isEmpty()) return filtered
    return filtered.sortedWith(
      compareBy<DndSpell> { spell ->
        val lowerName = spell.name.lowercase()
        when {
          lowerName == trimmed -> 0
          lowerName.startsWith(trimmed) -> 1
          lowerName.contains(trimmed) -> 2
          else -> 3
        }
      }
    )
  }

}
