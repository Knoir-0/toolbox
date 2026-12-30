package dev.knoir.toolbox.ui.main

import android.content.Context
import dev.knoir.toolbox.ui.settings.ToolDataImportResult
import dev.knoir.toolbox.ui.settings.ToolDataImportSource
import dev.knoir.toolbox.ui.settings.ToolStorageDescriptor
import dev.knoir.toolbox.ui.settings.ToolStorageProvider
import dev.knoir.toolbox.ui.tools.AUDIO_RECORDER_PREFS_NAME
import dev.knoir.toolbox.ui.tools.CALENDAR_PREFS_NAME
import dev.knoir.toolbox.ui.tools.CAMERA_PREFS_NAME
import dev.knoir.toolbox.ui.tools.CHORD_BOOK_PREFS_NAME
import dev.knoir.toolbox.ui.tools.CodesEngine
import dev.knoir.toolbox.ui.tools.DiceRollerPreferences
import dev.knoir.toolbox.ui.tools.ELEMENTS_PREFS_NAME
import dev.knoir.toolbox.ui.tools.FILE_CONVERTER_PREFS_NAME
import dev.knoir.toolbox.ui.tools.FileManagerEngine
import dev.knoir.toolbox.ui.tools.FileThumbnailCache
import dev.knoir.toolbox.ui.tools.GALLERY_PREFS_NAME
import dev.knoir.toolbox.ui.tools.GAMEPAD_PREFS_NAME
import dev.knoir.toolbox.ui.tools.GOOD_PREFS_NAME
import dev.knoir.toolbox.ui.tools.GalleryEngine
import dev.knoir.toolbox.ui.tools.GuitarTuningPreset
import dev.knoir.toolbox.ui.tools.MUSIC_PLAYER_PREFS_NAME
import dev.knoir.toolbox.ui.tools.MusicPlayerEngine
import dev.knoir.toolbox.ui.tools.SCREEN_RECORDER_PREFS_NAME
import dev.knoir.toolbox.ui.tools.STARS_PREFS_NAME
import dev.knoir.toolbox.ui.tools.SharedPreferencesGuitarTunerRepository
import dev.knoir.toolbox.ui.tools.SharedPreferencesNotesRepository
import dev.knoir.toolbox.ui.tools.SharedPreferencesPlantScheduleRepository
import dev.knoir.toolbox.ui.tools.SharedPreferencesRecipeBookRepository
import dev.knoir.toolbox.ui.tools.SharedPreferencesTodoListRepository
import dev.knoir.toolbox.ui.tools.StarsEngine
import dev.knoir.toolbox.ui.tools.TERMINAL_PREFERENCES_NAME
import dev.knoir.toolbox.ui.tools.TodoNotificationHelper
import java.io.File
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/**
 * Per-tool storage metadata describing which `SharedPreferences` files, structured backup section,
 * and cache targets belong to a given [Tool].
 */
internal data class ToolStorageSpec(
  val descriptor: ToolStorageDescriptor,
  val prefsNames: List<String> = emptyList(),
  val structuredBackupKey: String? = null,
  val clearSharedFavoriteTuningsOnReset: Boolean = false,
  val relatedToolsOnChange: List<Tool> = listOf(descriptor.tool),
)

