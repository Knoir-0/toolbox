package dev.knoir.toolbox.ui.main

import android.content.SharedPreferences
import dev.knoir.toolbox.ui.settings.ToolDataImportResult
import dev.knoir.toolbox.ui.settings.ToolDataImportSource
import dev.knoir.toolbox.ui.tools.CHORD_BOOK_PREFS_NAME
import dev.knoir.toolbox.ui.tools.ChordBookPreferencesRepository
import dev.knoir.toolbox.ui.tools.ChordTuning
import dev.knoir.toolbox.ui.tools.CodesEngine
import dev.knoir.toolbox.ui.tools.DotLabelMode
import dev.knoir.toolbox.ui.tools.EnharmonicPreference
import dev.knoir.toolbox.ui.tools.FileThumbnailCache
import dev.knoir.toolbox.ui.tools.GalleryEngine
import dev.knoir.toolbox.ui.tools.GuitarTuningPreset
import dev.knoir.toolbox.ui.tools.InMemoryGuitarTunerRepository
import dev.knoir.toolbox.ui.tools.InMemoryNotesRepository
import dev.knoir.toolbox.ui.tools.InMemoryRecipeBookRepository
import dev.knoir.toolbox.ui.tools.InstrumentFamily
import dev.knoir.toolbox.ui.tools.MUSIC_PLAYER_PREFS_NAME
import dev.knoir.toolbox.ui.tools.MusicPlayerEngine
import dev.knoir.toolbox.ui.tools.NoteItem
import dev.knoir.toolbox.ui.tools.RecipeCategory
import dev.knoir.toolbox.ui.tools.RecipeItem
import dev.knoir.toolbox.ui.tools.SharedPreferencesGuitarTunerRepository
import dev.knoir.toolbox.ui.tools.SharedPreferencesNotesRepository
import java.io.File
import java.nio.file.Files
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertTrue
import org.junit.Test

class ToolStorageEngineTest {

  private class FakeSharedPreferences : SharedPreferences {
    private val data = mutableMapOf<String, Any?>()

    override fun getAll(): MutableMap<String, *> = HashMap(data)
    override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
      (data[key] as? Set<String>)?.toMutableSet() ?: defValues
    override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
    override fun contains(key: String?): Boolean = data.containsKey(key)
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
      private var clearRequested = false
      private val updates = mutableMapOf<String, Any?>()
      private val removals = mutableSetOf<String>()