private val TOOL_STORAGE_SPECS: Map<Tool, ToolStorageSpec> = mapOf(
  Tool.NOTES to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.NOTES,
      hasDataBackup = true,
      backupFilename = "notes_backup.json",
      backupDescription = "All notes, checklists, labels, and grid layout preferences",
      hasReset = true,
      resetTitle = "Reset Notes?",
      resetButtonLabel = "Reset Notes",
      resetWarning = "Permanently deletes all saved notes, checklists, labels, and resets layout preferences.",
      resetSafeNote = "Export a JSON backup first if you want to keep a copy of your notes.",
    ),
    prefsNames = listOf(SharedPreferencesNotesRepository.PREFS_NAME),
    structuredBackupKey = DATA_BACKUP_KEY_NOTES,
  ),
  Tool.TODO_LIST to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.TODO_LIST,
      hasDataBackup = true,
      backupFilename = "todo_backup.json",
      backupDescription = "Tasks, saved templates, and daily completion history",
      hasReset = true,
      resetTitle = "Reset To Do?",
      resetButtonLabel = "Reset To Do",
      resetWarning = "Permanently deletes all active tasks, saved templates, completed history, and scheduled reminders.",
      resetSafeNote = "Export a JSON backup first if you want to keep your task lists.",
    ),
    prefsNames = listOf(SharedPreferencesTodoListRepository.PREFS_NAME),
    structuredBackupKey = DATA_BACKUP_KEY_TODO_LIST,
  ),
  Tool.CALENDAR to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.CALENDAR,
      hasDataBackup = true,
      backupFilename = "calendar_backup.json",
      backupDescription = "Local Toolbox calendar events and view preferences",
      hasReset = true,
      resetTitle = "Reset Calendar?",
      resetButtonLabel = "Reset Calendar",
      resetWarning = "Deletes local Toolbox calendar events and resets calendar view preferences.",
      resetSafeNote = "Synced Android system calendar accounts will NOT be deleted.",
    ),
    prefsNames = listOf(CALENDAR_PREFS_NAME),
    structuredBackupKey = DATA_BACKUP_KEY_CALENDAR,
  ),
  Tool.RECIPES to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.RECIPES,
      hasDataBackup = true,
      backupFilename = "recipes_backup.json",
      backupDescription = "Saved favorites and custom recipes",
      hasReset = true,
      resetTitle = "Reset Recipes?",
      resetButtonLabel = "Reset Recipes",
      resetWarning = "Deletes your saved favorites and all custom recipes you created.",
      resetSafeNote = "Built-in catalog recipes will remain available.",
    ),
    prefsNames = listOf(SharedPreferencesRecipeBookRepository.PREFS_NAME),
    structuredBackupKey = DATA_BACKUP_KEY_RECIPE_BOOK,
  ),
  Tool.PLANT_SCHEDULE to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.PLANT_SCHEDULE,
      hasDataBackup = true,
      backupFilename = "plants_backup.json",
      backupDescription = "Scheduled plantings and custom plant catalog entries",
      hasReset = true,
      resetTitle = "Reset Plants?",
      resetButtonLabel = "Reset Plants",
      resetWarning = "Deletes your planting schedule and custom plant entries.",
      resetSafeNote = "Built-in plant catalog entries will remain available.",
    ),
    prefsNames = listOf(SharedPreferencesPlantScheduleRepository.PREFS_NAME),
    structuredBackupKey = DATA_BACKUP_KEY_PLANT_SCHEDULE,
  ),
  Tool.DICE_ROLLER to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.DICE_ROLLER,
      hasDataBackup = true,
      backupFilename = "dice_backup.json",
      backupDescription = "Saved dice roll presets and preferences",
      hasReset = true,
      resetTitle = "Reset Dice?",
      resetButtonLabel = "Reset Dice",
      resetWarning = "Deletes all saved custom dice roll presets and restores default settings.",
    ),
    prefsNames = listOf(DiceRollerPreferences.PREFS_NAME),
    structuredBackupKey = DATA_BACKUP_KEY_DICE_ROLLER,
  ),
  Tool.GUITAR_TUNER to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.GUITAR_TUNER,
      hasDataBackup = true,
      backupFilename = "tuner_backup.json",
      backupDescription = "Selected tuning and favorite tunings",
      hasReset = true,
      resetTitle = "Reset Tuner?",
      resetButtonLabel = "Reset Tuner",
      resetWarning = "Resets the selected tuning back to Standard and resets favorite tunings to defaults.",
      resetSafeNote = "Note: Favorite tunings are shared with Chords and will also be reset there.",
    ),
    prefsNames = listOf(SharedPreferencesGuitarTunerRepository.PREFS_NAME),
    structuredBackupKey = DATA_BACKUP_KEY_GUITAR_TUNER,
    clearSharedFavoriteTuningsOnReset = true,
    relatedToolsOnChange = listOf(Tool.GUITAR_TUNER, Tool.CHORD_BOOK),
  ),
  Tool.CHORD_BOOK to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.CHORD_BOOK,
      hasDataBackup = true,
      backupFilename = "chords_backup.json",
      backupDescription = "Custom tunings, saved progressions, and display preferences",
      hasReset = true,
      resetTitle = "Reset Chords?",
      resetButtonLabel = "Reset Chords",
      resetWarning = "Deletes all custom tunings, saved chord progressions, capo/display preferences, and resets favorite tunings to defaults.",
      resetSafeNote = "Note: Favorite tunings are shared with Tuner and will also be reset there.",
    ),
    prefsNames = listOf(CHORD_BOOK_PREFS_NAME),
    structuredBackupKey = DATA_BACKUP_KEY_CHORD_BOOK,
    clearSharedFavoriteTuningsOnReset = true,
    relatedToolsOnChange = listOf(Tool.CHORD_BOOK, Tool.GUITAR_TUNER),
  ),
  Tool.MUSIC to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.MUSIC,
      hasCache = true,
      cacheDescription = "Artwork thumbnails, lyrics cache & library index",
      hasDataBackup = true,
      backupFilename = "music_backup.json",
      backupDescription = "Playlists, favorites, play stats, and playback preferences",
      hasReset = true,
      resetTitle = "Reset Music?",
      resetButtonLabel = "Reset Music",
      resetWarning = "Clears playlists, favorites, play stats, playback preferences, and Music caches.",
      resetSafeNote = "Your audio files on device storage will NOT be deleted.",
    ),
    prefsNames = listOf(MUSIC_PLAYER_PREFS_NAME),
  ),
  Tool.CODES to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.CODES,
      hasDataBackup = true,
      backupFilename = "codes_backup.json",
      backupDescription = "Saved QR codes and barcodes",
      hasReset = true,
      resetTitle = "Reset Codes?",
      resetButtonLabel = "Reset Codes",
      resetWarning = "Deletes all saved QR codes, barcodes, and favorites.",
    ),
    prefsNames = listOf(CodesEngine.PREFS_NAME),
  ),
  Tool.TERMINAL to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.TERMINAL,
      hasDataBackup = true,
      backupFilename = "terminal_backup.json",
      backupDescription = "Custom commands, font size, and Terminal preferences",
      hasReset = true,
      resetTitle = "Reset Terminal?",
      resetButtonLabel = "Reset Terminal",
      resetWarning = "Clears saved custom commands, resets font size, and restores default Terminal settings.",
    ),
    prefsNames = listOf(TERMINAL_PREFERENCES_NAME),
  ),
  Tool.BLUETOOTH_GAMEPAD to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.BLUETOOTH_GAMEPAD,
      hasDataBackup = true,
      backupFilename = "gamepad_backup.json",
      backupDescription = "Gamepad layout and controller preferences",
      hasReset = true,
      resetTitle = "Reset Gamepad?",
      resetButtonLabel = "Reset Gamepad",
      resetWarning = "Restores default Bluetooth Gamepad button layouts and preferences.",
    ),
    prefsNames = listOf(GAMEPAD_PREFS_NAME),
  ),
  Tool.GOOD to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.GOOD,
      hasDataBackup = true,
      backupFilename = "good_backup.json",
      backupDescription = "Saved Good tool history and preferences",
      hasReset = true,
      resetTitle = "Reset Good?",
      resetButtonLabel = "Reset Good",
      resetWarning = "Clears Good tool preferences and saved history.",
    ),
    prefsNames = listOf(GOOD_PREFS_NAME),
  ),
  Tool.STARS to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.STARS,
      hasDataBackup = true,
      backupFilename = "stars_backup.json",
      backupDescription = "Star sign preferences and saved settings",
      hasReset = true,
      resetTitle = "Reset Stars?",
      resetButtonLabel = "Reset Stars",
      resetWarning = "Restores Stars preferences and date/sign selections back to defaults.",
    ),
    prefsNames = listOf(STARS_PREFS_NAME),
  ),
  Tool.GALLERY to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.GALLERY,
      hasCache = true,
      cacheDescription = "Thumbnail disk cache & smart search index",
      hasReset = true,
      resetTitle = "Reset Gallery?",
      resetButtonLabel = "Reset Gallery",
      resetWarning = "Resets view mode, grid column count, sort order, and clears Gallery thumbnail and index caches.",
      resetSafeNote = "Your photos and videos on device storage will NOT be deleted.",
    ),
    prefsNames = listOf(GALLERY_PREFS_NAME),
  ),
  Tool.FILES to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.FILES,
      hasCache = true,
      cacheDescription = "File thumbnail disk cache",
      hasReset = true,
      resetTitle = "Reset Files?",
      resetButtonLabel = "Reset Files",
      resetWarning = "Resets view mode, columns, sort order, hidden-files toggle, and clears the thumbnail cache.",
      resetSafeNote = "Your files and folders on device storage will NOT be deleted.",
    ),
    prefsNames = listOf(FileManagerEngine.FILES_PREFS_NAME),
  ),
  Tool.CAMERA to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.CAMERA,
      hasReset = true,
      resetTitle = "Reset Camera?",
      resetButtonLabel = "Reset Camera",
      resetWarning = "Restores photo format, grid overlay, timer, and capture settings back to defaults.",
      resetSafeNote = "Captured photos and videos will NOT be deleted.",
    ),
    prefsNames = listOf(CAMERA_PREFS_NAME),
  ),
  Tool.AUDIO_RECORDER to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.AUDIO_RECORDER,
      hasReset = true,
      resetTitle = "Reset Record?",
      resetButtonLabel = "Reset Record",
      resetWarning = "Restores audio format, sample rate, and recording preferences back to defaults.",
      resetSafeNote = "Your saved audio recordings will NOT be deleted.",
    ),
    prefsNames = listOf(AUDIO_RECORDER_PREFS_NAME),
  ),
  Tool.SCREEN_RECORDER to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.SCREEN_RECORDER,
      hasReset = true,
      resetTitle = "Reset Screen Recorder?",
      resetButtonLabel = "Reset Screen Recorder",
      resetWarning = "Restores resolution, bitrate, audio source, and Screen Recorder preferences back to defaults.",
      resetSafeNote = "Your saved screen recordings will NOT be deleted.",
    ),
    prefsNames = listOf(SCREEN_RECORDER_PREFS_NAME),
  ),
  Tool.ELEMENTS to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.ELEMENTS,
      hasReset = true,
      resetTitle = "Reset Elements?",
      resetButtonLabel = "Reset Elements",
      resetWarning = "Restores temperature unit and Periodic Table display preferences back to defaults.",
    ),
    prefsNames = listOf(ELEMENTS_PREFS_NAME),
  ),
  Tool.FILE_CONVERTER to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.FILE_CONVERTER,
      hasCache = true,
      cacheDescription = "Temporary conversion staging & export files",
      hasReset = true,
      resetTitle = "Reset Convert?",
      resetButtonLabel = "Reset Convert",
      resetWarning = "Resets File Converter preferences and deletes temporary conversion cache files.",
      resetSafeNote = "Your original and saved files outside temporary cache will NOT be deleted.",
    ),
    prefsNames = listOf(FILE_CONVERTER_PREFS_NAME),
  ),
  Tool.ARCHIVE to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.ARCHIVE,
      hasCache = true,
      cacheDescription = "Temporary extracted archive previews",
    ),
  ),
  Tool.IMAGE to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.IMAGE,
      hasCache = true,
      cacheDescription = "Temporary opened image viewer copies",
    ),
  ),
  Tool.IMAGE_EDITOR to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.IMAGE_EDITOR,
      hasCache = true,
      cacheDescription = "Temporary image save staging files",
    ),
  ),
  Tool.AUDIO_EDITOR to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.AUDIO_EDITOR,
      hasCache = true,
      cacheDescription = "Temporary audio export staging files",
    ),
  ),
  Tool.PDF_VIEWER to ToolStorageSpec(
    descriptor = ToolStorageDescriptor(
      tool = Tool.PDF_VIEWER,
      hasCache = true,
      cacheDescription = "Temporary annotated PDF export cache",
    ),
  ),
)

/**
 * Returns the [ToolStorageDescriptor] for [tool], or `null` for stateless tools with no
 * persisted cache, backupable data, or resettable preferences.
 */
fun getToolStorageDescriptor(tool: Tool): ToolStorageDescriptor? =
  TOOL_STORAGE_SPECS[tool]?.descriptor

/**
 * Formats a byte size cleanly for inline cache displays (e.g. `"0 B"`, `"412 KB"`, `"18.4 MB"`).
 */
fun formatToolCacheSize(bytes: Long): String {
  val safe = bytes.coerceAtLeast(0L)
  return when {
    safe < 1024L -> "$safe B"
    safe < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", safe / 1024.0)
    safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
    else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
  }
}

internal fun resolveToolCacheTargets(
  tool: Tool,
  cacheDir: File?,
  filesDir: File?,
): List<File> {
  val targets = mutableListOf<File>()
  when (tool) {
    Tool.MUSIC -> {
      cacheDir?.let { dir ->
        targets.add(File(dir, "music_player_artwork_cache"))
        targets.add(File(dir, "music_player_lyrics_cache"))
        targets.add(File(dir, "music_player_samples"))
        targets.add(File(dir, MusicPlayerEngine.MUSIC_INDEX_CACHE_FILE_NAME))
      }
      filesDir?.let { dir ->
        targets.add(File(dir, MusicPlayerEngine.MUSIC_INDEX_CACHE_FILE_NAME))
      }
    }
    Tool.GALLERY -> {
      cacheDir?.let { dir ->
        targets.add(File(dir, "gallery_thumbs"))
      }
      filesDir?.let { dir ->
        targets.add(File(dir, GalleryEngine.GALLERY_INDEX_CACHE_FILE_NAME))
      }
    }
    Tool.FILES -> {
      cacheDir?.let { dir ->
        targets.add(File(dir, FileThumbnailCache.DISK_CACHE_DIR_NAME))
      }
    }
    Tool.FILE_CONVERTER -> {
      cacheDir?.let { dir ->
        targets.add(File(dir, "converter_imports"))
        targets.add(File(dir, "converter_exports"))
        targets.add(File(dir, "converter_staging"))
        dir.listFiles { f ->
          f.isFile && f.name.startsWith("whisper_16k_") && f.name.endsWith(".wav")
        }?.forEach { targets.add(it) }
      }
    }
    Tool.ARCHIVE -> {
      cacheDir?.let { dir ->
        targets.add(File(dir, "archive_preview"))
      }
    }
    Tool.IMAGE -> {
      cacheDir?.let { dir ->
        targets.add(File(dir, "image_viewer_opened"))
      }
    }
    Tool.IMAGE_EDITOR -> {
      cacheDir?.listFiles { f ->
        f.isFile && f.name.startsWith("toolbox_img_save_") && f.name.endsWith(".png")
      }?.forEach { targets.add(it) }
    }
    Tool.AUDIO_EDITOR -> {
      cacheDir?.listFiles { f ->
        f.isFile && f.name.startsWith("audio_editor_export_") && f.name.endsWith(".wav")
      }?.forEach { targets.add(it) }
    }
    Tool.PDF_VIEWER -> {
      cacheDir?.listFiles { f ->
        f.isFile && f.name.startsWith("annotated_") && f.name.endsWith(".pdf")
      }?.forEach { targets.add(it) }
    }
    else -> Unit
  }
  return targets
}