      override fun putString(key: String?, value: String?): SharedPreferences.Editor {
        if (key != null) updates[key] = value
        return this
      }
      override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor {
        if (key != null) updates[key] = values?.toSet()
        return this
      }
      override fun putInt(key: String?, value: Int): SharedPreferences.Editor {
        if (key != null) updates[key] = value
        return this
      }
      override fun putLong(key: String?, value: Long): SharedPreferences.Editor {
        if (key != null) updates[key] = value
        return this
      }
      override fun putFloat(key: String?, value: Float): SharedPreferences.Editor {
        if (key != null) updates[key] = value
        return this
      }
      override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor {
        if (key != null) updates[key] = value
        return this
      }
      override fun remove(key: String?): SharedPreferences.Editor {
        if (key != null) {
          removals.add(key)
          updates.remove(key)
        }
        return this
      }
      override fun clear(): SharedPreferences.Editor {
        clearRequested = true
        updates.clear()
        removals.clear()
        return this
      }
      override fun commit(): Boolean {
        apply()
        return true
      }
      override fun apply() {
        if (clearRequested) data.clear()
        removals.forEach { data.remove(it) }
        updates.forEach { (k, v) ->
          if (v == null) data.remove(k) else data[k] = v
        }
      }
    }
  }

  @Test
  fun descriptors_matchToolCapabilitiesAndOmitStatelessTools() {
    val music = getToolStorageDescriptor(Tool.MUSIC)
    assertNotNull(music)
    assertTrue(music!!.hasCache)
    assertTrue(music.hasDataBackup)
    assertTrue(music.hasReset)
    assertEquals("music_backup.json", music.backupFilename)

    val notes = getToolStorageDescriptor(Tool.NOTES)
    assertNotNull(notes)
    assertFalse(notes!!.hasCache)
    assertTrue(notes.hasDataBackup)
    assertTrue(notes.hasReset)

    val gallery = getToolStorageDescriptor(Tool.GALLERY)
    assertNotNull(gallery)
    assertTrue(gallery!!.hasCache)
    assertFalse(gallery.hasDataBackup)
    assertTrue(gallery.hasReset)

    val camera = getToolStorageDescriptor(Tool.CAMERA)
    assertNotNull(camera)
    assertFalse(camera!!.hasCache)
    assertFalse(camera.hasDataBackup)
    assertTrue(camera.hasReset)

    val archive = getToolStorageDescriptor(Tool.ARCHIVE)
    assertNotNull(archive)
    assertTrue(archive!!.hasCache)
    assertFalse(archive.hasDataBackup)
    assertFalse(archive.hasReset)

    // Stateless tools return null so Settings shows zero clutter
    assertNull(getToolStorageDescriptor(Tool.CALCULATOR))
    assertNull(getToolStorageDescriptor(Tool.RULER))
    assertNull(getToolStorageDescriptor(Tool.UNIT_CONVERTER))
    assertNull(getToolStorageDescriptor(Tool.METRONOME))
    assertNull(getToolStorageDescriptor(Tool.CHESS))
    assertNull(getToolStorageDescriptor(Tool.SETTINGS))
  }

  @Test
  fun formatToolCacheSize_formatsBytesKbMbGbCleanly() {
    assertEquals("0 B", formatToolCacheSize(0L))
    assertEquals("512 B", formatToolCacheSize(512L))
    assertEquals("2 KB", formatToolCacheSize(2048L))
    assertEquals("1.5 MB", formatToolCacheSize((1.5 * 1024 * 1024).toLong()))
    assertEquals("1.25 GB", formatToolCacheSize((1.25 * 1024 * 1024 * 1024).toLong()))
  }

  @Test
  fun measureAndClearToolCache_deletesOnlyTargetToolCacheFiles() {
    val root = Files.createTempDirectory("toolbox_cache_test").toFile()
    val cacheDir = File(root, "cache").apply { mkdirs() }
    val filesDir = File(root, "files").apply { mkdirs() }

    try {
      // Seed Gallery cache + index + unrelated Files cache
      val galleryThumbs = File(cacheDir, "gallery_thumbs").apply { mkdirs() }
      File(galleryThumbs, "a.thumb").writeBytes(ByteArray(4096))
      File(filesDir, GalleryEngine.GALLERY_INDEX_CACHE_FILE_NAME).writeBytes(ByteArray(2048))

      val filesThumbs = File(cacheDir, FileThumbnailCache.DISK_CACHE_DIR_NAME).apply { mkdirs() }
      val unrelatedThumb = File(filesThumbs, "keep.thumb").apply { writeBytes(ByteArray(1024)) }

      val musicArt = File(cacheDir, "music_player_artwork_cache").apply { mkdirs() }
      File(musicArt, "cover.jpg").writeBytes(ByteArray(3072))
      File(filesDir, MusicPlayerEngine.MUSIC_INDEX_CACHE_FILE_NAME).writeBytes(ByteArray(1024))

      assertEquals(6144L, measureToolCacheBytes(Tool.GALLERY, cacheDir, filesDir))
      assertEquals(1024L, measureToolCacheBytes(Tool.FILES, cacheDir, filesDir))
      assertEquals(4096L, measureToolCacheBytes(Tool.MUSIC, cacheDir, filesDir))

      val freed = clearToolCache(Tool.GALLERY, cacheDir, filesDir)
      assertEquals(6144L, freed)
      assertEquals(0L, measureToolCacheBytes(Tool.GALLERY, cacheDir, filesDir))

      // Other tools' caches stay intact
      assertTrue(unrelatedThumb.exists())
      assertEquals(1024L, measureToolCacheBytes(Tool.FILES, cacheDir, filesDir))
      assertEquals(4096L, measureToolCacheBytes(Tool.MUSIC, cacheDir, filesDir))
    } finally {
      root.deleteRecursively()
    }
  }

  @Test
  fun singleToolBackupAndRestore_roundTripsAndCrossCompatibleWithFullBackup() {
    val notesRepo = InMemoryNotesRepository()
    notesRepo.saveNotes(listOf(NoteItem(id = "n1", title = "Groceries", content = "Milk, Bread")))
    notesRepo.saveLabels(listOf("Home"))

    val recipeRepo = InMemoryRecipeBookRepository()
    recipeRepo.saveCustomCatalogRecipes(
      listOf(
        RecipeItem(
          id = "r1",
          name = "Sourdough",
          subtitle = "Crusty artisan loaf",
          category = RecipeCategory.BAKING_AND_DESSERTS,
          prepTimeMinutes = 30,
          cookTimeMinutes = 40,
          servings = 1,
          ingredients = listOf("Flour", "Water"),
          instructions = listOf("Mix", "Bake"),
          isCustom = true,
        ),
      ),
    )

    val repos = ToolboxDataRepositories(
      notesRepository = notesRepo,
      recipeBookRepository = recipeRepo,
    )

    // 1. Export single tool (Notes) and full app backup
    val singleNotesJson = exportToolDataToJson(Tool.NOTES, repos)
    assertNotNull(singleNotesJson)
    val fullBackupJson = exportDataToJson(repos)

    // 2. Import single-tool Notes backup into fresh repos
    val freshNotes1 = InMemoryNotesRepository()
    val freshRecipes1 = InMemoryRecipeBookRepository()
    val freshRepos1 = ToolboxDataRepositories(
      notesRepository = freshNotes1,
      recipeBookRepository = freshRecipes1,
    )
    val singleResult = importToolDataFromJson(Tool.NOTES, singleNotesJson!!, freshRepos1)
    assertEquals(ToolDataImportResult.Success(ToolDataImportSource.SINGLE_TOOL_BACKUP), singleResult)
    assertEquals(1, freshNotes1.loadNotes().size)
    assertEquals("Groceries", freshNotes1.loadNotes().first().title)
    assertTrue(freshRecipes1.getCustomCatalogRecipes().isEmpty())

    // 3. Reject mismatched tool backup (Notes JSON imported into Recipes)
    val mismatchResult = importToolDataFromJson(Tool.RECIPES, singleNotesJson, freshRepos1)
    assertEquals(ToolDataImportResult.MissingToolSection, mismatchResult)

    // 4. Single-tool Restore from FULL app backup extracts ONLY Notes slice, leaving Recipes untouched!
    val freshNotes2 = InMemoryNotesRepository()
    val existingRecipes2 = InMemoryRecipeBookRepository()
    existingRecipes2.saveCustomCatalogRecipes(
      listOf(
        RecipeItem(
          id = "keep",
          name = "Keep Me",
          subtitle = "Quick pasta",
          category = RecipeCategory.PASTA_AND_GRAINS,
          prepTimeMinutes = 5,
          cookTimeMinutes = 10,
          servings = 2,
          ingredients = listOf("Pasta"),
          instructions = listOf("Boil"),
          isCustom = true,
        ),
      ),
    )
    val freshRepos2 = ToolboxDataRepositories(
      notesRepository = freshNotes2,
      recipeBookRepository = existingRecipes2,
    )
    val fullSliceResult = importToolDataFromJson(Tool.NOTES, fullBackupJson, freshRepos2)
    assertEquals(ToolDataImportResult.Success(ToolDataImportSource.FULL_APP_BACKUP), fullSliceResult)
    assertEquals(1, freshNotes2.loadNotes().size)
    assertEquals("Groceries", freshNotes2.loadNotes().first().title)
    // Recipes were NOT overwritten by the full backup
    assertEquals(listOf("Keep Me"), existingRecipes2.getCustomCatalogRecipes().map { it.name })

    // 5. Global importDataFromJson also accepts single-tool backup JSON cleanly
    val freshNotes3 = InMemoryNotesRepository()
    val freshRepos3 = ToolboxDataRepositories(
      notesRepository = freshNotes3,
      recipeBookRepository = existingRecipes2,
    )
    assertTrue(importDataFromJson(singleNotesJson, freshRepos3))
    assertEquals(1, freshNotes3.loadNotes().size)
    assertEquals(listOf("Keep Me"), existingRecipes2.getCustomCatalogRecipes().map { it.name })
  }

  @Test
  fun prefsBackedTool_codesAndMusic_roundTripAndResetCleanly() {
    val prefsMap = mutableMapOf<String, FakeSharedPreferences>()
    val provider: (String) -> SharedPreferences = { name ->
      prefsMap.getOrPut(name) { FakeSharedPreferences() }
    }

    provider(CodesEngine.PREFS_NAME).edit().putString("saved_codes_json", "[{\"id\":\"1\"}]").apply()
    provider(MUSIC_PLAYER_PREFS_NAME).edit().putString("playlists", "Road Trip").apply()
    provider(SharedPreferencesNotesRepository.PREFS_NAME).edit().putBoolean("keep_flag", true).apply()

    val repos = ToolboxDataRepositories(sharedPreferencesProvider = provider)

    val codesJson = exportToolDataToJson(Tool.CODES, repos)
    assertNotNull(codesJson)

    // Reset Codes only
    assertTrue(resetToolData(Tool.CODES, repos))
    assertNull(provider(CodesEngine.PREFS_NAME).getString("saved_codes_json", null))
    // Music & Notes prefs untouched
    assertEquals("Road Trip", provider(MUSIC_PLAYER_PREFS_NAME).getString("playlists", null))
    assertTrue(provider(SharedPreferencesNotesRepository.PREFS_NAME).getBoolean("keep_flag", false))

    // Restore Codes back from single-tool backup
    val restored = importToolDataFromJson(Tool.CODES, codesJson!!, repos)
    assertEquals(ToolDataImportResult.Success(ToolDataImportSource.SINGLE_TOOL_BACKUP), restored)
    assertEquals("[{\"id\":\"1\"}]", provider(CodesEngine.PREFS_NAME).getString("saved_codes_json", null))
  }

  @Test
  fun resetChordBookOrGuitarTuner_clearsSharedFavoriteTuningsWithNote() {
    val chordDescriptor = getToolStorageDescriptor(Tool.CHORD_BOOK)!!
    val tunerDescriptor = getToolStorageDescriptor(Tool.GUITAR_TUNER)!!
    assertTrue(chordDescriptor.resetSafeNote!!.contains("Tuner"))
    assertTrue(tunerDescriptor.resetSafeNote!!.contains("Chords"))
    assertEquals(listOf(Tool.CHORD_BOOK, Tool.GUITAR_TUNER), getRelatedToolsAffectedByChange(Tool.CHORD_BOOK))
    assertEquals(listOf(Tool.GUITAR_TUNER, Tool.CHORD_BOOK), getRelatedToolsAffectedByChange(Tool.GUITAR_TUNER))

    val prefsMap = mutableMapOf<String, FakeSharedPreferences>()
    val provider: (String) -> SharedPreferences = { name ->
      prefsMap.getOrPut(name) { FakeSharedPreferences() }
    }
    val chordPrefs = ChordBookPreferencesRepository(provider(CHORD_BOOK_PREFS_NAME))
    val tunerRepo = InMemoryGuitarTunerRepository()

    chordPrefs.saveCustomTunings(
      listOf(ChordTuning(id = "custom_1", name = "My Open C", instrument = InstrumentFamily.GUITAR_6, openStringMidi = listOf(36, 43, 48, 55, 60, 64), isCustom = true)),
    )
    chordPrefs.setCapoFret(4)
    chordPrefs.setEnharmonicPreference(EnharmonicPreference.FLATS)
    chordPrefs.setDotLabelMode(DotLabelMode.NOTES)

    tunerRepo.saveSelectedPreset(GuitarTuningPreset.DROP_D)
    tunerRepo.saveFavoriteTuningIds(setOf("custom_1", "guitar_drop_d"))
    provider(SharedPreferencesGuitarTunerRepository.PREFS_NAME)
      .edit()
      .putStringSet(SharedPreferencesGuitarTunerRepository.KEY_FAVORITE_TUNINGS, setOf("custom_1"))
      .apply()

    val repos = ToolboxDataRepositories(
      chordBookPreferences = chordPrefs,
      guitarTunerRepository = tunerRepo,
      sharedPreferencesProvider = provider,
    )

    // Resetting Chords clears Chord Book prefs AND resets shared favorite tunings
    assertTrue(resetToolData(Tool.CHORD_BOOK, repos))
    assertTrue(chordPrefs.loadCustomTunings().isEmpty())
    assertEquals(0, chordPrefs.getCapoFret())
    assertEquals(EnharmonicPreference.AUTO, chordPrefs.getEnharmonicPreference())
    assertEquals(DotLabelMode.INTERVALS, chordPrefs.getDotLabelMode())
    assertEquals(
      SharedPreferencesGuitarTunerRepository.DEFAULT_FAVORITE_KEYS.map {
        GuitarTuningPreset.fromKey(it)?.chordTuningId ?: it
      }.toSet(),
      tunerRepo.loadFavoriteTuningIds(),
    )
    assertFalse(
      provider(SharedPreferencesGuitarTunerRepository.PREFS_NAME)
        .contains(SharedPreferencesGuitarTunerRepository.KEY_FAVORITE_TUNINGS),
    )

    // Resetting Tuner resets selected preset AND shared favorite tunings
    tunerRepo.saveSelectedPreset(GuitarTuningPreset.DADGAD)
    tunerRepo.saveFavoriteTuningIds(setOf("guitar_dadgad"))
    assertTrue(resetToolData(Tool.GUITAR_TUNER, repos))
    assertEquals(GuitarTuningPreset.STANDARD, tunerRepo.loadSelectedPreset())
    assertEquals(
      SharedPreferencesGuitarTunerRepository.DEFAULT_FAVORITE_KEYS.map {
        GuitarTuningPreset.fromKey(it)?.chordTuningId ?: it
      }.toSet(),
      tunerRepo.loadFavoriteTuningIds(),
    )
  }
}