private fun measureFileOrDirBytes(file: File): Long {
  if (!file.exists()) return 0L
  if (file.isFile) return file.length().coerceAtLeast(0L)
  var total = 0L
  file.listFiles()?.forEach { child ->
    total += measureFileOrDirBytes(child)
  }
  return total
}

private fun deleteCacheTarget(target: File): Long {
  if (!target.exists()) return 0L
  if (target.isFile) {
    val size = target.length().coerceAtLeast(0L)
    return if (runCatching { target.delete() }.getOrDefault(false)) size else 0L
  }
  var freed = 0L
  target.listFiles()?.forEach { child ->
    freed += deleteCacheTarget(child)
    if (child.isDirectory) {
      runCatching { child.delete() }
    }
  }
  return freed
}

/**
 * Computes the total on-disk cache size in bytes for [tool].
 */
fun measureToolCacheBytes(
  tool: Tool,
  cacheDir: File?,
  filesDir: File?,
): Long {
  val descriptor = getToolStorageDescriptor(tool) ?: return 0L
  if (!descriptor.hasCache) return 0L
  return resolveToolCacheTargets(tool, cacheDir, filesDir)
    .distinctBy { it.absolutePath }
    .sumOf { measureFileOrDirBytes(it) }
}

fun measureToolCacheBytes(tool: Tool, context: Context): Long {
  val appCtx = context.applicationContext ?: context
  return measureToolCacheBytes(tool, appCtx.cacheDir, appCtx.filesDir)
}

/**
 * Clears in-memory and on-disk caches for [tool], returning the number of disk bytes freed.
 */
fun clearToolCache(
  tool: Tool,
  cacheDir: File?,
  filesDir: File?,
): Long {
  val descriptor = getToolStorageDescriptor(tool) ?: return 0L
  if (!descriptor.hasCache) return 0L

  val targets = resolveToolCacheTargets(tool, cacheDir, filesDir)
    .distinctBy { it.absolutePath }
  var freed = targets.sumOf { deleteCacheTarget(it) }

  when (tool) {
    Tool.MUSIC -> {
      runCatching { MusicPlayerEngine.clearArtworkCache() }
      runCatching { MusicPlayerEngine.clearTrackMetadataCache() }
    }
    Tool.GALLERY -> {
      runCatching { GalleryEngine.clearThumbnailCache() }
      runCatching { GalleryEngine.clearPhotoIndexCache() }
    }
    Tool.FILES -> {
      runCatching { FileThumbnailCache.clearCaches(clearDisk = true) }
    }
    else -> Unit
  }

  return freed.coerceAtLeast(0L)
}

fun clearToolCache(tool: Tool, context: Context): Long {
  val appCtx = context.applicationContext ?: context
  return clearToolCache(tool, appCtx.cacheDir, appCtx.filesDir)
}

/**
 * Exports a single [tool]'s persisted data into a cross-compatible `toolbox_tool_data_v1` JSON
 * string that can be restored either from [tool]'s own Settings or from the global Backup & Restore
 * screen. Returns `null` if [tool] does not support data backup.
 */
fun exportToolDataToJson(
  tool: Tool,
  repositories: ToolboxDataRepositories,
): String? {
  val spec = TOOL_STORAGE_SPECS[tool] ?: return null
  if (!spec.descriptor.hasDataBackup) return null

  if (tool == Tool.MUSIC) {
    MusicPlayerEngine.activeSessionState?.flushPlayStats()
  }

  val root = JSONObject()
  root.put("format", TOOL_DATA_BACKUP_FORMAT)
  root.put("tool", tool.name)

  when (tool) {
    Tool.NOTES -> repositories.notesRepository?.let { notesRepo ->
      val notesObj = JSONObject()
      val notesArr = JSONArray()
      notesRepo.loadNotes().forEach { notesArr.put(it.toJson()) }
      notesObj.put("notes", notesArr)
      val labelsArr = JSONArray()
      notesRepo.loadLabels().forEach { labelsArr.put(it) }
      notesObj.put("labels", labelsArr)
      notesObj.put("is_grid_view", notesRepo.isGridView())
      notesObj.put("grid_columns_per_row", notesRepo.getGridColumnsPerRow())
      root.put(DATA_BACKUP_KEY_NOTES, notesObj)
    }
    Tool.TODO_LIST -> repositories.todoListRepository?.let { todoRepo ->
      val dateKey = repositories.currentTodoDate
      val todoObj = JSONObject()
      val tasksArr = JSONArray()
      todoRepo.loadTasks().forEach { tasksArr.put(it.toJson()) }
      todoObj.put("tasks", tasksArr)
      val savedArr = JSONArray()
      todoRepo.loadSavedTasks().forEach { savedArr.put(it.toJson()) }
      todoObj.put("saved_tasks", savedArr)
      val completedArr = JSONArray()
      todoRepo.loadCompletedTasks(dateKey).forEach { completedArr.put(it.toJson()) }
      todoObj.put("completed_tasks", completedArr)
      todoObj.put("completed_today_count", todoRepo.getCompletedTodayCount(dateKey))
      todoObj.put("completed_today_date", dateKey)
      root.put(DATA_BACKUP_KEY_TODO_LIST, todoObj)
    }
    Tool.RECIPES -> repositories.recipeBookRepository?.let { recipeRepo ->
      val recipeObj = JSONObject()
      val savedArr = JSONArray()
      recipeRepo.getSavedRecipes().forEach { savedArr.put(it.toJson()) }
      recipeObj.put("saved_recipes", savedArr)
      val customArr = JSONArray()
      recipeRepo.getCustomCatalogRecipes().forEach { customArr.put(it.toJson()) }
      recipeObj.put("custom_recipes", customArr)
      root.put(DATA_BACKUP_KEY_RECIPE_BOOK, recipeObj)
    }
    Tool.PLANT_SCHEDULE -> repositories.plantScheduleRepository?.let { plantRepo ->
      val plantObj = JSONObject()
      val scheduledArr = JSONArray()
      plantRepo.loadScheduledPlants().forEach { scheduledArr.put(it.toJson()) }
      plantObj.put("scheduled_plants", scheduledArr)
      val customArr = JSONArray()
      plantRepo.loadCustomPlants().forEach { customArr.put(it.toJson()) }
      plantObj.put("custom_plants", customArr)
      root.put(DATA_BACKUP_KEY_PLANT_SCHEDULE, plantObj)
    }
    Tool.DICE_ROLLER -> repositories.diceRollerPreferences?.let { dicePrefs ->
      val diceObj = JSONObject()
      val rollsArr = JSONArray()
      dicePrefs.loadSavedRolls().forEach { rollsArr.put(it.toJson()) }
      diceObj.put("saved_rolls", rollsArr)
      root.put(DATA_BACKUP_KEY_DICE_ROLLER, diceObj)
    }
    Tool.CHORD_BOOK -> repositories.chordBookPreferences?.let { chordPrefs ->
      val chordObj = JSONObject()
      val tuningsArr = JSONArray()
      chordPrefs.loadCustomTunings().forEach { tuningsArr.put(it.toJson()) }
      chordObj.put("custom_tunings", tuningsArr)
      val progressionsArr = JSONArray()
      chordPrefs.loadProgressions().forEach { progressionsArr.put(it.toJson()) }
      chordObj.put("progressions", progressionsArr)
      chordObj.put("selected_tuning_id", chordPrefs.getSelectedTuningId())
      chordObj.put("capo_fret", chordPrefs.getCapoFret())
      chordObj.put("enharmonic_preference", chordPrefs.getEnharmonicPreference().name)
      chordObj.put("dot_label_mode", chordPrefs.getDotLabelMode().name)
      root.put(DATA_BACKUP_KEY_CHORD_BOOK, chordObj)
    }
    Tool.GUITAR_TUNER -> repositories.guitarTunerRepository?.let { tunerRepo ->
      val tunerObj = JSONObject()
      val favArr = JSONArray()
      tunerRepo.loadFavoriteTuningIds().sorted().forEach { favArr.put(it) }
      tunerObj.put("favorite_tuning_ids", favArr)
      tunerObj.put("selected_tuning", tunerRepo.loadSelectedPreset().name)
      root.put(DATA_BACKUP_KEY_GUITAR_TUNER, tunerObj)
    }
    Tool.CALENDAR -> repositories.calendarRepository?.let { calRepo ->
      val calObj = JSONObject()
      val eventsArr = JSONArray()
      calRepo.loadEvents().forEach { eventsArr.put(it.toJson()) }
      calObj.put("events", eventsArr)
      calObj.put("view_mode", calRepo.getViewMode().name)
      root.put(DATA_BACKUP_KEY_CALENDAR, calObj)
    }
    else -> Unit
  }

  repositories.sharedPreferencesProvider?.let { provider ->
    val prefsObj = JSONObject()
    spec.prefsNames.forEach { prefName ->
      val prefs = provider(prefName)
      if (prefs != null) {
        prefsObj.put(prefName, exportSharedPreferencesToJsonObject(prefs))
      }
    }
    if (prefsObj.length() > 0) {
      root.put(DATA_BACKUP_KEY_SHARED_PREFERENCES, prefsObj)
    }
  }

  return root.toString(2)
}

fun exportToolDataToJson(tool: Tool, context: Context): String? =
  exportToolDataToJson(tool, ToolboxDataRepositories.fromContext(context))

/**
 * Imports [tool]'s data slice from [jsonString], supporting both:
 * 1. A matching single-tool backup (`format == "toolbox_tool_data_v1"` and `tool == tool.name`), and
 * 2. A full-app backup (`format == "toolbox_data_v1"`), selectively extracting and restoring only
 *    [tool]'s section while leaving all other tools untouched.
 */
fun importToolDataFromJson(
  tool: Tool,
  jsonString: String,
  repositories: ToolboxDataRepositories,
): ToolDataImportResult {
  val spec = TOOL_STORAGE_SPECS[tool] ?: return ToolDataImportResult.Invalid
  if (!spec.descriptor.hasDataBackup) return ToolDataImportResult.Invalid
  val trimmed = jsonString.trim()
  if (trimmed.isEmpty()) return ToolDataImportResult.Invalid

  return try {
    val json = JSONObject(trimmed)
    val format = json.optString("format", "")
    val declaredTool = json.optString("tool", "").trim()

    val source: ToolDataImportSource = when {
      format == TOOL_DATA_BACKUP_FORMAT -> {
        if (declaredTool.isNotEmpty() && declaredTool != tool.name) {
          return ToolDataImportResult.MissingToolSection
        }
        ToolDataImportSource.SINGLE_TOOL_BACKUP
      }
      format == DATA_BACKUP_FORMAT -> ToolDataImportSource.FULL_APP_BACKUP
      else -> {
        val hasStructured = spec.structuredBackupKey != null && json.has(spec.structuredBackupKey)
        val hasPrefs = json.optJSONObject(DATA_BACKUP_KEY_SHARED_PREFERENCES)?.let { allPrefs ->
          spec.prefsNames.any { allPrefs.has(it) }
        } == true
        if (!hasStructured && !hasPrefs) return ToolDataImportResult.Invalid
        if (declaredTool == tool.name) {
          ToolDataImportSource.SINGLE_TOOL_BACKUP
        } else {
          ToolDataImportSource.FULL_APP_BACKUP
        }
      }
    }

    val structuredKey = spec.structuredBackupKey
    val hasStructuredSection = structuredKey != null && json.has(structuredKey)
    val allPrefsObj = json.optJSONObject(DATA_BACKUP_KEY_SHARED_PREFERENCES)
    val matchingPrefNames = if (allPrefsObj != null) {
      spec.prefsNames.filter { allPrefsObj.has(it) }
    } else {
      emptyList()
    }

    if (!hasStructuredSection && matchingPrefNames.isEmpty()) {
      return ToolDataImportResult.MissingToolSection
    }

    // Build a scoped JSON payload containing ONLY this tool's slice so no other tool is touched.
    val scopedJson = JSONObject()
    scopedJson.put("format", TOOL_DATA_BACKUP_FORMAT)
    scopedJson.put("tool", tool.name)
    if (hasStructuredSection) {
      scopedJson.put(structuredKey, json.get(structuredKey))
    }
    if (matchingPrefNames.isNotEmpty() && allPrefsObj != null) {
      val scopedPrefs = JSONObject()
      matchingPrefNames.forEach { prefName ->
        allPrefsObj.optJSONObject(prefName)?.let { scopedPrefs.put(prefName, it) }
      }
      scopedJson.put(DATA_BACKUP_KEY_SHARED_PREFERENCES, scopedPrefs)
    }

    // Filter repositories to ONLY this tool's repository and prefs so importDataFromJson is strictly isolated.
    val allowedPrefs = spec.prefsNames.toSet()
    val scopedRepositories = ToolboxDataRepositories(
      notesRepository = if (tool == Tool.NOTES) repositories.notesRepository else null,
      todoListRepository = if (tool == Tool.TODO_LIST) repositories.todoListRepository else null,
      recipeBookRepository = if (tool == Tool.RECIPES) repositories.recipeBookRepository else null,
      plantScheduleRepository = if (tool == Tool.PLANT_SCHEDULE) repositories.plantScheduleRepository else null,
      diceRollerPreferences = if (tool == Tool.DICE_ROLLER) repositories.diceRollerPreferences else null,
      chordBookPreferences = if (tool == Tool.CHORD_BOOK) repositories.chordBookPreferences else null,
      guitarTunerRepository = if (tool == Tool.GUITAR_TUNER) repositories.guitarTunerRepository else null,
      calendarRepository = if (tool == Tool.CALENDAR) repositories.calendarRepository else null,
      currentTodoDate = repositories.currentTodoDate,
      sharedPreferencesProvider = repositories.sharedPreferencesProvider?.let { provider ->
        { prefName -> if (prefName in allowedPrefs) provider(prefName) else null }
      },
      context = repositories.context,
    )

    val ok = importDataFromJson(scopedJson.toString(), scopedRepositories)
    if (ok) ToolDataImportResult.Success(source) else ToolDataImportResult.Invalid
  } catch (_: Exception) {
    ToolDataImportResult.Invalid
  }
}

fun importToolDataFromJson(
  tool: Tool,
  jsonString: String,
  context: Context,
): ToolDataImportResult =
  importToolDataFromJson(tool, jsonString, ToolboxDataRepositories.fromContext(context))

/**
 * Resets a single [tool]'s persisted data, preferences, and (when applicable) caches back to
 * defaults, refreshing active sessions, alarms, and Home Screen widgets.
 */
fun resetToolData(
  tool: Tool,
  repositories: ToolboxDataRepositories,
  cacheDir: File? = repositories.context?.cacheDir,
  filesDir: File? = repositories.context?.filesDir,
): Boolean {
  val spec = TOOL_STORAGE_SPECS[tool] ?: return false
  if (!spec.descriptor.hasReset) return false

  // 1. Clear raw SharedPreferences owned by this tool
  repositories.sharedPreferencesProvider?.let { provider ->
    spec.prefsNames.forEach { prefName ->
      provider(prefName)?.edit()?.clear()?.apply()
    }
    if (spec.clearSharedFavoriteTuningsOnReset) {
      provider(SharedPreferencesGuitarTunerRepository.PREFS_NAME)
        ?.edit()
        ?.remove(SharedPreferencesGuitarTunerRepository.KEY_FAVORITE_TUNINGS)
        ?.apply()
    }
  }

  // 2. Reset in-memory / structured repositories (supports both SharedPreferences and InMemory repos)
  when (tool) {
    Tool.NOTES -> repositories.notesRepository?.let { repo ->
      repo.saveNotes(emptyList())
      repo.saveLabels(emptyList())
      repo.setGridView(true)
      repo.setGridColumnsPerRow(dev.knoir.toolbox.ui.tools.DEFAULT_NOTES_GRID_COLUMNS)
    }
    Tool.TODO_LIST -> repositories.todoListRepository?.let { repo ->
      repo.saveTasks(emptyList())
      repo.saveSavedTasks(emptyList())
      repo.saveCompletedTasks(emptyList(), repositories.currentTodoDate)
      repo.setCompletedTodayCount(0, repositories.currentTodoDate)
    }
    Tool.RECIPES -> repositories.recipeBookRepository?.let { repo ->
      repo.saveSavedRecipes(emptyList())
      repo.saveCustomCatalogRecipes(emptyList())
    }
    Tool.PLANT_SCHEDULE -> repositories.plantScheduleRepository?.let { repo ->
      repo.saveScheduledPlants(emptyList())
      repo.saveCustomPlants(emptyList())
    }
    Tool.DICE_ROLLER -> repositories.diceRollerPreferences?.let { prefs ->
      prefs.saveSavedRolls(emptyList())
    }
    Tool.CHORD_BOOK -> {
      repositories.chordBookPreferences?.let { prefs ->
        prefs.saveCustomTunings(emptyList())
        prefs.saveProgressions(emptyList())
        prefs.setSelectedTuningId(dev.knoir.toolbox.ui.tools.ChordBookEngine.BUILT_IN_TUNINGS.first().id)
        prefs.setCapoFret(0)
        prefs.setEnharmonicPreference(dev.knoir.toolbox.ui.tools.EnharmonicPreference.AUTO)
        prefs.setDotLabelMode(dev.knoir.toolbox.ui.tools.DotLabelMode.INTERVALS)
      }
      repositories.guitarTunerRepository?.saveFavoriteTuningIds(
        SharedPreferencesGuitarTunerRepository.DEFAULT_FAVORITE_KEYS,
      )
    }
    Tool.GUITAR_TUNER -> {
      repositories.guitarTunerRepository?.let { repo ->
        repo.saveSelectedPreset(GuitarTuningPreset.STANDARD)
        repo.saveFavoriteTuningIds(SharedPreferencesGuitarTunerRepository.DEFAULT_FAVORITE_KEYS)
      }
    }
    Tool.CALENDAR -> repositories.calendarRepository?.let { repo ->
      repo.saveEvents(emptyList())
      repo.setViewMode(dev.knoir.toolbox.ui.tools.CalendarViewMode.SCHEDULE)
    }
    else -> Unit
  }

  // 3. Clear tool disk & memory caches if this tool also owns caches
  if (spec.descriptor.hasCache) {
    clearToolCache(tool, cacheDir, filesDir)
  }

  // 4. Sync alarms, active sessions, and widgets
  val ctx = repositories.context
  if (ctx != null) {
    if (tool == Tool.TODO_LIST) {
      runCatching { TodoNotificationHelper.syncTaskAlarms(ctx, emptyList()) }
    }
    if (tool == Tool.STARS) {
      runCatching { StarsEngine.resolveCurrentSign(context = ctx) }
    }
    runCatching { NavigationPreferencesBridge.refreshAllWidgets(ctx) }
  }
  if (tool == Tool.MUSIC) {
    runCatching { MusicPlayerEngine.activeSessionState?.reloadPersistedDataFromPrefs() }
  }

  return true
}

fun resetToolData(tool: Tool, context: Context): Boolean {
  val appCtx = context.applicationContext ?: context
  return resetToolData(
    tool = tool,
    repositories = ToolboxDataRepositories.fromContext(appCtx),
    cacheDir = appCtx.cacheDir,
    filesDir = appCtx.filesDir,
  )
}

/**
 * Returns the list of tools whose live UI should refresh when [tool]'s persisted data changes
 * (e.g., resetting Tuner or Chords refreshes both because they share favorite tunings).
 */
fun getRelatedToolsAffectedByChange(tool: Tool): List<Tool> =
  TOOL_STORAGE_SPECS[tool]?.relatedToolsOnChange ?: listOf(tool)

/**
 * Creates a full-Toolbox [ToolStorageProvider] wired into [dev.knoir.toolbox.ui.settings.AppSettingsConfig].
 */
fun createToolboxToolStorageProvider(): ToolStorageProvider = ToolStorageProvider(
  descriptorFor = { tool -> getToolStorageDescriptor(tool) },
  measureCacheBytes = { tool, context -> measureToolCacheBytes(tool, context) },
  clearCache = { tool, context -> clearToolCache(tool, context) },
  exportToolData = { tool, context -> exportToolDataToJson(tool, context) },
  importToolData = { tool, json, context -> importToolDataFromJson(tool, json, context) },
  resetToolData = { tool, context -> resetToolData(tool, context) },
  relatedToolsAffectedByChange = { tool -> getRelatedToolsAffectedByChange(tool) },
)
