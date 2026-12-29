package dev.knoir.toolbox.ui.tools

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.MediaMetadata
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.KeyEvent
import android.widget.Toast
import java.util.concurrent.ConcurrentHashMap
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import dev.knoir.toolbox.MainActivity
import dev.knoir.toolbox.R
import dev.knoir.toolbox.ui.main.EXTRA_EXPAND_MUSIC_PLAYER
import dev.knoir.toolbox.ui.main.EXTRA_STANDALONE_TOOL
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.resolveStandaloneDocumentUri
import dev.knoir.toolbox.ui.main.resolveToolShortcutAliasClassName
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.lang.ref.WeakReference
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.coroutines.CoroutineContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent playback session and state holder for the Music Player tool.
 *
 * Continues playing audio, advancing the playback queue, tracking listening statistics, and
 * counting down the sleep timer in the background when the user switches to another tool.
 * Heavy play-stats sorting, playlist rebuilding, and Home mix generation are delegated to
 * background coroutines so foreground interactions (such as starring a song) remain instantaneous.
 */
class MusicPlaybackSession(
  context: Context? = null,
  initialDirectory: File? = null,
  initialTracks: List<MusicTrack>? = null,
  initialTab: MusicLibraryTab? = null,
  initialViewMode: MusicViewMode? = null,
  initialPlayerExpanded: Boolean = false,
  initialQueueExpanded: Boolean = false,
  initialGrantedFolderPaths: Set<String>? = null,
  val isInspection: Boolean = false,
  coroutineContext: CoroutineContext = defaultPlaybackDispatcher(),
  private val backgroundCoroutineContext: CoroutineContext = defaultBackgroundDispatcher(coroutineContext),
  private val ioCoroutineContext: CoroutineContext = defaultIoDispatcher(coroutineContext),
) {
  private val appContext: Context? = context?.applicationContext ?: context
  private val cacheDir: File? = if (isInspection) null else appContext?.cacheDir
  private val prefs: SharedPreferences? = if (isInspection || appContext == null) {
    null
  } else {
    appContext.getSharedPreferences(MUSIC_PLAYER_PREFS_NAME, Context.MODE_PRIVATE)
  }

  private val scope = CoroutineScope(SupervisorJob() + coroutineContext)
  private var mediaPlayer: MediaPlayer? = null
  internal var preparedTrackId: String? = null
  internal var activePlayInstanceId: Long = 0L
  private var progressJob: Job? = null
  private var sleepTimerJob: Job? = null
  private var libraryLoadJob: Job? = null
  private var lyricsIndexJob: Job? = null
  private val lyricsGenerationJobs = ConcurrentHashMap<String, Job>()
  private var paletteLoadJob: Job? = null
  private var mediaArtworkLoadJob: Job? = null
  internal var favoritesRecalcJob: Job? = null
  internal var statsAndSortRecalcJob: Job? = null
  internal var libraryRebuildJob: Job? = null
  internal var prefsPersistJob: Job? = null
  internal var playStatsPersistJob: Job? = null
  internal var mediaControlSyncJob: Job? = null

  private val audioManager: AudioManager? = if (isInspection || appContext == null) {
    null
  } else {
    try {
      appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    } catch (_: Throwable) {
      null
    }
  }
  private var mediaSession: MediaSession? = null
  private var lastSyncedMediaMetadataTrackId: String? = null
  private var lastSyncedMediaMetadataDurationMs: Long = -1L
  private var lastSyncedMediaArtworkBitmap: Bitmap? = null
  private var lastNotifiedTrackId: String? = null
  private var lastNotifiedIsPlaying: Boolean? = null
  private var lastNotifiedShuffleIconRes: Int = 0
  private var lastNotifiedRepeatIconRes: Int = 0
  private var lastNotifiedFavoriteIconRes: Int = 0
  private var lastNotifiedArtworkBitmap: Bitmap? = null
  private var lastNotifiedColorRgb: Int = 0
  private var audioDisconnectReceiver: BroadcastReceiver? = null
  private var mediaControlReceiver: BroadcastReceiver? = null
  private var audioDeviceCallback: AudioDeviceCallback? = null
  private var audioFocusRequest: Any? = null
  private var pausedForTransientFocusLoss: Boolean = false

  /**
   * Whether this session currently holds Android system audio focus (`AUDIOFOCUS_GAIN`).
   * Retained while playback is paused so Toolbox Music Player remains the active Android system
   * media player until another app requests audio focus from the system (or the queue is cleared
   * or released).
   */
  var hasSystemAudioFocus by mutableStateOf(false)
    internal set

  /**
   * Whether this built-in Music Player session is currently the active Android system media player
   * (either actively playing a track, or paused while retaining audio focus and an active
   * [MediaSession] until another app requests focus).
   */
  val isActiveSystemMediaPlayer: Boolean
    get() = !isReleased && currentTrack != null && (isPlaying || hasSystemAudioFocus)

  private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
    handleAudioFocusChange(focusChange)
  }

  /**
   * Processes Android system [AudioManager] audio focus transitions, relinquishing audio focus and
   * active system media ownership when another app requests permanent focus (`AUDIOFOCUS_LOSS`),
   * while keeping system media ownership across transient interruptions (`AUDIOFOCUS_LOSS_TRANSIENT`
   * and `AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK`).
   */
  internal fun handleAudioFocusChange(focusChange: Int) {
    if (isReleased) return
    when (focusChange) {
      AudioManager.AUDIOFOCUS_LOSS -> {
        pausedForTransientFocusLoss = false
        abandonSystemAudioFocus()
        try {
          mediaPlayer?.setVolume(1.0f, 1.0f)
        } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
        if (isPlaying) {
          applyPlayingState(false)
        } else {
          syncSystemMediaControls(forceMetadataUpdate = false)
          MusicPlayerEngine.refreshAllWidgetsForMediaStateChange(appContext)
        }
        appContext?.let { ctx ->
          MusicPlayerEngine.syncExternalSystemMediaSessions(ctx)
        }
      }
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
        if (isPlaying) {
          pausedForTransientFocusLoss = true
          applyPlayingState(false)
        }
      }
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
        try {
          mediaPlayer?.setVolume(0.25f, 0.25f)
        } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
      }
      AudioManager.AUDIOFOCUS_GAIN -> {
        hasSystemAudioFocus = currentTrack != null
        try {
          mediaPlayer?.setVolume(1.0f, 1.0f)
        } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
        if (pausedForTransientFocusLoss) {
          pausedForTransientFocusLoss = false
          if (currentTrack != null && !isPlaying) {
            applyPlayingState(true)
          }
        } else if (currentTrack != null) {
          syncSystemMediaControls(forceMetadataUpdate = false)
          MusicPlayerEngine.refreshAllWidgetsForMediaStateChange(appContext)
        }
      }
    }
  }

  internal fun yieldSystemAudioFocusToExternalPlayer() {
    if (!hasSystemAudioFocus && !pausedForTransientFocusLoss) return
    abandonSystemAudioFocus()
    if (!isReleased) {
      syncSystemMediaControls(forceMetadataUpdate = false)
    }
  }

  var bluetoothDisconnectPauseCount: Int = 0
    private set

  var systemMediaControlState: SystemMediaControlState = SystemMediaControlState()
    private set

  var isReleased: Boolean = false
    private set

  /**
   * Indicates whether a background playlist / play-statistics recalculation task is currently running.
   */
  var isRecalculatingInBackground by mutableStateOf(false)
    internal set

  /**
   * Count of completed background favorite/stats/playlist recalculation tasks.
   */
  var backgroundRecalculationCount by mutableIntStateOf(0)
    internal set

  internal var configuredInitialDirectory: File? = initialDirectory
    private set
  internal var configuredInitialTracks: List<MusicTrack>? = initialTracks
    private set
  internal var configuredInitialTab: MusicLibraryTab? = initialTab
    private set
  internal var configuredInitialViewMode: MusicViewMode? = initialViewMode
    private set
  internal var configuredInitialPlayerExpanded: Boolean = initialPlayerExpanded
    private set
  internal var configuredInitialQueueExpanded: Boolean = initialQueueExpanded
    private set

  // Library Tab Order & Selected Tab: Home, Playlists, Songs, Albums, Artists, Genres
  var tabOrder by mutableStateOf(
    MusicPlayerEngine.parseTabOrder(prefs?.getString(PREF_KEY_MUSIC_TAB_ORDER, null))
  )

  fun reorderTabs(fromIndex: Int, toIndex: Int): Boolean {
    val updated = MusicPlayerEngine.reorderTabs(tabOrder, fromIndex, toIndex)
    if (updated != tabOrder) {
      tabOrder = updated
      persistStringPrefInBackground(PREF_KEY_MUSIC_TAB_ORDER, MusicPlayerEngine.serializeTabOrder(updated))
      return true
    }
    return false
  }

  var selectedTab by mutableStateOf(
    initialTab ?: run {
      val savedTab = prefs?.getString(PREF_KEY_MUSIC_TAB, null)
      if (!savedTab.isNullOrBlank()) {
        MusicLibraryTab.fromNameOrDefault(savedTab)
      } else {
        tabOrder.firstOrNull() ?: MusicLibraryTab.DEFAULT
      }
    }
  )

  // Scoped Storage & Custom Folders State
  var grantedFolderPaths by mutableStateOf<Set<String>>(
    when {
      initialGrantedFolderPaths != null -> initialGrantedFolderPaths
      initialTracks != null ||
        initialDirectory != null ||
        isInspection ||
        prefs?.getBoolean(PREF_KEY_MUSIC_INCLUDE_SAMPLES, false) == true ->
        setOf(MusicPlayerEngine.DEFAULT_MUSIC_SCOPED_FOLDER.folderPath)
      else -> MusicPlayerEngine.parseGrantedFolderPaths(
        prefs?.getString(PREF_KEY_MUSIC_GRANTED_FOLDER_PATHS, null)
      )
    }
  )
    internal set

  val isMusicFolderGranted: Boolean
    get() = MusicPlayerEngine.isMusicFolderAccessGranted(grantedFolderPaths)

  var pendingPermissionFolderPath by mutableStateOf<String?>(null)

  var customFolders by mutableStateOf<List<MusicFolder>>(
    MusicPlayerEngine.parseCustomFolders(prefs?.getString(PREF_KEY_MUSIC_CUSTOM_FOLDERS, null))
  )
    internal set

  var selectedCustomFolderPath by mutableStateOf<String?>(null)
    internal set

  val selectedCustomFolder: MusicFolder?
    get() = customFolders.firstOrNull { it.folderPath == selectedCustomFolderPath }

  fun requestMusicFolderPermissionPrompt(
    folderPath: String = MusicPlayerEngine.DEFAULT_MUSIC_SCOPED_FOLDER.folderPath,
  ) {
    pendingPermissionFolderPath = folderPath
  }

  fun grantFolderAccess(
    folder: MusicFolder = MusicPlayerEngine.DEFAULT_MUSIC_SCOPED_FOLDER,
  ) {
    val updated = buildSet {
      addAll(grantedFolderPaths)
      add(folder.folderPath)
      if (
        folder.folderPath.equals(MusicPlayerEngine.DEFAULT_MUSIC_SCOPED_FOLDER.folderPath, ignoreCase = true) ||
          folder.folderName.equals("Music", ignoreCase = true)
      ) {
        add(MusicPlayerEngine.DEFAULT_MUSIC_SCOPED_FOLDER.folderPath)
      }
    }
    val wasGranted = isMusicFolderGranted
    grantedFolderPaths = updated
    if (pendingPermissionFolderPath == folder.folderPath || isMusicFolderGranted) {
      pendingPermissionFolderPath = null
    }
    persistStringPrefInBackground(
      PREF_KEY_MUSIC_GRANTED_FOLDER_PATHS,
      MusicPlayerEngine.serializeGrantedFolderPaths(updated),
    )
    if (!wasGranted && isMusicFolderGranted) {
      reloadLibraryTracksForGrantedFolders()
    }
  }

  fun addCustomFolder(folder: MusicFolder) {
    val existing = customFolders.firstOrNull {
      it.folderPath.equals(folder.folderPath, ignoreCase = true) ||
        (it.absolutePath != null && folder.absolutePath != null && it.absolutePath == folder.absolutePath)
    }
    val targetFolder = existing ?: folder
    if (existing == null) {
      val nextFolders = customFolders + targetFolder
      customFolders = nextFolders
      persistStringPrefInBackground(
        PREF_KEY_MUSIC_CUSTOM_FOLDERS,
        MusicPlayerEngine.serializeCustomFolders(nextFolders),
      )
    }
    val nextGranted = grantedFolderPaths + targetFolder.folderPath + MusicPlayerEngine.DEFAULT_MUSIC_SCOPED_FOLDER.folderPath
    grantedFolderPaths = nextGranted
    pendingPermissionFolderPath = null
    persistStringPrefInBackground(
      PREF_KEY_MUSIC_GRANTED_FOLDER_PATHS,
      MusicPlayerEngine.serializeGrantedFolderPaths(nextGranted),
    )
    selectCustomFolder(targetFolder)
    reloadLibraryTracksForGrantedFolders()
  }

  fun removeCustomFolder(folder: MusicFolder) {
    val nextFolders = customFolders.filterNot {
      it.folderPath.equals(folder.folderPath, ignoreCase = true) ||
        it.folderName.equals(folder.folderName, ignoreCase = true)
    }
    if (nextFolders.size != customFolders.size) {
      customFolders = nextFolders
      persistStringPrefInBackground(
        PREF_KEY_MUSIC_CUSTOM_FOLDERS,
        MusicPlayerEngine.serializeCustomFolders(nextFolders),
      )
    }
    if (
      selectedCustomFolderPath != null &&
        (
          selectedCustomFolderPath.equals(folder.folderPath, ignoreCase = true) ||
            nextFolders.none { it.folderPath == selectedCustomFolderPath }
          )
    ) {
      selectedCustomFolderPath = null
      syncSortOrderWithCurrentScope()
    }
  }

  fun selectCustomFolder(folder: MusicFolder?) {
    if (!isMusicFolderGranted) {
      pendingPermissionFolderPath = MusicPlayerEngine.DEFAULT_MUSIC_SCOPED_FOLDER.folderPath
      return
    }
    val nextPath = folder?.folderPath
    if (selectedCustomFolderPath != nextPath) {
      clearDrillDown()
      selectedCustomFolderPath = nextPath
      syncSortOrderWithCurrentScope()
    }
  }

  fun updateTab(tab: MusicLibraryTab) {
    if (!isMusicFolderGranted) {
      pendingPermissionFolderPath = MusicPlayerEngine.DEFAULT_MUSIC_SCOPED_FOLDER.folderPath
      return
    }
    val tabChanged = selectedTab != tab || selectedCustomFolderPath != null
    if (tabChanged) {
      syncViewPlayStatsSnapshot()
    }
    selectedCustomFolderPath = null
    selectedTab = tab
    persistStringPrefInBackground(PREF_KEY_MUSIC_TAB, tab.name)
    if (tabChanged) {
      syncSortOrderWithCurrentScope()
    }
  }

  // View Mode: List vs Card
  var viewMode by mutableStateOf(
    initialViewMode ?: MusicViewMode.fromNameOrDefault(prefs?.getString(PREF_KEY_MUSIC_VIEW_MODE, null))
  )

  fun updateViewMode(mode: MusicViewMode) {
    viewMode = mode
    persistStringPrefInBackground(PREF_KEY_MUSIC_VIEW_MODE, mode.name)
  }

  // Card View Columns per Row (2..3)
  var cardsPerRow by mutableIntStateOf(
    (prefs?.getInt(PREF_KEY_MUSIC_CARDS_PER_ROW, DEFAULT_MUSIC_CARDS_PER_ROW) ?: DEFAULT_MUSIC_CARDS_PER_ROW)
      .coerceIn(MIN_MUSIC_CARDS_PER_ROW, MAX_MUSIC_CARDS_PER_ROW)
  )

  fun updateCardsPerRow(count: Int) {
    val coerced = count.coerceIn(MIN_MUSIC_CARDS_PER_ROW, MAX_MUSIC_CARDS_PER_ROW)
    cardsPerRow = coerced
    if (!isReleased) {
      prefs?.edit()?.putInt(PREF_KEY_MUSIC_CARDS_PER_ROW, coerced)?.apply()
    }
  }

  // Per-Section / Per-Folder Sort & Group Configuration and Global Defaults
  var defaultSortOrder by mutableStateOf(
    MusicSortOrder.fromNameOrDefault(prefs?.getString(PREF_KEY_MUSIC_SORT_ORDER, null))
  )
    internal set

  var defaultGroupOption by mutableStateOf(
    MusicGroupOption.fromNameOrDefault(prefs?.getString(PREF_KEY_MUSIC_GROUP_OPTION, null))
  )
    internal set

  var savedSectionSortGroups by mutableStateOf<Map<String, MusicSortGroupConfig>>(
    MusicPlayerEngine.parseSavedSectionSortGroups(prefs?.getString(PREF_KEY_MUSIC_SAVED_SECTION_SORTS, null))
  )
    internal set

  val currentSortScopeKey: String
    get() = MusicPlayerEngine.resolveSortScopeKey(selectedTab, selectedCustomFolderPath)

  val isSortSavedForCurrentScope: Boolean
    get() = currentSortScopeKey in savedSectionSortGroups

  val currentSortSaveLabel: String
    get() = MusicPlayerEngine.resolveSortSaveLabel(selectedTab, selectedCustomFolderPath)

  val availableGroupOptions: List<MusicGroupOption>
    get() = MusicPlayerEngine.availableGroupOptions(selectedTab, selectedCustomFolderPath)

  // Active Group Option for current section/folder
  var groupOption by mutableStateOf(
    MusicPlayerEngine.coerceGroupOptionForScope(
      groupOption = savedSectionSortGroups[
        MusicPlayerEngine.resolveSortScopeKey(selectedTab, selectedCustomFolderPath)
      ]?.groupOption ?: defaultGroupOption,
      selectedTab = selectedTab,
      selectedCustomFolderPath = selectedCustomFolderPath,
    )
  )

  // Active Sort Order for current section/folder
  var sortOrder by mutableStateOf(
    savedSectionSortGroups[MusicPlayerEngine.resolveSortScopeKey(selectedTab, selectedCustomFolderPath)]?.sortOrder
      ?: defaultSortOrder
  )

  var randomSortSeed by mutableLongStateOf(
    if (sortOrder == MusicSortOrder.RANDOM) {
      System.currentTimeMillis().takeIf { it != 0L } ?: 1L
    } else {
      0L
    }
  )
    internal set

  private fun syncSortOrderWithCurrentScope() {
    val savedConfig = savedSectionSortGroups[currentSortScopeKey]
    val targetOrder = savedConfig?.sortOrder ?: defaultSortOrder
    val targetGroup = MusicPlayerEngine.coerceGroupOptionForScope(
      groupOption = savedConfig?.groupOption ?: defaultGroupOption,
      selectedTab = selectedTab,
      selectedCustomFolderPath = selectedCustomFolderPath,
    )
    groupOption = targetGroup
    if (sortOrder != targetOrder) {
      if (targetOrder == MusicSortOrder.RANDOM && randomSortSeed == 0L) {
        randomSortSeed = System.currentTimeMillis().takeIf { it != 0L } ?: 1L
      }
      sortOrder = targetOrder
      applySortOrderToLibraryTracks(targetOrder, statsChanged = false)
    }
  }

  private fun applySortOrderToLibraryTracks(order: MusicSortOrder, statsChanged: Boolean) {
    if (!statsChanged && allTracks.size <= 100) {
      statsAndSortRecalcJob?.cancel()
      sortedLibraryTracks = when (order) {
        MusicSortOrder.MOST_PLAYED -> {
          if (mostPlayedPlaylist.tracks.size == allTracks.size) {
            mostPlayedPlaylist.tracks
          } else {
            MusicPlayerEngine.sortTracks(
              tracks = allTracks,
              sortOrder = order,
              playStats = viewPlayStats,
              favoriteIds = favoriteIds,
              favoriteArtists = favoriteArtists,
              favoriteAlbums = favoriteAlbums,
              favoriteGenres = favoriteGenres,
            )
          }
        }
        MusicSortOrder.RECENTLY_PLAYED -> {
          if (recentlyPlayedPlaylist.tracks.size == allTracks.size) {
            recentlyPlayedPlaylist.tracks
          } else {
            MusicPlayerEngine.sortTracksByRecentlyPlayed(allTracks, viewPlayStats)
          }
        }
        else -> MusicPlayerEngine.sortTracks(
          tracks = allTracks,
          sortOrder = order,
          playStats = viewPlayStats,
          favoriteIds = favoriteIds,
          favoriteArtists = favoriteArtists,
          favoriteAlbums = favoriteAlbums,
          favoriteGenres = favoriteGenres,
          randomSeed = randomSortSeed,
        )
      }
      return
    }
    if (statsChanged) {
      scheduleStatsAndSortRecalculation(statsChanged = true)
    } else {
      when (order) {
        MusicSortOrder.MOST_PLAYED -> {
          if (mostPlayedPlaylist.tracks.size == allTracks.size) {
            sortedLibraryTracks = mostPlayedPlaylist.tracks
          } else {
            scheduleStatsAndSortRecalculation(statsChanged = false)
          }
        }
        MusicSortOrder.RECENTLY_PLAYED -> {
          if (recentlyPlayedPlaylist.tracks.size == allTracks.size) {
            sortedLibraryTracks = recentlyPlayedPlaylist.tracks
          } else {
            scheduleStatsAndSortRecalculation(statsChanged = false)
          }
        }
        else -> scheduleStatsAndSortRecalculation(statsChanged = false)
      }
    }
  }

  fun updateGroupOption(option: MusicGroupOption) {
    val coerced = MusicPlayerEngine.coerceGroupOptionForScope(
      groupOption = option,
      selectedTab = selectedTab,
      selectedCustomFolderPath = selectedCustomFolderPath,
    )
    groupOption = coerced
    val scopeKey = currentSortScopeKey
    if (scopeKey in savedSectionSortGroups) {
      val nextSaved = savedSectionSortGroups.toMutableMap().apply {
        put(scopeKey, MusicSortGroupConfig(groupOption = coerced, sortOrder = sortOrder))
      }
      savedSectionSortGroups = nextSaved
      persistStringPrefInBackground(
        PREF_KEY_MUSIC_SAVED_SECTION_SORTS,
        MusicPlayerEngine.serializeSavedSectionSortGroups(nextSaved),
      )
    } else {
      defaultGroupOption = coerced
      persistStringPrefInBackground(PREF_KEY_MUSIC_GROUP_OPTION, coerced.name)
    }
  }

  fun updateSortOrder(order: MusicSortOrder) {
    val statsChanged = viewPlayStats !== playStats
    if (statsChanged) {
      viewPlayStats = playStats
    }
    if (order == MusicSortOrder.RANDOM) {
      val nextSeed = System.currentTimeMillis() + randomSortSeed + 1L
      randomSortSeed = if (nextSeed != 0L) nextSeed else 1L
    }
    val orderChanged = sortOrder != order || order == MusicSortOrder.RANDOM
    sortOrder = order
    val scopeKey = currentSortScopeKey
    if (scopeKey in savedSectionSortGroups) {
      val nextSaved = savedSectionSortGroups.toMutableMap().apply {
        put(scopeKey, MusicSortGroupConfig(groupOption = groupOption, sortOrder = order))
      }
      savedSectionSortGroups = nextSaved
      persistStringPrefInBackground(
        PREF_KEY_MUSIC_SAVED_SECTION_SORTS,
        MusicPlayerEngine.serializeSavedSectionSortGroups(nextSaved),
      )
    } else {
      defaultSortOrder = order
      persistStringPrefInBackground(PREF_KEY_MUSIC_SORT_ORDER, order.name)
    }
    if (statsChanged || orderChanged) {
      applySortOrderToLibraryTracks(order, statsChanged = statsChanged)
    }
  }

  fun setSaveSortForCurrentScope(saved: Boolean) {
    val scopeKey = currentSortScopeKey
    if (saved) {
      val nextSaved = savedSectionSortGroups.toMutableMap().apply {
        put(scopeKey, MusicSortGroupConfig(groupOption = groupOption, sortOrder = sortOrder))
      }
      savedSectionSortGroups = nextSaved
      persistStringPrefInBackground(
        PREF_KEY_MUSIC_SAVED_SECTION_SORTS,
        MusicPlayerEngine.serializeSavedSectionSortGroups(nextSaved),
      )
    } else {
      if (scopeKey in savedSectionSortGroups) {
        val nextSaved = savedSectionSortGroups.toMutableMap().apply {
          remove(scopeKey)
        }
        savedSectionSortGroups = nextSaved
        persistStringPrefInBackground(
          PREF_KEY_MUSIC_SAVED_SECTION_SORTS,
          MusicPlayerEngine.serializeSavedSectionSortGroups(nextSaved),
        )
      }
      groupOption = MusicPlayerEngine.coerceGroupOptionForScope(
        groupOption = defaultGroupOption,
        selectedTab = selectedTab,
        selectedCustomFolderPath = selectedCustomFolderPath,
      )
      if (sortOrder != defaultSortOrder) {
        sortOrder = defaultSortOrder
        applySortOrderToLibraryTracks(defaultSortOrder, statsChanged = false)
      }
    }
  }

  fun toggleSaveSortForCurrentScope(): Boolean {
    val nextSaved = !isSortSavedForCurrentScope
    setSaveSortForCurrentScope(nextSaved)
    return nextSaved
  }

  // Shuffle & Repeat
  var shuffleMode by mutableStateOf(
    run {
      val savedMode = prefs?.getString(PREF_KEY_MUSIC_SHUFFLE_MODE, null)
      if (!savedMode.isNullOrBlank()) {
        MusicShuffleMode.fromNameOrDefault(savedMode)
      } else if (prefs?.getBoolean(PREF_KEY_MUSIC_SHUFFLE, false) == true) {
        MusicShuffleMode.SHUFFLE
      } else {
        MusicShuffleMode.OFF
      }
    }
  )

  val isShuffleEnabled: Boolean
    get() = shuffleMode.isEnabled

  fun setShuffleMode(
    mode: MusicShuffleMode,
    random: kotlin.random.Random = kotlin.random.Random.Default,
  ) {
    shuffleMode = mode
    if (!isReleased) {
      prefs?.edit()
        ?.putString(PREF_KEY_MUSIC_SHUFFLE_MODE, mode.name)
        ?.putBoolean(PREF_KEY_MUSIC_SHUFFLE, mode.isEnabled)
        ?.apply()
    }
    if (playbackQueue.isNotEmpty()) {
      val anchorId = currentTrack?.id
      val base = if (unshuffledQueue.isNotEmpty()) unshuffledQueue else playbackQueue
      val (reordered, newIdx) = MusicPlayerEngine.applyShuffleModeToQueue(
        baseQueue = base,
        currentQueue = playbackQueue,
        anchorTrackId = anchorId,
        mode = mode,
        playStats = playStats,
        random = random,
      )
      playbackQueue = reordered
      currentQueueIndex = newIdx
    }
    syncSystemMediaControls(forceMetadataUpdate = false)
  }

  fun cycleShuffleMode(
    random: kotlin.random.Random = kotlin.random.Random.Default,
  ) {
    setShuffleMode(shuffleMode.next(), random = random)
  }

  var repeatMode by mutableStateOf(
    MusicRepeatMode.fromNameOrDefault(prefs?.getString(PREF_KEY_MUSIC_REPEAT, null))
  )

  fun cycleRepeatMode() {
    repeatMode = repeatMode.next()
    persistStringPrefInBackground(PREF_KEY_MUSIC_REPEAT, repeatMode.name)
    syncSystemMediaControls(forceMetadataUpdate = false)
  }

  // Favorites (Songs, Artists, Albums, and Genres — only song favoriteIds populate the default Favorites playlist)
  var favoriteIds by mutableStateOf(
    prefs?.getString(PREF_KEY_MUSIC_FAVORITES, "")
      .orEmpty()
      .split("|")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .toSet()
  )

  fun toggleFavorite(trackId: String) {
    val next = if (trackId in favoriteIds) favoriteIds - trackId else favoriteIds + trackId
    favoriteIds = next
    persistFavoritesInBackground(PREF_KEY_MUSIC_FAVORITES, next, separator = "|")
    if (currentTrack?.id == trackId) {
      syncSystemMediaControls(forceMetadataUpdate = false)
    } else if (!isInspection && appContext != null) {
      MusicPlayerWidgets.updateAllWidgets(appContext)
    }
    val trackSkipCount = max(
      viewPlayStats[trackId]?.skipCount ?: 0,
      playStats[trackId]?.skipCount ?: 0,
    )
    scheduleFavoritesAndStatsRecalculation(
      favoritesChanged = true,
      mostPlayedAffected = trackSkipCount > 0,
    )
  }

  var favoriteArtists by mutableStateOf(
    MusicPlayerEngine.deserializeFavoriteSet(prefs?.getString(PREF_KEY_MUSIC_FAVORITE_ARTISTS, ""))
  )

  fun isArtistFavorite(artistName: String): Boolean =
    MusicPlayerEngine.isArtistFavorite(artistName, favoriteArtists)

  fun isArtistFavorite(artist: MusicArtist): Boolean =
    MusicPlayerEngine.isArtistFavorite(artist, favoriteArtists)

  fun toggleFavoriteArtist(artistName: String) {
    val next = MusicPlayerEngine.toggleFavoriteArtist(favoriteArtists, artistName)
    favoriteArtists = next
    persistFavoritesInBackground(PREF_KEY_MUSIC_FAVORITE_ARTISTS, next, separator = "\n")
    scheduleFavoritesAndStatsRecalculation(
      favoritesChanged = false,
      mostPlayedAffected = hasAnySkippedTracksInStats(),
    )
  }

  fun toggleFavoriteArtist(artist: MusicArtist) {
    toggleFavoriteArtist(artist.name)
  }

  var favoriteAlbums by mutableStateOf(
    MusicPlayerEngine.deserializeFavoriteSet(prefs?.getString(PREF_KEY_MUSIC_FAVORITE_ALBUMS, ""))
  )

  fun isAlbumFavorite(albumName: String, artistName: String = ""): Boolean =
    MusicPlayerEngine.isAlbumFavorite(albumName, artistName, favoriteAlbums)

  fun isAlbumFavorite(album: MusicAlbum): Boolean =
    MusicPlayerEngine.isAlbumFavorite(album, favoriteAlbums)

  fun toggleFavoriteAlbum(albumName: String, artistName: String = "") {
    val next = MusicPlayerEngine.toggleFavoriteAlbum(favoriteAlbums, albumName, artistName)
    favoriteAlbums = next
    persistFavoritesInBackground(PREF_KEY_MUSIC_FAVORITE_ALBUMS, next, separator = "\n")
    scheduleFavoritesAndStatsRecalculation(
      favoritesChanged = false,
      mostPlayedAffected = hasAnySkippedTracksInStats(),
    )
  }

  fun toggleFavoriteAlbum(album: MusicAlbum) {
    toggleFavoriteAlbum(album.name, album.artist)
  }

  var favoriteGenres by mutableStateOf(
    MusicPlayerEngine.deserializeFavoriteSet(prefs?.getString(PREF_KEY_MUSIC_FAVORITE_GENRES, ""))
  )

  fun isGenreFavorite(genreName: String): Boolean =
    MusicPlayerEngine.isGenreFavorite(genreName, favoriteGenres)

  fun isGenreFavorite(genre: MusicGenre): Boolean =
    MusicPlayerEngine.isGenreFavorite(genre, favoriteGenres)

  fun toggleFavoriteGenre(genreName: String) {
    val next = MusicPlayerEngine.toggleFavoriteGenre(favoriteGenres, genreName)
    favoriteGenres = next
    persistFavoritesInBackground(PREF_KEY_MUSIC_FAVORITE_GENRES, next, separator = "\n")
    scheduleFavoritesAndStatsRecalculation(
      favoritesChanged = false,
      mostPlayedAffected = hasAnySkippedTracksInStats(),
    )
  }

  fun toggleFavoriteGenre(genre: MusicGenre) {
    toggleFavoriteGenre(genre.name)
  }

  var favoriteFilterTabs by mutableStateOf<Set<MusicLibraryTab>>(emptySet())

  fun isFavoritesOnlyEnabled(tab: MusicLibraryTab): Boolean = tab in favoriteFilterTabs

  fun setFavoritesOnly(tab: MusicLibraryTab, enabled: Boolean) {
    favoriteFilterTabs = if (enabled) {
      favoriteFilterTabs + tab
    } else {
      favoriteFilterTabs - tab
    }
  }

  fun toggleFavoritesOnly(tab: MusicLibraryTab = selectedTab) {
    setFavoritesOnly(tab, !isFavoritesOnlyEnabled(tab))
  }

  var showFavoriteArtistsOnly: Boolean
    get() = isFavoritesOnlyEnabled(MusicLibraryTab.ARTISTS)
    set(value) = setFavoritesOnly(MusicLibraryTab.ARTISTS, value)

  var showFavoriteAlbumsOnly: Boolean
    get() = isFavoritesOnlyEnabled(MusicLibraryTab.ALBUMS)
    set(value) = setFavoritesOnly(MusicLibraryTab.ALBUMS, value)

  var showFavoriteSongsOnly: Boolean
    get() = isFavoritesOnlyEnabled(MusicLibraryTab.SONGS)
    set(value) = setFavoritesOnly(MusicLibraryTab.SONGS, value)

  var showFavoriteGenresOnly: Boolean
    get() = isFavoritesOnlyEnabled(MusicLibraryTab.GENRES)
    set(value) = setFavoritesOnly(MusicLibraryTab.GENRES, value)

  // Preferred Music Apps displayed in the Home view's bottom floating pill bar
  var preferredMusicApps by mutableStateOf(
    MusicPlayerEngine.deserializePreferredMusicApps(prefs?.getString(PREF_KEY_MUSIC_PREFERRED_APPS, ""))
  )
    internal set

  fun addPreferredMusicApp(app: PreferredMusicAppLink) {
    if (preferredMusicApps.any { it.id == app.id || (app.packageName.isNotBlank() && it.packageName == app.packageName) }) {
      return
    }
    val updated = preferredMusicApps + app
    preferredMusicApps = updated
    persistStringPrefInBackground(
      PREF_KEY_MUSIC_PREFERRED_APPS,
      MusicPlayerEngine.serializePreferredMusicApps(updated),
    )
  }

  fun removePreferredMusicApp(appIdOrPackage: String) {
    val updated = preferredMusicApps.filterNot {
      it.id == appIdOrPackage || (it.packageName.isNotBlank() && it.packageName == appIdOrPackage)
    }
    if (updated.size != preferredMusicApps.size) {
      preferredMusicApps = updated
      persistStringPrefInBackground(
        PREF_KEY_MUSIC_PREFERRED_APPS,
        MusicPlayerEngine.serializePreferredMusicApps(updated),
      )
    }
  }

  fun togglePreferredMusicApp(app: PreferredMusicAppLink): Boolean {
    val exists = preferredMusicApps.any {
      it.id == app.id || (app.packageName.isNotBlank() && it.packageName == app.packageName)
    }
    return if (exists) {
      removePreferredMusicApp(app.id)
      false
    } else {
      addPreferredMusicApp(app)
      true
    }
  }

  fun movePreferredMusicApp(appIdOrPackage: String, delta: Int): Boolean {
    if (delta == 0 || preferredMusicApps.size < 2) return false
    val currentIndex = preferredMusicApps.indexOfFirst {
      it.id == appIdOrPackage || (it.packageName.isNotBlank() && it.packageName == appIdOrPackage)
    }
    if (currentIndex < 0) return false
    val targetIndex = (currentIndex + delta).coerceIn(0, preferredMusicApps.lastIndex)
    if (targetIndex == currentIndex) return false
    val updated = preferredMusicApps.toMutableList()
    val moved = updated.removeAt(currentIndex)
    updated.add(targetIndex, moved)
    preferredMusicApps = updated
    persistStringPrefInBackground(
      PREF_KEY_MUSIC_PREFERRED_APPS,
      MusicPlayerEngine.serializePreferredMusicApps(updated),
    )
    return true
  }

  var showFavoritesOnly: Boolean
    get() = isFavoritesOnlyEnabled(selectedTab)
    set(value) = setFavoritesOnly(selectedTab, value)

  // Play Statistics (persisted in SharedPreferences: play count + total playtime per track).
  // Kept as a plain property so 200ms playback progress ticks and background track transitions
  // do not cause live recompositions or list/playlist jumping while the user is viewing them.
  var playStats: Map<String, TrackPlayStats> =
    MusicPlayerEngine.deserializePlayStats(prefs?.getString(PREF_KEY_MUSIC_PLAY_STATS, ""))

  // Frozen UI snapshot of play statistics for views and playlists; only refreshed when navigating
  // between tabs/views or changing sort order (or when not actively playing).
  var viewPlayStats by mutableStateOf(playStats)
    internal set

  // Frozen UI snapshot of play statistics for Home playlists; only refreshed on initial load
  // and when the user explicitly pulls down to refresh (or taps Refresh).
  var homePlayStats by mutableStateOf(playStats)
    internal set

  private fun hasAnySkippedTracksInStats(): Boolean {
    return viewPlayStats.values.any { it.skipCount > 0 } ||
      playStats.values.any { it.skipCount > 0 }
  }

  fun syncViewPlayStatsSnapshot() {
    if (viewPlayStats !== playStats) {
      viewPlayStats = playStats
      scheduleStatsAndSortRecalculation(statsChanged = true)
    }
  }

  fun recordTrackPlayStats(
    trackId: String,
    incrementPlayCount: Boolean = false,
    addedPlayTimeMs: Long = 0L,
    incrementSkipCount: Boolean = false,
    persistImmediately: Boolean = incrementPlayCount || incrementSkipCount,
  ) {
    val next = MusicPlayerEngine.recordPlayStat(
      current = playStats,
      trackId = trackId,
      incrementPlayCount = incrementPlayCount,
      addedPlayTimeMs = addedPlayTimeMs,
      incrementSkipCount = incrementSkipCount,
    )
    if (next !== playStats) {
      playStats = next
      if (persistImmediately) {
        persistPlayStatsInBackground(next)
      }
    }
  }

  private fun persistPlayStatsInBackground(statsSnapshot: Map<String, TrackPlayStats>) {
    if (prefs == null || isReleased) return
    playStatsPersistJob?.cancel()
    prefs.edit().putString(PREF_KEY_MUSIC_PLAY_STATS, MusicPlayerEngine.serializePlayStats(statsSnapshot)).apply()
  }

  private fun persistFavoritesInBackground(
    prefKey: String,
    values: Set<String>,
    separator: String,
  ) {
    if (prefs == null || isReleased) return
    val serialized = if (separator == "\n") {
      MusicPlayerEngine.serializeFavoriteSet(values)
    } else {
      values.joinToString(separator)
    }
    prefs.edit().putString(prefKey, serialized).apply()
  }

  private fun persistStringPrefInBackground(prefKey: String, value: String) {
    if (prefs == null || isReleased) return
    prefs.edit().putString(prefKey, value).apply()
  }

  fun flushPlayStats() {
    playStatsPersistJob?.cancel()
    if (!isReleased && playStats.isNotEmpty()) {
      prefs?.edit()?.putString(PREF_KEY_MUSIC_PLAY_STATS, MusicPlayerEngine.serializePlayStats(playStats))?.apply()
    }
  }

  /**
   * Reloads persisted preferences (favorites, playlists, play statistics, custom folders,
   * preferred music apps, tab order, view mode, and sort configuration) from [prefs] after
   * a data restore in Settings.
   */
  fun reloadPersistedDataFromPrefs() {
    val p = prefs ?: return
    playStatsPersistJob?.cancel()
    prefsPersistJob?.cancel()
    tabOrder = MusicPlayerEngine.parseTabOrder(p.getString(PREF_KEY_MUSIC_TAB_ORDER, null))
    viewMode = MusicViewMode.fromNameOrDefault(p.getString(PREF_KEY_MUSIC_VIEW_MODE, null))
    cardsPerRow = p.getInt(PREF_KEY_MUSIC_CARDS_PER_ROW, DEFAULT_MUSIC_CARDS_PER_ROW)
      .coerceIn(MIN_MUSIC_CARDS_PER_ROW, MAX_MUSIC_CARDS_PER_ROW)
    defaultSortOrder = MusicSortOrder.fromNameOrDefault(p.getString(PREF_KEY_MUSIC_SORT_ORDER, null))
    defaultGroupOption = MusicGroupOption.fromNameOrDefault(p.getString(PREF_KEY_MUSIC_GROUP_OPTION, null))
    savedSectionSortGroups = MusicPlayerEngine.parseSavedSectionSortGroups(p.getString(PREF_KEY_MUSIC_SAVED_SECTION_SORTS, null))
    favoriteIds = p.getString(PREF_KEY_MUSIC_FAVORITES, "")
      .orEmpty()
      .split("|")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .toSet()
    favoriteArtists = MusicPlayerEngine.deserializeFavoriteSet(p.getString(PREF_KEY_MUSIC_FAVORITE_ARTISTS, ""))
    favoriteAlbums = MusicPlayerEngine.deserializeFavoriteSet(p.getString(PREF_KEY_MUSIC_FAVORITE_ALBUMS, ""))
    favoriteGenres = MusicPlayerEngine.deserializeFavoriteSet(p.getString(PREF_KEY_MUSIC_FAVORITE_GENRES, ""))
    preferredMusicApps = MusicPlayerEngine.deserializePreferredMusicApps(p.getString(PREF_KEY_MUSIC_PREFERRED_APPS, ""))
    playStats = MusicPlayerEngine.deserializePlayStats(p.getString(PREF_KEY_MUSIC_PLAY_STATS, ""))
    viewPlayStats = playStats
    homePlayStats = playStats
    savedPlaylistEntries = MusicPlayerEngine.deserializePlaylists(p.getString(PREF_KEY_MUSIC_PLAYLISTS, ""))
      .filterNot { it.id in MusicPlayerEngine.BUILT_IN_PLAYLIST_IDS }
    pinnedPlaylistIds = MusicPlayerEngine.deserializePinnedPlaylistIds(p.getString(PREF_KEY_MUSIC_PINNED_PLAYLISTS, ""))
    customFolders = MusicPlayerEngine.parseCustomFolders(p.getString(PREF_KEY_MUSIC_CUSTOM_FOLDERS, null))
    syncSortOrderWithCurrentScope()
    refreshLibraryDerivedStateAfterMutation(allTracks)
  }

  //Playlists & Background-Derived Library Collections
  var savedPlaylistEntries by mutableStateOf(
    MusicPlayerEngine.deserializePlaylists(prefs?.getString(PREF_KEY_MUSIC_PLAYLISTS, ""))
      .filterNot { it.id in MusicPlayerEngine.BUILT_IN_PLAYLIST_IDS }
  )

  var pinnedPlaylistIds by mutableStateOf(
    MusicPlayerEngine.deserializePinnedPlaylistIds(prefs?.getString(PREF_KEY_MUSIC_PINNED_PLAYLISTS, ""))
  )
    internal set

  fun isPlaylistPinned(playlistId: String): Boolean = playlistId.trim() in pinnedPlaylistIds

  /**
   * Pins or unpins [playlistId] (user playlist, built-in playlist, generated Home mix, artist mix,
   * or album mix), persists the ordered pin list, and immediately updates [homeFeedPlaylists].
   * Returns `true` if the playlist is now pinned, or `false` if unpinned.
   */
  fun togglePinPlaylist(playlistId: String): Boolean {
    val trimmed = playlistId.trim()
    if (trimmed.isEmpty()) return false
    val nextPinned = MusicPlayerEngine.togglePinnedPlaylist(pinnedPlaylistIds, trimmed)
    val nowPinned = trimmed in nextPinned
    pinnedPlaylistIds = nextPinned
    if (!isReleased) {
      prefs?.edit()?.putString(
        PREF_KEY_MUSIC_PINNED_PLAYLISTS,
        MusicPlayerEngine.serializePinnedPlaylistIds(nextPinned),
      )?.apply()
    }
    applyPinnedOrderToHomeFeed(nextPinned, toggledId = trimmed, nowPinned = nowPinned)
    return nowPinned
  }

  private fun applyPinnedOrderToHomeFeed(
    nextPinned: List<String>,
    toggledId: String,
    nowPinned: Boolean,
  ) {
    val currentFeed = homeFeedPlaylistsState
    val pinnedSet = nextPinned.toSet()
    val lookupById = LinkedHashMap<String, MusicPlaylist>()
    for (p in basePlaylists) {
      lookupById[p.id] = if (!p.isBuiltIn && p.subtitle.isBlank()) p.copy(subtitle = "Your Playlist") else p
    }
    for (p in homePlaylistsState) lookupById[p.id] = p
    for (p in currentFeed) lookupById[p.id] = p

    if (nowPinned && toggledId !in lookupById) {
      // Rare case: pinning an artist/album mix ID not yet in currentFeed -> rebuild full feed
      val rebuilt = MusicPlayerEngine.buildDynamicHomeFeed(
        allTracks = allTracks,
        generatedHomeMixes = homePlaylistsState,
        userPlaylists = userPlaylists,
        builtInPlaylists = listOf(favoritesPlaylist, mostPlayedPlaylist, recentlyPlayedPlaylist),
        artists = libraryArtists,
        albums = libraryAlbums,
        pinnedPlaylistIds = nextPinned,
        playStats = homePlayStats,
        favoriteIds = favoriteIds,
        favoriteArtists = favoriteArtists,
        favoriteAlbums = favoriteAlbums,
        favoriteGenres = favoriteGenres,
        refreshGeneration = homeRefreshGeneration,
        precomputedGenres = libraryGenres.takeIf { it.isNotEmpty() || allTracks.isEmpty() },
      )
      homeFeedPlaylistsState = rebuilt
      return
    }

    val pinnedResolved = nextPinned.mapNotNull { lookupById[it] }
    val unpinnedExisting = currentFeed.filterNot { item ->
      item.id in pinnedSet ||
        (!nowPinned && item.id == toggledId && item.id in MusicPlayerEngine.BUILT_IN_PLAYLIST_IDS)
    }
    val nextFeed = if (!nowPinned && toggledId in MusicPlayerEngine.HOME_PLAYLIST_IDS &&
      unpinnedExisting.none { it.id == toggledId }
    ) {
      val restoredCore = lookupById[toggledId]
      if (restoredCore != null) pinnedResolved + restoredCore + unpinnedExisting else pinnedResolved + unpinnedExisting
    } else {
      pinnedResolved + unpinnedExisting
    }
    homeFeedPlaylistsState = nextFeed.distinctBy { it.id }
  }

  var libraryArtists by mutableStateOf<List<MusicArtist>>(emptyList())
    internal set
  var libraryAlbums by mutableStateOf<List<MusicAlbum>>(emptyList())
    internal set
  var libraryGenres by mutableStateOf<List<MusicGenre>>(emptyList())
    internal set
  var sortedLibraryTracks by mutableStateOf<List<MusicTrack>>(emptyList())
    internal set

  var favoritesPlaylist by mutableStateOf(
    MusicPlayerEngine.buildFavoritesPlaylist(emptySet(), emptyList())
  )
    internal set
  var mostPlayedPlaylist by mutableStateOf(
    MusicPlayerEngine.buildMostPlayedPlaylist(emptyMap(), emptyList())
  )
    internal set
  var recentlyPlayedPlaylist by mutableStateOf(
    MusicPlayerEngine.buildRecentlyPlayedPlaylist(emptyMap(), emptyList())
  )
    internal set
  var userPlaylists by mutableStateOf<List<MusicPlaylist>>(emptyList())
    internal set
  var basePlaylists by mutableStateOf<List<MusicPlaylist>>(
    listOf(favoritesPlaylist, mostPlayedPlaylist, recentlyPlayedPlaylist)
  )
    internal set

  // Generated Home Playlists (6 dynamic ~1 hr mixes refreshed on pull-to-refresh or background favorite updates)
  var homeRefreshGeneration by mutableIntStateOf(0)
    private set

  var homePlaylistsState by mutableStateOf<List<MusicPlaylist>>(
    MusicPlayerEngine.generateHomePlaylists(emptyList())
  )
    internal set

  val homePlaylists: List<MusicPlaylist>
    get() = homePlaylistsState

  // Full dynamic Home feed: pinned playlists at top + 6 generated mixes + 1–2 user playlists + 1–2 artist mixes + 1–2 album mixes
  var homeFeedPlaylistsState by mutableStateOf<List<MusicPlaylist>>(
    MusicPlayerEngine.buildDynamicHomeFeed(
      allTracks = emptyList(),
      generatedHomeMixes = homePlaylistsState,
      pinnedPlaylistIds = pinnedPlaylistIds,
    )
  )
    internal set

  val homeFeedPlaylists: List<MusicPlaylist>
    get() = homeFeedPlaylistsState

  /**
   * Synchronously refreshes the 6 Home playlists and dynamic Home feed, returning the 6 core mixes.
   */
  fun refreshHomePlaylists(): List<MusicPlaylist> {
    homePlayStats = playStats
    viewPlayStats = playStats
    homeRefreshGeneration += 1
    if (sortOrder == MusicSortOrder.RANDOM) {
      val nextSeed = System.currentTimeMillis() + randomSortSeed + 1L
      randomSortSeed = if (nextSeed != 0L) nextSeed else 1L
    }
    val nextMostPlayed = MusicPlayerEngine.buildMostPlayedPlaylist(
      playStats = viewPlayStats,
      allTracks = allTracks,
      favoriteIds = favoriteIds,
      favoriteArtists = favoriteArtists,
      favoriteAlbums = favoriteAlbums,
      favoriteGenres = favoriteGenres,
    )
    val nextRecentlyPlayed = MusicPlayerEngine.buildRecentlyPlayedPlaylist(viewPlayStats, allTracks)
    val genresSnapshot = libraryGenres.takeIf { it.isNotEmpty() || allTracks.isEmpty() }
    val nextHome = MusicPlayerEngine.generateHomePlaylists(
      allTracks = allTracks,
      playStats = homePlayStats,
      favoriteIds = favoriteIds,
      favoriteArtists = favoriteArtists,
      favoriteAlbums = favoriteAlbums,
      favoriteGenres = favoriteGenres,
      refreshGeneration = homeRefreshGeneration,
      precomputedGenres = genresSnapshot,
      precomputedSortedByStats = nextMostPlayed.tracks,
    )
    val nextHomeFeed = MusicPlayerEngine.buildDynamicHomeFeed(
      allTracks = allTracks,
      generatedHomeMixes = nextHome,
      userPlaylists = userPlaylists,
      builtInPlaylists = listOf(favoritesPlaylist, nextMostPlayed, nextRecentlyPlayed),
      artists = libraryArtists,
      albums = libraryAlbums,
      pinnedPlaylistIds = pinnedPlaylistIds,
      playStats = homePlayStats,
      favoriteIds = favoriteIds,
      favoriteArtists = favoriteArtists,
      favoriteAlbums = favoriteAlbums,
      favoriteGenres = favoriteGenres,
      refreshGeneration = homeRefreshGeneration,
      precomputedGenres = genresSnapshot,
    )
    Snapshot.withMutableSnapshot {
      mostPlayedPlaylist = nextMostPlayed
      recentlyPlayedPlaylist = nextRecentlyPlayed
      basePlaylists = listOf(favoritesPlaylist, nextMostPlayed, nextRecentlyPlayed) + userPlaylists
      homePlaylistsState = nextHome
      homeFeedPlaylistsState = nextHomeFeed
      if (sortOrder == MusicSortOrder.MOST_PLAYED) {
        sortedLibraryTracks = nextMostPlayed.tracks
      } else if (sortOrder == MusicSortOrder.RECENTLY_PLAYED) {
        sortedLibraryTracks = nextRecentlyPlayed.tracks
      }
    }
    return nextHome
  }

  /**
   * Refreshes the 6 Home playlists, dynamic Home feed, and view play stats on a background task
   * (`Dispatchers.Default`) so pull-to-refresh and Refresh button taps never block the UI thread.
   */
  fun refreshHomePlaylistsAsync() {
    homePlayStats = playStats
    viewPlayStats = playStats
    homeRefreshGeneration += 1
    if (sortOrder == MusicSortOrder.RANDOM) {
      val nextSeed = System.currentTimeMillis() + randomSortSeed + 1L
      randomSortSeed = if (nextSeed != 0L) nextSeed else 1L
    }
    val tracksSnapshot = allTracks
    val homeStatsSnapshot = homePlayStats
    val viewStatsSnapshot = viewPlayStats
    val favIdsSnapshot = favoriteIds
    val favArtistsSnapshot = favoriteArtists
    val favAlbumsSnapshot = favoriteAlbums
    val favGenresSnapshot = favoriteGenres
    val genSnapshot = homeRefreshGeneration
    val genresSnapshot = libraryGenres.takeIf { it.isNotEmpty() || tracksSnapshot.isEmpty() }
    val artistsSnapshot = libraryArtists
    val albumsSnapshot = libraryAlbums
    val userPlaylistsSnapshot = userPlaylists
    val favoritesPlaylistSnapshot = favoritesPlaylist
    val pinnedSnapshot = pinnedPlaylistIds
    val sortOrderSnapshot = sortOrder

    favoritesRecalcJob?.cancel()
    isRecalculatingInBackground = true
    favoritesRecalcJob = scope.launch(backgroundCoroutineContext) {
      try {
        val nextMostPlayed = MusicPlayerEngine.buildMostPlayedPlaylist(
          playStats = viewStatsSnapshot,
          allTracks = tracksSnapshot,
          favoriteIds = favIdsSnapshot,
          favoriteArtists = favArtistsSnapshot,
          favoriteAlbums = favAlbumsSnapshot,
          favoriteGenres = favGenresSnapshot,
        )
        ensureActive()
        val nextRecentlyPlayed = MusicPlayerEngine.buildRecentlyPlayedPlaylist(
          playStats = viewStatsSnapshot,
          allTracks = tracksSnapshot,
        )
        ensureActive()
        val nextHome = MusicPlayerEngine.generateHomePlaylists(
          allTracks = tracksSnapshot,
          playStats = homeStatsSnapshot,
          favoriteIds = favIdsSnapshot,
          favoriteArtists = favArtistsSnapshot,
          favoriteAlbums = favAlbumsSnapshot,
          favoriteGenres = favGenresSnapshot,
          refreshGeneration = genSnapshot,
          precomputedGenres = genresSnapshot,
          precomputedSortedByStats = nextMostPlayed.tracks,
        )
        ensureActive()
        val nextHomeFeed = MusicPlayerEngine.buildDynamicHomeFeed(
          allTracks = tracksSnapshot,
          generatedHomeMixes = nextHome,
          userPlaylists = userPlaylistsSnapshot,
          builtInPlaylists = listOf(favoritesPlaylistSnapshot, nextMostPlayed, nextRecentlyPlayed),
          artists = artistsSnapshot,
          albums = albumsSnapshot,
          pinnedPlaylistIds = pinnedSnapshot,
          playStats = homeStatsSnapshot,
          favoriteIds = favIdsSnapshot,
          favoriteArtists = favArtistsSnapshot,
          favoriteAlbums = favAlbumsSnapshot,
          favoriteGenres = favGenresSnapshot,
          refreshGeneration = genSnapshot,
          precomputedGenres = genresSnapshot,
        )
        ensureActive()
        if (!isReleased) {
          Snapshot.withMutableSnapshot {
            if (allTracks === tracksSnapshot) {
              mostPlayedPlaylist = nextMostPlayed
              recentlyPlayedPlaylist = nextRecentlyPlayed
              basePlaylists = listOf(favoritesPlaylist, nextMostPlayed, nextRecentlyPlayed) + userPlaylists
              if (homeRefreshGeneration == genSnapshot) {
                homePlaylistsState = nextHome
                homeFeedPlaylistsState = nextHomeFeed
              }
              if (sortOrder == sortOrderSnapshot) {
                when (sortOrderSnapshot) {
                  MusicSortOrder.MOST_PLAYED -> sortedLibraryTracks = nextMostPlayed.tracks
                  MusicSortOrder.RECENTLY_PLAYED -> sortedLibraryTracks = nextRecentlyPlayed.tracks
                  else -> {}
                }
              }
            }
            backgroundRecalculationCount += 1
            isRecalculatingInBackground = false
          }
        }
      } finally {
        if (!isReleased) {
          isRecalculatingInBackground = false
        }
      }
    }
  }

  /**
   * Delegates Favorites playlist updates, Most Played play-stats recalculation, and Home mix
   * regeneration to a background task ([backgroundCoroutineContext]) so starring a song, artist,
   * album, or genre never blocks the foreground UI thread.
   */
  private fun scheduleFavoritesAndStatsRecalculation(
    favoritesChanged: Boolean,
    mostPlayedAffected: Boolean,
  ) {
    val tracksSnapshot = allTracks
    val favIdsSnapshot = favoriteIds
    val favArtistsSnapshot = favoriteArtists
    val favAlbumsSnapshot = favoriteAlbums
    val favGenresSnapshot = favoriteGenres
    val viewStatsSnapshot = viewPlayStats
    val homeStatsSnapshot = homePlayStats
    val homeGenSnapshot = homeRefreshGeneration
    val sortOrderSnapshot = sortOrder
    val genresSnapshot = libraryGenres.takeIf { it.isNotEmpty() || tracksSnapshot.isEmpty() }
    val artistsSnapshot = libraryArtists
    val albumsSnapshot = libraryAlbums
    val userPlaylistsSnapshot = userPlaylists
    val pinnedSnapshot = pinnedPlaylistIds

    favoritesRecalcJob?.cancel()
    isRecalculatingInBackground = true
    favoritesRecalcJob = scope.launch(backgroundCoroutineContext) {
      try {
        val nextFavPlaylist = if (favoritesChanged) {
          MusicPlayerEngine.buildFavoritesPlaylist(favIdsSnapshot, tracksSnapshot)
        } else {
          null
        }
        ensureActive()
        if (nextFavPlaylist != null && !isReleased) {
          Snapshot.withMutableSnapshot {
            if (favoriteIds == favIdsSnapshot && allTracks === tracksSnapshot) {
              favoritesPlaylist = nextFavPlaylist
              basePlaylists = listOf(nextFavPlaylist, mostPlayedPlaylist, recentlyPlayedPlaylist) + userPlaylists
            }
          }
        }

        val nextMostPlayed = if (mostPlayedAffected) {
          MusicPlayerEngine.buildMostPlayedPlaylist(
            playStats = viewStatsSnapshot,
            allTracks = tracksSnapshot,
            favoriteIds = favIdsSnapshot,
            favoriteArtists = favArtistsSnapshot,
            favoriteAlbums = favAlbumsSnapshot,
            favoriteGenres = favGenresSnapshot,
          )
        } else {
          null
        }
        ensureActive()
        if (nextMostPlayed != null && !isReleased) {
          Snapshot.withMutableSnapshot {
            if (allTracks === tracksSnapshot) {
              mostPlayedPlaylist = nextMostPlayed
              basePlaylists = listOf(favoritesPlaylist, nextMostPlayed, recentlyPlayedPlaylist) + userPlaylists
              if (sortOrder == sortOrderSnapshot && sortOrderSnapshot == MusicSortOrder.MOST_PLAYED) {
                sortedLibraryTracks = nextMostPlayed.tracks
              }
            }
          }
        }

        val effectiveSortedByStats = if (homeStatsSnapshot === viewStatsSnapshot) {
          (nextMostPlayed ?: mostPlayedPlaylist).tracks.takeIf { it.size == tracksSnapshot.size }
        } else {
          null
        }
        val nextHomePlaylists = MusicPlayerEngine.generateHomePlaylists(
          allTracks = tracksSnapshot,
          playStats = homeStatsSnapshot,
          favoriteIds = favIdsSnapshot,
          favoriteArtists = favArtistsSnapshot,
          favoriteAlbums = favAlbumsSnapshot,
          favoriteGenres = favGenresSnapshot,
          refreshGeneration = homeGenSnapshot,
          precomputedGenres = genresSnapshot,
          precomputedSortedByStats = effectiveSortedByStats,
        )
        ensureActive()
        val nextHomeFeed = MusicPlayerEngine.buildDynamicHomeFeed(
          allTracks = tracksSnapshot,
          generatedHomeMixes = nextHomePlaylists,
          userPlaylists = userPlaylistsSnapshot,
          builtInPlaylists = listOf(
            nextFavPlaylist ?: favoritesPlaylist,
            nextMostPlayed ?: mostPlayedPlaylist,
            recentlyPlayedPlaylist,
          ),
          artists = artistsSnapshot,
          albums = albumsSnapshot,
          pinnedPlaylistIds = pinnedSnapshot,
          playStats = homeStatsSnapshot,
          favoriteIds = favIdsSnapshot,
          favoriteArtists = favArtistsSnapshot,
          favoriteAlbums = favAlbumsSnapshot,
          favoriteGenres = favGenresSnapshot,
          refreshGeneration = homeGenSnapshot,
          precomputedGenres = genresSnapshot,
        )
        ensureActive()
        if (!isReleased) {
          Snapshot.withMutableSnapshot {
            if (homeRefreshGeneration == homeGenSnapshot && allTracks === tracksSnapshot) {
              homePlaylistsState = nextHomePlaylists
              homeFeedPlaylistsState = nextHomeFeed
            }
            backgroundRecalculationCount += 1
            isRecalculatingInBackground = false
          }
        }
      } finally {
        if (!isReleased) {
          isRecalculatingInBackground = false
        }
      }
    }
  }

  /**
   * Delegates play-statistics playlist rebuilding (`Most Played`, `Recently Played`) and track
   * sorting (`sortedLibraryTracks`) to a background task ([backgroundCoroutineContext]).
   */
  private fun scheduleStatsAndSortRecalculation(statsChanged: Boolean) {
    val tracksSnapshot = allTracks
    val viewStatsSnapshot = viewPlayStats
    val sortOrderSnapshot = sortOrder
    val randomSeedSnapshot = randomSortSeed
    val favIdsSnapshot = favoriteIds
    val favArtistsSnapshot = favoriteArtists
    val favAlbumsSnapshot = favoriteAlbums
    val favGenresSnapshot = favoriteGenres

    statsAndSortRecalcJob?.cancel()
    isRecalculatingInBackground = true
    statsAndSortRecalcJob = scope.launch(backgroundCoroutineContext) {
      try {
        val nextMostPlayed = if (statsChanged) {
          MusicPlayerEngine.buildMostPlayedPlaylist(
            playStats = viewStatsSnapshot,
            allTracks = tracksSnapshot,
            favoriteIds = favIdsSnapshot,
            favoriteArtists = favArtistsSnapshot,
            favoriteAlbums = favAlbumsSnapshot,
            favoriteGenres = favGenresSnapshot,
          )
        } else {
          null
        }
        ensureActive()
        val nextRecentlyPlayed = if (statsChanged) {
          MusicPlayerEngine.buildRecentlyPlayedPlaylist(
            playStats = viewStatsSnapshot,
            allTracks = tracksSnapshot,
          )
        } else {
          null
        }
        ensureActive()
        val effectiveMostPlayed = nextMostPlayed ?: mostPlayedPlaylist
        val effectiveRecentlyPlayed = nextRecentlyPlayed ?: recentlyPlayedPlaylist
        val nextSorted = when (sortOrderSnapshot) {
          MusicSortOrder.MOST_PLAYED -> {
            if (effectiveMostPlayed.tracks.size == tracksSnapshot.size) {
              effectiveMostPlayed.tracks
            } else {
              MusicPlayerEngine.sortTracks(
                tracks = tracksSnapshot,
                sortOrder = sortOrderSnapshot,
                playStats = viewStatsSnapshot,
                favoriteIds = favIdsSnapshot,
                favoriteArtists = favArtistsSnapshot,
                favoriteAlbums = favAlbumsSnapshot,
                favoriteGenres = favGenresSnapshot,
              )
            }
          }
          MusicSortOrder.RECENTLY_PLAYED -> {
            if (effectiveRecentlyPlayed.tracks.size == tracksSnapshot.size) {
              effectiveRecentlyPlayed.tracks
            } else {
              MusicPlayerEngine.sortTracksByRecentlyPlayed(tracksSnapshot, viewStatsSnapshot)
            }
          }
          else -> MusicPlayerEngine.sortTracks(
            tracks = tracksSnapshot,
            sortOrder = sortOrderSnapshot,
            playStats = viewStatsSnapshot,
            favoriteIds = favIdsSnapshot,
            favoriteArtists = favArtistsSnapshot,
            favoriteAlbums = favAlbumsSnapshot,
            favoriteGenres = favGenresSnapshot,
            randomSeed = randomSeedSnapshot,
          )
        }
        ensureActive()
        if (!isReleased) {
          Snapshot.withMutableSnapshot {
            if (allTracks === tracksSnapshot) {
              if (nextMostPlayed != null) mostPlayedPlaylist = nextMostPlayed
              if (nextRecentlyPlayed != null) recentlyPlayedPlaylist = nextRecentlyPlayed
              if (nextMostPlayed != null || nextRecentlyPlayed != null) {
                basePlaylists = listOf(favoritesPlaylist, effectiveMostPlayed, effectiveRecentlyPlayed) + userPlaylists
              }
              if (sortOrder == sortOrderSnapshot) {
                sortedLibraryTracks = nextSorted
              }
            }
            backgroundRecalculationCount += 1
            isRecalculatingInBackground = false
          }
        }
      } finally {
        if (!isReleased) {
          isRecalculatingInBackground = false
        }
      }
    }
  }

  private data class ComputedLibraryState(
    val tracks: List<MusicTrack>,
    val artists: List<MusicArtist>,
    val albums: List<MusicAlbum>,
    val genres: List<MusicGenre>,
    val favorites: MusicPlaylist,
    val mostPlayed: MusicPlaylist,
    val recentlyPlayed: MusicPlaylist,
    val savedPlaylists: List<MusicPlaylist>,
    val sortedTracks: List<MusicTrack>,
    val homeMixes: List<MusicPlaylist>,
    val homeFeed: List<MusicPlaylist>,
  )

  private fun computeFullLibraryState(
    tracks: List<MusicTrack>,
    viewStats: Map<String, TrackPlayStats> = viewPlayStats,
    homeStats: Map<String, TrackPlayStats> = homePlayStats,
    favIds: Set<String> = favoriteIds,
    favArtists: Set<String> = favoriteArtists,
    favAlbums: Set<String> = favoriteAlbums,
    favGenres: Set<String> = favoriteGenres,
    savedEntries: List<SavedPlaylistEntry> = savedPlaylistEntries,
    pinnedIds: List<String> = pinnedPlaylistIds,
    order: MusicSortOrder = sortOrder,
    homeGen: Int = homeRefreshGeneration,
    randomSeed: Long = randomSortSeed,
  ): ComputedLibraryState {
    val artists = MusicPlayerEngine.buildArtists(tracks)
    val albums = MusicPlayerEngine.buildAlbums(tracks)
    val genres = MusicPlayerEngine.buildGenres(tracks)
    val favPlaylist = MusicPlayerEngine.buildFavoritesPlaylist(favIds, tracks)
    val mostPlayed = MusicPlayerEngine.buildMostPlayedPlaylist(
      playStats = viewStats,
      allTracks = tracks,
      favoriteIds = favIds,
      favoriteArtists = favArtists,
      favoriteAlbums = favAlbums,
      favoriteGenres = favGenres,
    )
    val recentlyPlayed = MusicPlayerEngine.buildRecentlyPlayedPlaylist(viewStats, tracks)
    val resolvedUserPlaylists = MusicPlayerEngine.buildPlaylists(savedEntries, tracks)
    val sorted = when (order) {
      MusicSortOrder.MOST_PLAYED -> mostPlayed.tracks
      MusicSortOrder.RECENTLY_PLAYED -> recentlyPlayed.tracks
      else -> MusicPlayerEngine.sortTracks(
        tracks = tracks,
        sortOrder = order,
        playStats = viewStats,
        favoriteIds = favIds,
        favoriteArtists = favArtists,
        favoriteAlbums = favAlbums,
        favoriteGenres = favGenres,
        randomSeed = randomSeed,
      )
    }
    val homeMixes = MusicPlayerEngine.generateHomePlaylists(
      allTracks = tracks,
      playStats = homeStats,
      favoriteIds = favIds,
      favoriteArtists = favArtists,
      favoriteAlbums = favAlbums,
      favoriteGenres = favGenres,
      refreshGeneration = homeGen,
      precomputedGenres = genres,
      precomputedSortedByStats = if (homeStats === viewStats) mostPlayed.tracks else null,
    )
    val homeFeed = MusicPlayerEngine.buildDynamicHomeFeed(
      allTracks = tracks,
      generatedHomeMixes = homeMixes,
      userPlaylists = resolvedUserPlaylists,
      builtInPlaylists = listOf(favPlaylist, mostPlayed, recentlyPlayed),
      artists = artists,
      albums = albums,
      pinnedPlaylistIds = pinnedIds,
      playStats = homeStats,
      favoriteIds = favIds,
      favoriteArtists = favArtists,
      favoriteAlbums = favAlbums,
      favoriteGenres = favGenres,
      refreshGeneration = homeGen,
      precomputedGenres = genres,
    )
    return ComputedLibraryState(
      tracks = tracks,
      artists = artists,
      albums = albums,
      genres = genres,
      favorites = favPlaylist,
      mostPlayed = mostPlayed,
      recentlyPlayed = recentlyPlayed,
      savedPlaylists = resolvedUserPlaylists,
      sortedTracks = sorted,
      homeMixes = homeMixes,
      homeFeed = homeFeed,
    )
  }

  private fun applyComputedLibraryState(computed: ComputedLibraryState) {
    Snapshot.withMutableSnapshot {
      libraryArtists = computed.artists
      libraryAlbums = computed.albums
      libraryGenres = computed.genres
      favoritesPlaylist = computed.favorites
      mostPlayedPlaylist = computed.mostPlayed
      recentlyPlayedPlaylist = computed.recentlyPlayed
      userPlaylists = computed.savedPlaylists
      basePlaylists = listOf(computed.favorites, computed.mostPlayed, computed.recentlyPlayed) + computed.savedPlaylists
      sortedLibraryTracks = computed.sortedTracks
      homePlaylistsState = computed.homeMixes
      homeFeedPlaylistsState = computed.homeFeed
    }
  }

  private fun refreshLibraryDerivedStateAfterMutation(tracks: List<MusicTrack>) {
    if (tracks.size <= 100) {
      applyComputedLibraryState(computeFullLibraryState(tracks))
    } else {
      val tracksSnapshot = tracks
      val viewStatsSnapshot = viewPlayStats
      val homeStatsSnapshot = homePlayStats
      val favIdsSnapshot = favoriteIds
      val favArtistsSnapshot = favoriteArtists
      val favAlbumsSnapshot = favoriteAlbums
      val favGenresSnapshot = favoriteGenres
      val savedSnapshot = savedPlaylistEntries
      val pinnedSnapshot = pinnedPlaylistIds
      val orderSnapshot = sortOrder
      val homeGenSnapshot = homeRefreshGeneration
      val randomSeedSnapshot = randomSortSeed
      libraryRebuildJob?.cancel()
      isRecalculatingInBackground = true
      libraryRebuildJob = scope.launch(backgroundCoroutineContext) {
        try {
          val computed = computeFullLibraryState(
            tracks = tracksSnapshot,
            viewStats = viewStatsSnapshot,
            homeStats = homeStatsSnapshot,
            favIds = favIdsSnapshot,
            favArtists = favArtistsSnapshot,
            favAlbums = favAlbumsSnapshot,
            favGenres = favGenresSnapshot,
            savedEntries = savedSnapshot,
            pinnedIds = pinnedSnapshot,
            order = orderSnapshot,
            homeGen = homeGenSnapshot,
            randomSeed = randomSeedSnapshot,
          )
          ensureActive()
          if (!isReleased && allTracks === tracksSnapshot) {
            applyComputedLibraryState(computed)
            backgroundRecalculationCount += 1
          }
        } finally {
          if (!isReleased) {
            isRecalculatingInBackground = false
          }
        }
      }
    }
  }

  /**
   * Suspends until all pending background favorite, play-stats, playlist, and persistence tasks complete.
   */
  suspend fun awaitBackgroundRecalculations() {
    favoritesRecalcJob?.join()
    statsAndSortRecalcJob?.join()
    libraryRebuildJob?.join()
    prefsPersistJob?.join()
    playStatsPersistJob?.join()
    mediaControlSyncJob?.join()
  }

  fun updateSavedPlaylists(next: List<SavedPlaylistEntry>) {
    savedPlaylistEntries = next
    val validUserIds = next.mapTo(HashSet(next.size)) { it.id }
    val prunedPinned = pinnedPlaylistIds.filter { id ->
      MusicPlayerEngine.isProtectedPlaylistId(id) || id in validUserIds
    }
    if (prunedPinned != pinnedPlaylistIds) {
      pinnedPlaylistIds = prunedPinned
      if (!isReleased) {
        prefs?.edit()?.putString(
          PREF_KEY_MUSIC_PINNED_PLAYLISTS,
          MusicPlayerEngine.serializePinnedPlaylistIds(prunedPinned),
        )?.apply()
      }
    }
    if (!isReleased) {
      prefs?.edit()?.putString(PREF_KEY_MUSIC_PLAYLISTS, MusicPlayerEngine.serializePlaylists(next))?.apply()
    }
    val tracksSnapshot = allTracks
    if (tracksSnapshot.size <= 100) {
      val resolved = MusicPlayerEngine.buildPlaylists(next, tracksSnapshot)
      val nextFeed = MusicPlayerEngine.buildDynamicHomeFeed(
        allTracks = tracksSnapshot,
        generatedHomeMixes = homePlaylistsState,
        userPlaylists = resolved,
        builtInPlaylists = listOf(favoritesPlaylist, mostPlayedPlaylist, recentlyPlayedPlaylist),
        artists = libraryArtists,
        albums = libraryAlbums,
        pinnedPlaylistIds = prunedPinned,
        playStats = homePlayStats,
        favoriteIds = favoriteIds,
        favoriteArtists = favoriteArtists,
        favoriteAlbums = favoriteAlbums,
        favoriteGenres = favoriteGenres,
        refreshGeneration = homeRefreshGeneration,
        precomputedGenres = libraryGenres.takeIf { it.isNotEmpty() || tracksSnapshot.isEmpty() },
      )
      Snapshot.withMutableSnapshot {
        userPlaylists = resolved
        basePlaylists = listOf(favoritesPlaylist, mostPlayedPlaylist, recentlyPlayedPlaylist) + resolved
        homeFeedPlaylistsState = nextFeed
      }
    } else {
      val artistsSnapshot = libraryArtists
      val albumsSnapshot = libraryAlbums
      val genresSnapshot = libraryGenres.takeIf { it.isNotEmpty() || tracksSnapshot.isEmpty() }
      val homeMixesSnapshot = homePlaylistsState
      val favsSnapshot = favoritesPlaylist
      val mostSnapshot = mostPlayedPlaylist
      val recentSnapshot = recentlyPlayedPlaylist
      val statsSnapshot = homePlayStats
      val favIdsSnapshot = favoriteIds
      val favArtistsSnapshot = favoriteArtists
      val favAlbumsSnapshot = favoriteAlbums
      val favGenresSnapshot = favoriteGenres
      val genSnapshot = homeRefreshGeneration
      scope.launch(backgroundCoroutineContext) {
        val resolved = MusicPlayerEngine.buildPlaylists(next, tracksSnapshot)
        val nextFeed = MusicPlayerEngine.buildDynamicHomeFeed(
          allTracks = tracksSnapshot,
          generatedHomeMixes = homeMixesSnapshot,
          userPlaylists = resolved,
          builtInPlaylists = listOf(favsSnapshot, mostSnapshot, recentSnapshot),
          artists = artistsSnapshot,
          albums = albumsSnapshot,
          pinnedPlaylistIds = prunedPinned,
          playStats = statsSnapshot,
          favoriteIds = favIdsSnapshot,
          favoriteArtists = favArtistsSnapshot,
          favoriteAlbums = favAlbumsSnapshot,
          favoriteGenres = favGenresSnapshot,
          refreshGeneration = genSnapshot,
          precomputedGenres = genresSnapshot,
        )
        if (!isReleased && savedPlaylistEntries === next && allTracks === tracksSnapshot) {
          Snapshot.withMutableSnapshot {
            userPlaylists = resolved
            basePlaylists = listOf(favoritesPlaylist, mostPlayedPlaylist, recentlyPlayedPlaylist) + resolved
            homeFeedPlaylistsState = nextFeed
          }
        }
      }
    }
  }

  fun saveQueueAsPlaylist(name: String, tracksToSave: List<MusicTrack>) {
    val trimmedName = name.trim().ifEmpty { "Playlist ${savedPlaylistEntries.size + 1}" }
    val trackIds = tracksToSave.map { it.id }
    if (trackIds.isEmpty()) return
    val newEntry = SavedPlaylistEntry(
      id = "playlist_${System.currentTimeMillis()}_${savedPlaylistEntries.size + 1}",
      name = trimmedName,
      trackIds = trackIds,
      createdAtMs = System.currentTimeMillis(),
    )
    updateSavedPlaylists(listOf(newEntry) + savedPlaylistEntries)
  }

  fun deletePlaylist(playlistId: String): Boolean {
    if (MusicPlayerEngine.isProtectedPlaylistId(playlistId)) return false
    val updated = savedPlaylistEntries.filterNot { it.id == playlistId }
    if (updated.size == savedPlaylistEntries.size) return false
    updateSavedPlaylists(updated)
    return true
  }

  fun renamePlaylist(playlistId: String, newName: String): Boolean {
    if (MusicPlayerEngine.isProtectedPlaylistId(playlistId)) return false
    val trimmed = newName.trim()
    if (trimmed.isEmpty()) return false
    var changed = false
    val updated = savedPlaylistEntries.map { entry ->
      if (entry.id == playlistId) {
        changed = true
        entry.copy(name = trimmed)
      } else {
        entry
      }
    }
    if (changed) {
      updateSavedPlaylists(updated)
    }
    return changed
  }

  fun addTracksToPlaylist(playlistId: String, tracks: List<MusicTrack>): Boolean {
    if (playlistId in MusicPlayerEngine.BUILT_IN_PLAYLIST_IDS || tracks.isEmpty()) return false
    val idsToAdd = tracks.map { it.id }
    var changed = false
    val updated = savedPlaylistEntries.map { entry ->
      if (entry.id == playlistId) {
        changed = true
        entry.copy(trackIds = (entry.trackIds + idsToAdd).distinct())
      } else {
        entry
      }
    }
    if (changed) {
      updateSavedPlaylists(updated)
    }
    return changed
  }

  fun removeTrackFromPlaylist(playlistId: String, trackId: String): Boolean {
    if (playlistId in MusicPlayerEngine.BUILT_IN_PLAYLIST_IDS) return false
    var changed = false
    val updated = savedPlaylistEntries.map { entry ->
      if (entry.id == playlistId && trackId in entry.trackIds) {
        changed = true
        entry.copy(trackIds = entry.trackIds.filterNot { it == trackId })
      } else {
        entry
      }
    }
    if (changed) {
      updateSavedPlaylists(updated)
    }
    return changed
  }

  // Search state
  var isSearchActive by mutableStateOf(false)
  var searchQuery by mutableStateOf("")

  // Drill-down selection state
  var selectedArtistName by mutableStateOf<String?>(null)
  var selectedAlbumKey by mutableStateOf<String?>(null)
  var selectedGenreName by mutableStateOf<String?>(null)
  var selectedPlaylistId by mutableStateOf<String?>(null)

  fun clearDrillDown() {
    syncViewPlayStatsSnapshot()
    selectedArtistName = null
    selectedAlbumKey = null
    selectedGenreName = null
    selectedPlaylistId = null
  }

  fun navigateToArtist(artistName: String) {
    if (artistName.isBlank()) return
    clearDrillDown()
    selectedTab = MusicLibraryTab.ARTISTS
    selectedArtistName = artistName
  }

  fun navigateToAlbum(albumKey: String) {
    if (albumKey.isBlank()) return
    clearDrillDown()
    selectedTab = MusicLibraryTab.ALBUMS
    selectedAlbumKey = albumKey
  }

  fun navigateToGenre(genreName: String) {
    val normalized = genreName.trim().ifEmpty { return }
    clearDrillDown()
    selectedCustomFolderPath = null
    selectedTab = MusicLibraryTab.GENRES
    selectedGenreName = libraryGenres.find { it.name.trim().equals(normalized, ignoreCase = true) }?.name ?: normalized
  }

  // Library Tracks & Playback Queue State
  var allTracks by mutableStateOf<List<MusicTrack>>(emptyList())
  var unshuffledQueue by mutableStateOf<List<MusicTrack>>(emptyList())
    internal set
  var playbackQueue by mutableStateOf<List<MusicTrack>>(emptyList())
  var currentQueueIndex by mutableIntStateOf(0)

  val currentTrack: MusicTrack?
    get() = playbackQueue.getOrNull(
      currentQueueIndex.coerceIn(0, maxOf(0, playbackQueue.size - 1))
    )

  var activePalette by mutableStateOf(MusicPlayerEngine.resolveTrackPalette(null))
    internal set
  private var lastSyncedPaletteTrackId: String? = null

  var isPlaying by mutableStateOf(false)
  var isPlayerExpanded by mutableStateOf(initialPlayerExpanded)
  var initialQueueExpandedState by mutableStateOf(initialQueueExpanded)
  var currentPositionMs by mutableLongStateOf(0L)
  var trackDurationMs by mutableLongStateOf(15_000L)
  var isDraggingSeek by mutableStateOf(false)
  var dragSeekFraction by mutableFloatStateOf(0f)

  // Speed & Sleep Timer & Sheet state
  var playbackSpeed by mutableFloatStateOf(1.0f)
  var sleepTimerPreset by mutableStateOf(SleepTimerPreset.OFF)
  var sleepRemainingMs by mutableLongStateOf(0L)
  var showQueueSheet by mutableStateOf(false)

  internal var lastCountedPlayTrackId: String? = null

  var isLoadingLibrary by mutableStateOf(false)
    internal set

  var isRescanningLibrary by mutableStateOf(false)
    internal set

  var libraryRescanGeneration by mutableIntStateOf(0)
    internal set

  private var activeLibraryScanToken: Int = 0

  // Existing Sidecar Lyrics Cache & On-Demand Whisper Generation State
  var trackLyricsMap by mutableStateOf<Map<String, MusicLyricsDocument>>(emptyMap())
    internal set

  var isIndexingLyrics by mutableStateOf(false)
    internal set

  var lyricsIndexedCount by mutableIntStateOf(0)
    internal set

  var lyricsTotalToIndex by mutableIntStateOf(0)
    internal set

  var transcribingTrackIds by mutableStateOf<Set<String>>(emptySet())
    internal set

  /**
   * Returns the parsed [MusicLyricsDocument] for [track] if available in memory or on disk.
   */
  fun getLyricsForTrack(track: MusicTrack? = currentTrack): MusicLyricsDocument? {
    if (track == null) return null
    trackLyricsMap[track.id]?.let { return it }
    return MusicPlayerEngine.loadExistingLyricsForTrack(track)
  }

  /**
   * Suspends until any active background sidecar lyrics scan completes.
   */
  suspend fun awaitLyricsIndexing() {
    lyricsIndexJob?.join()
  }

  /**
   * Suspends until any active on-demand Whisper lyric generation jobs complete.
   */
  suspend fun awaitLyricsGeneration() {
    while (true) {
      val activeJobs = lyricsGenerationJobs.values.toList()
      if (activeJobs.isEmpty()) break
      activeJobs.forEach { it.join() }
    }
  }

  /**
   * Launches lightweight background scanning of existing `.lrc`/`.srt` sidecar files for local
   * tracks in [tracksToIndex] without invoking Whisper transcription.
   */
  fun startBackgroundLyricsIndexing(tracksToIndex: List<MusicTrack> = allTracks) {
    if (isInspection || isReleased) return
    val localTracks = tracksToIndex.filter { !it.isSampleTrack && it.file != null }
    if (localTracks.isEmpty()) {
      lyricsIndexJob?.cancel()
      isIndexingLyrics = false
      lyricsIndexedCount = 0
      lyricsTotalToIndex = 0
      return
    }
    lyricsIndexJob?.cancel()
    isIndexingLyrics = true
    lyricsIndexJob = scope.launch {
      try {
        val indexed = MusicPlayerEngine.indexTrackLyricsInBackground(
          tracks = localTracks,
        )
        if (!isReleased) {
          Snapshot.withMutableSnapshot {
            if (indexed.isNotEmpty() || trackLyricsMap.isNotEmpty()) {
              trackLyricsMap = trackLyricsMap + indexed
            }
            lyricsIndexedCount = indexed.size
            lyricsTotalToIndex = indexed.size
            isIndexingLyrics = false
          }
        }
      } catch (_: kotlinx.coroutines.CancellationException) {
        throw kotlinx.coroutines.CancellationException()
      } catch (_: Throwable) {
        // Ignore unexpected indexing errors so playback and library browsing are unaffected
      } finally {
        if (!isReleased) {
          isIndexingLyrics = false
        }
      }
    }
  }

  /**
   * Generates (or regenerates when [overwriteExisting] is `true`) `.lrc` lyrics for a single [track]
   * on demand on a background thread and updates [trackLyricsMap] when finished.
   */
  fun generateLyricsForTrackAsync(
    track: MusicTrack,
    overwriteExisting: Boolean = false,
  ) {
    if (isInspection || isReleased || track.isSampleTrack || track.file == null) return
    if (track.id in transcribingTrackIds) return
    transcribingTrackIds = transcribingTrackIds + track.id
    val job = scope.launch {
      try {
        val doc = BackgroundProcessManager.runTask(
          context = appContext,
          taskId = "music_lyrics_gen_${track.id}",
          tool = Tool.MUSIC,
          title = "Transcribing lyrics",
          detail = if (track.artist.isNotBlank()) "${track.title} — ${track.artist}" else track.title,
          onCancel = { lyricsGenerationJobs[track.id]?.cancel() },
        ) {
          MusicPlayerEngine.generateSidecarLyricsForTrack(
            track = track,
            context = appContext,
            overwriteExisting = overwriteExisting,
          )
        }
        if (doc != null && !isReleased) {
          trackLyricsMap = trackLyricsMap + (track.id to doc)
        }
      } finally {
        lyricsGenerationJobs.remove(track.id)
        if (!isReleased) {
          transcribingTrackIds = transcribingTrackIds - track.id
        }
      }
    }
    if (job.isActive) {
      lyricsGenerationJobs[track.id] = job
    }
  }

  /**
   * Saves user-edited [lines] to [track]'s sidecar `.lrc` / `.srt` file and immediately updates
   * [trackLyricsMap].
   */
  fun saveEditedLyricsForTrack(
    track: MusicTrack,
    lines: List<MusicLyricLine>,
  ): MusicLyricsDocument? {
    if (isInspection || isReleased || track.isSampleTrack || track.file == null) return null
    val existingSourceFile = trackLyricsMap[track.id]?.sourceFile
    val updated = MusicPlayerEngine.saveEditedLyricsForTrack(
      track = track,
      lines = lines,
      existingSourceFile = existingSourceFile,
    )
    if (updated != null && !isReleased) {
      trackLyricsMap = trackLyricsMap + (track.id to updated)
    }
    return updated
  }

  var hasFullFilesPermission by mutableStateOf(
    !isInspection && appContext != null && MusicPlayerEngine.hasFullFilesPermission(appContext)
  )
    internal set

  fun syncFullFilesPermissionState() {
    if (isInspection || appContext == null) return
    val current = MusicPlayerEngine.hasFullFilesPermission(appContext)
    if (current != hasFullFilesPermission) {
      hasFullFilesPermission = current
      if (isMusicFolderGranted) {
        reloadLibraryTracksForGrantedFolders()
      }
    }
  }

  private fun resolveAdditionalCustomFolderDirectories(): List<File> =
    customFolders.map { MusicPlayerEngine.resolveDirectoryForFolder(it) }

  init {
    if (!isInspection && cacheDir != null) {
      val indexFile = appContext?.let { MusicPlayerEngine.getDefaultIndexCacheFile(it) }
      MusicPlayerEngine.configureDiskCache(cacheDir, indexFile)
    }
    val includeSamples = prefs?.getBoolean(PREF_KEY_MUSIC_INCLUDE_SAMPLES, false) ?: false
    val additionalDirs = resolveAdditionalCustomFolderDirectories()
    val initialLoaded = when {
      initialTracks != null -> initialTracks
      isInspection -> MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS
      !isMusicFolderGranted -> emptyList()
      appContext != null -> MusicPlayerEngine.getCachedLibraryTracks(
        initialDirectory = initialDirectory,
        includeSamples = includeSamples,
        additionalDirectories = additionalDirs,
        hasFullFilesPermission = hasFullFilesPermission,
      ) ?: emptyList()
      else -> MusicPlayerEngine.getCachedLibraryTracks(
        initialDirectory = initialDirectory,
        includeSamples = includeSamples,
        additionalDirectories = additionalDirs,
        hasFullFilesPermission = hasFullFilesPermission,
      ) ?: MusicPlayerEngine.loadLibraryTracks(
        initialDirectory = initialDirectory,
        includeSamples = includeSamples,
        inspectMetadataRetriever = false,
        deferAlbumArt = true,
        additionalDirectories = additionalDirs,
        hasFullFilesPermission = hasFullFilesPermission,
      )
    }
    allTracks = initialLoaded
    refreshLibraryDerivedStateAfterMutation(initialLoaded)
    if ((initialPlayerExpanded || initialQueueExpanded) && initialLoaded.isNotEmpty() && MusicPlayerEngine.externalSystemMediaInfo == null) {
      unshuffledQueue = initialLoaded
      playbackQueue = initialLoaded
      currentQueueIndex = 0
    } else {
      unshuffledQueue = emptyList()
      playbackQueue = emptyList()
      currentQueueIndex = 0
    }
    trackDurationMs = currentTrack?.durationMs?.coerceAtLeast(1000L) ?: 15_000L
    MusicPlayerEngine.activeSessionState = this
    initSystemAudioAndMediaControls()
    prepareAndSyncMediaPlayer(forceRestart = false)
    if (isMusicFolderGranted) {
      startAsyncLibraryLoadAndArtworkPrefetch()
      if ((initialTracks != null || appContext == null) && initialLoaded.any { !it.isSampleTrack && it.file != null }) {
        startBackgroundLyricsIndexing(initialLoaded)
      }
    }
  }

  /**
   * Triggers a library rescan of granted music folders and custom folders to pick up
   * newly added, modified, or removed audio files.
   */
  fun rescanLibrary() {
    if (isInspection || !isMusicFolderGranted) return
    libraryRescanGeneration += 1
    if (appContext != null) {
      hasFullFilesPermission = MusicPlayerEngine.hasFullFilesPermission(appContext)
    }
    reloadLibraryTracksForGrantedFolders(isUserRescan = true)
  }

  private fun reloadLibraryTracksForGrantedFolders(isUserRescan: Boolean = false) {
    if (!isMusicFolderGranted) return
    val includeSamples = prefs?.getBoolean(PREF_KEY_MUSIC_INCLUDE_SAMPLES, false) ?: false
    val additionalDirs = resolveAdditionalCustomFolderDirectories()
    val explicitTracks = configuredInitialTracks
    if (explicitTracks != null) {
      val extraTracks = if (additionalDirs.isNotEmpty()) {
        MusicPlayerEngine.scanMusicDirectories(
          directories = additionalDirs,
          inspectMetadataRetriever = false,
          deferAlbumArt = true,
        )
      } else {
        emptyList()
      }
      val combined = (explicitTracks + extraTracks).distinctBy { it.id }
      applyLoadedLibraryTracks(combined)
      startBackgroundLyricsIndexing(combined)
      return
    }
    if (appContext == null) {
      val loaded = MusicPlayerEngine.loadLibraryTracks(
        initialDirectory = configuredInitialDirectory,
        includeSamples = includeSamples,
        inspectMetadataRetriever = false,
        deferAlbumArt = true,
        additionalDirectories = additionalDirs,
        hasFullFilesPermission = hasFullFilesPermission,
      )
      applyLoadedLibraryTracks(loaded)
      startBackgroundLyricsIndexing(loaded)
    } else {
      startAsyncLibraryLoadAndArtworkPrefetch(isUserRescan = isUserRescan)
    }
  }

  /**
   * Opens the full expanded music player sheet, ensuring a track is queued if the library has tracks.
   */
  fun expandFullPlayer() {
    showQueueSheet = false
    isPlayerExpanded = true
    if (currentTrack == null && allTracks.isNotEmpty() && MusicPlayerEngine.externalSystemMediaInfo == null) {
      unshuffledQueue = allTracks
      playbackQueue = allTracks
      currentQueueIndex = 0
      trackDurationMs = currentTrack?.durationMs?.coerceAtLeast(1000L) ?: 15_000L
      prepareAndSyncMediaPlayer(forceRestart = false)
    }
  }

  internal fun syncConfiguration(
    initialDirectory: File?,
    initialTracks: List<MusicTrack>?,
    initialTab: MusicLibraryTab?,
    initialViewMode: MusicViewMode?,
    initialPlayerExpanded: Boolean,
    initialQueueExpanded: Boolean,
  ) {
    if (initialTab != null && initialTab != configuredInitialTab) {
      configuredInitialTab = initialTab
      selectedTab = initialTab
      syncSortOrderWithCurrentScope()
    }
    if (initialViewMode != null && initialViewMode != configuredInitialViewMode) {
      configuredInitialViewMode = initialViewMode
      viewMode = initialViewMode
    }
    if (initialPlayerExpanded) {
      configuredInitialPlayerExpanded = true
      expandFullPlayer()
    } else if (initialPlayerExpanded != configuredInitialPlayerExpanded) {
      configuredInitialPlayerExpanded = initialPlayerExpanded
    }
    if (initialQueueExpanded != configuredInitialQueueExpanded) {
      configuredInitialQueueExpanded = initialQueueExpanded
      initialQueueExpandedState = initialQueueExpanded
    }

    val tracksChanged = initialTracks != null && initialTracks != configuredInitialTracks
    val dirChanged = initialDirectory != configuredInitialDirectory
    if (tracksChanged || dirChanged) {
      configuredInitialTracks = initialTracks ?: configuredInitialTracks
      configuredInitialDirectory = initialDirectory
      val includeSamples = prefs?.getBoolean(PREF_KEY_MUSIC_INCLUDE_SAMPLES, false) ?: false
      val additionalDirs = resolveAdditionalCustomFolderDirectories()
      val reloaded = when {
        initialTracks != null -> initialTracks
        !isMusicFolderGranted -> emptyList()
        appContext != null -> MusicPlayerEngine.getCachedLibraryTracks(
          initialDirectory = initialDirectory,
          includeSamples = includeSamples,
          additionalDirectories = additionalDirs,
          hasFullFilesPermission = hasFullFilesPermission,
        ) ?: allTracks
        else -> MusicPlayerEngine.getCachedLibraryTracks(
          initialDirectory = initialDirectory,
          includeSamples = includeSamples,
          additionalDirectories = additionalDirs,
          hasFullFilesPermission = hasFullFilesPermission,
        ) ?: MusicPlayerEngine.loadLibraryTracks(
          initialDirectory = initialDirectory,
          includeSamples = includeSamples,
          inspectMetadataRetriever = false,
          deferAlbumArt = true,
          additionalDirectories = additionalDirs,
          hasFullFilesPermission = hasFullFilesPermission,
        )
      }
      val activeId = currentTrack?.id
      allTracks = reloaded
      refreshLibraryDerivedStateAfterMutation(reloaded)
      val byId = reloaded.associateBy { it.id }
      if (unshuffledQueue.isNotEmpty()) {
        unshuffledQueue = unshuffledQueue.mapNotNull { existing -> byId[existing.id] ?: existing }
      }
      if (playbackQueue.isNotEmpty()) {
        playbackQueue = playbackQueue.mapNotNull { existing -> byId[existing.id] ?: existing }
        val idx = if (activeId != null) playbackQueue.indexOfFirst { it.id == activeId } else 0
        currentQueueIndex = idx.coerceAtLeast(0)
        prepareAndSyncMediaPlayer(forceRestart = false)
      }
      if (isMusicFolderGranted) {
        startAsyncLibraryLoadAndArtworkPrefetch()
        if (initialTracks != null && reloaded.any { !it.isSampleTrack && it.file != null }) {
          startBackgroundLyricsIndexing(reloaded)
        }
      }
    }
  }

  private fun applyLoadedLibraryTracks(
    loaded: List<MusicTrack>,
    precomputedState: ComputedLibraryState? = null,
  ) {
    val prevTrack = currentTrack
    val prevTrackId = prevTrack?.id
    val activeId = playbackQueue.getOrNull(currentQueueIndex)?.id
    if (allTracks != loaded) {
      allTracks = loaded
    }
    if (precomputedState != null) {
      applyComputedLibraryState(precomputedState)
    } else {
      refreshLibraryDerivedStateAfterMutation(loaded)
    }
    val byId = loaded.associateBy { it.id }
    if (unshuffledQueue.isNotEmpty()) {
      unshuffledQueue = unshuffledQueue.map { existing -> byId[existing.id] ?: existing }
    }
    if (playbackQueue.isNotEmpty()) {
      playbackQueue = playbackQueue.map { existing -> byId[existing.id] ?: existing }
    }
    if (activeId != null) {
      val newIdx = playbackQueue.indexOfFirst { it.id == activeId }
      if (newIdx >= 0) {
        currentQueueIndex = newIdx
      }
    } else if ((isPlayerExpanded || configuredInitialPlayerExpanded) && playbackQueue.isEmpty() && loaded.isNotEmpty() && MusicPlayerEngine.externalSystemMediaInfo == null) {
      unshuffledQueue = loaded
      playbackQueue = loaded
      currentQueueIndex = 0
    }
    val newTrack = currentTrack
    if (newTrack != null && (newTrack.id != prevTrackId || mediaPlayer == null)) {
      trackDurationMs = newTrack.durationMs.coerceAtLeast(1000L)
      prepareAndSyncMediaPlayer(forceRestart = false)
    } else if (newTrack != null && prevTrack != null && (
        newTrack.album != prevTrack.album ||
          newTrack.artist != prevTrack.artist ||
          newTrack.artworkPrimaryRgb != prevTrack.artworkPrimaryRgb
        )
    ) {
      syncActiveTrackPalette(force = true)
    }
  }

  private fun startAsyncLibraryLoadAndArtworkPrefetch(isUserRescan: Boolean = false) {
    if (isInspection || appContext == null || !isMusicFolderGranted) return
    val fullFilesGranted = MusicPlayerEngine.hasFullFilesPermission(appContext)
    hasFullFilesPermission = fullFilesGranted
    val scanToken = ++activeLibraryScanToken
    if (isUserRescan) {
      isRescanningLibrary = true
    }
    libraryLoadJob?.cancel()
    libraryLoadJob = scope.launch {
      BackgroundProcessManager.runTask(
        context = appContext,
        taskId = "music_library_indexing",
        tool = Tool.MUSIC,
        title = "Indexing music library",
        detail = "Scanning audio files & metadata...",
        onCancel = { libraryLoadJob?.cancel() },
      ) { taskHandle ->
        val explicitTracks = configuredInitialTracks
        val additionalDirs = resolveAdditionalCustomFolderDirectories()
        if (explicitTracks == null) {
          isLoadingLibrary = allTracks.isEmpty()
          try {
            val includeSamples = prefs?.getBoolean(PREF_KEY_MUSIC_INCLUDE_SAMPLES, false) ?: false
            val indexFile = MusicPlayerEngine.getDefaultIndexCacheFile(appContext)
            withContext(Dispatchers.IO) {
              MusicPlayerEngine.loadTrackIndexCacheFromDisk(indexFile)
            }
            // Fast pass: uses persisted disk index cache entries for unchanged files without blocking on MediaMetadataRetriever
            if (allTracks.isEmpty()) {
              val fastLoaded = MusicPlayerEngine.loadLibraryTracksAsync(
                initialDirectory = configuredInitialDirectory,
                includeSamples = includeSamples,
                inspectMetadataRetriever = false,
                deferAlbumArt = true,
                additionalDirectories = additionalDirs,
                hasFullFilesPermission = fullFilesGranted,
              )
              if (fastLoaded.isNotEmpty()) {
                val fastComputed = withContext(backgroundCoroutineContext) {
                  computeFullLibraryState(fastLoaded)
                }
                applyLoadedLibraryTracks(fastLoaded, fastComputed)
                isLoadingLibrary = false
              }
            }
            // Full background pass: inspects only new/modified files and saves updated index to disk
            val loaded = MusicPlayerEngine.loadLibraryTracksAsync(
              initialDirectory = configuredInitialDirectory,
              includeSamples = includeSamples,
              inspectMetadataRetriever = true,
              deferAlbumArt = true,
              additionalDirectories = additionalDirs,
              hasFullFilesPermission = fullFilesGranted,
            )
            val fullComputed = withContext(backgroundCoroutineContext) {
              computeFullLibraryState(loaded)
            }
            applyLoadedLibraryTracks(loaded, fullComputed)
          } finally {
            isLoadingLibrary = false
            if (activeLibraryScanToken == scanToken) {
              isRescanningLibrary = false
            }
          }
        } else if (activeLibraryScanToken == scanToken) {
          isRescanningLibrary = false
        }
        val tracksToPrefetch = allTracks
        if (tracksToPrefetch.isNotEmpty()) {
          try {
            taskHandle.update(
              detail = "Caching album artwork (0 / ${tracksToPrefetch.size})",
              progress = 0,
              maxProgress = tracksToPrefetch.size,
            )
            MusicPlayerEngine.prefetchAlbumArt(tracksToPrefetch, sizePx = 240) { done, total ->
              taskHandle.update(
                detail = "Caching album artwork ($done / $total)",
                progress = done,
                maxProgress = total,
              )
            }
            val syncedTracks = MusicPlayerEngine.syncTracksWithExtractedPalettes(allTracks)
            if (syncedTracks !== allTracks) {
              val syncedComputed = withContext(backgroundCoroutineContext) {
                computeFullLibraryState(syncedTracks)
              }
              applyLoadedLibraryTracks(syncedTracks, syncedComputed)
              withContext(Dispatchers.IO) {
                val indexFile = MusicPlayerEngine.getDefaultIndexCacheFile(appContext)
                MusicPlayerEngine.saveTrackIndexCacheToDisk(
                  cacheFile = indexFile,
                  tracks = syncedTracks.filter { !it.isSampleTrack && it.file != null },
                )
              }
            }
            if (currentTrack != null) {
              syncActiveTrackPalette(force = true)
            }
          } catch (_: kotlinx.coroutines.CancellationException) {
            throw kotlinx.coroutines.CancellationException()
          } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
          startBackgroundLyricsIndexing(allTracks)
        }
      }
    }
  }

  private fun releaseMediaPlayer() {
    val mp = mediaPlayer
    mediaPlayer = null
    preparedTrackId = null
    if (mp != null) {
      try {
        mp.setOnCompletionListener(null)
      } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
      try {
        if (mp.isPlaying) mp.stop()
      } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
      try {
        mp.release()
      } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
    }
  }

  private fun applyPlaybackSpeed(mp: MediaPlayer?) {
    if (mp == null) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && isPlaying) {
      try {
        mp.playbackParams = PlaybackParams().setSpeed(playbackSpeed.coerceIn(0.5f, 2.0f))
      } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
    }
  }

  internal fun syncActiveTrackPalette(force: Boolean = false) {
    if (isReleased) return
    val track = currentTrack
    val trackId = track?.id
    if (!force && trackId == lastSyncedPaletteTrackId && track != null) {
      return
    }
    lastSyncedPaletteTrackId = trackId
    val immediatePalette = MusicPlayerEngine.resolveTrackPalette(track)
    activePalette = immediatePalette
    MusicPlayerEngine.updateActiveTrackPalette(track, immediatePalette)
    paletteLoadJob?.cancel()
    if (track != null && !isInspection && !track.isSampleTrack && (appContext != null || track.file != null)) {
      paletteLoadJob = scope.launch {
        try {
          val loadedPalette = MusicPlayerEngine.loadTrackPaletteAsync(track, sizePx = 360)
          if (!isReleased && currentTrack?.id == track.id) {
            activePalette = loadedPalette
            MusicPlayerEngine.updateActiveTrackPalette(track, loadedPalette)
            syncSystemMediaControls(
              forceMetadataUpdate = false,
              notifyPlatformInBackground = true,
            )
          }
        } catch (_: kotlinx.coroutines.CancellationException) {
          throw kotlinx.coroutines.CancellationException()
        } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
      }
    }
  }

  fun prepareAndSyncMediaPlayer(forceRestart: Boolean = false) {
    if (isReleased) return
    syncActiveTrackPalette(force = forceRestart)
    val track = currentTrack
    if (track == null) {
      abandonSystemAudioFocus()
      releaseMediaPlayer()
      syncProgressTicker()
      syncSystemMediaControls(forceMetadataUpdate = true)
      return
    }

    if (isPlaying) {
      requestSystemAudioFocus()
    }
    // Intentionally retain system audio focus and active MediaSession when paused so the Music
    // Player stays the active Android system media player until another app requests focus.

    if (isInspection) {
      trackDurationMs = track.durationMs.coerceAtLeast(1000L)
      syncProgressTicker()
      syncSystemMediaControls(forceMetadataUpdate = forceRestart)
      return
    }

    val existingMp = mediaPlayer
    if (existingMp != null && preparedTrackId == track.id) {
      try {
        if (forceRestart) {
          existingMp.seekTo(currentPositionMs.toInt().coerceAtLeast(0))
        }
        if (isPlaying && !existingMp.isPlaying) {
          MusicPlayerEngine.clearInternalPlaybackPaused()
          existingMp.start()
          applyPlaybackSpeed(existingMp)
        } else if (!isPlaying && existingMp.isPlaying) {
          MusicPlayerEngine.recordInternalPlaybackPaused()
          existingMp.pause()
          try {
            val pausedPos = existingMp.currentPosition.toLong()
            if (pausedPos > 0L) {
              currentPositionMs = pausedPos.coerceAtMost(trackDurationMs)
            }
          } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
        } else if (isPlaying) {
          applyPlaybackSpeed(existingMp)
        }
        syncProgressTicker()
        syncSystemMediaControls(forceMetadataUpdate = forceRestart)
        return
      } catch (_: Throwable) {
        releaseMediaPlayer()
      }
    }

    releaseMediaPlayer()
    trackDurationMs = track.durationMs.coerceAtLeast(1000L)

    val dir = cacheDir
    val instanceId = activePlayInstanceId
    if (dir != null) {
      try {
        val playableFile = if (track.isSampleTrack || track.file == null || !track.file.exists()) {
          MusicPlayerEngine.ensurePlayableSampleWavFile(dir, track)
        } else {
          track.file
        }
        if (playableFile.exists()) {
          val mp = MediaPlayer()
          mp.setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
          mp.setDataSource(playableFile.absolutePath)
          mp.prepare()
          val actualDur = mp.duration.toLong()
          if (actualDur > 0L) {
            trackDurationMs = actualDur
          }
          mp.setOnCompletionListener {
            scope.launch {
              autoAdvanceFromInstance(instanceId)
            }
          }
          mediaPlayer = mp
          preparedTrackId = track.id
          if (currentPositionMs > 0L && currentPositionMs < trackDurationMs) {
            mp.seekTo(currentPositionMs.toInt())
          }
          if (isPlaying) {
            mp.start()
            applyPlaybackSpeed(mp)
          }
        }
      } catch (_: Throwable) {
        // Fallback simulated timer loop in syncProgressTicker handles progression if hardware codec is unavailable
      }
    }

    syncProgressTicker()
    syncSystemMediaControls(forceMetadataUpdate = true)
  }

  private fun autoAdvanceFromInstance(instanceId: Long) {
    if (isReleased || instanceId != activePlayInstanceId) return
    skipToNext(userInitiated = false)
  }

  private fun syncProgressTicker() {
    if (isReleased || !isPlaying || currentTrack == null) {
      progressJob?.cancel()
      progressJob = null
      return
    }
    if (progressJob?.isActive == true) return

    progressJob = scope.launch {
      val tickMs = 200L
      var ticksSinceFlush = 0
      while (isActive && isPlaying && !isReleased) {
        val tickInstanceId = activePlayInstanceId
        delay(tickMs)
        val activeTrack = currentTrack ?: break
        if (!isPlaying || isReleased) break
        recordTrackPlayStats(
          trackId = activeTrack.id,
          incrementPlayCount = false,
          addedPlayTimeMs = tickMs,
          persistImmediately = ++ticksSinceFlush % 10 == 0,
        )
        if (!isDraggingSeek) {
          val mp = mediaPlayer
          val hardwarePos = try {
            if (mp != null && mp.isPlaying) mp.currentPosition.toLong() else null
          } catch (_: Throwable) {
            null
          }
          if (hardwarePos != null && hardwarePos > 0L) {
            currentPositionMs = hardwarePos.coerceAtMost(trackDurationMs)
          } else {
            val delta = (tickMs * playbackSpeed).toLong().coerceAtLeast(50L)
            val nextPos = currentPositionMs + delta
            if (nextPos >= trackDurationMs) {
              autoAdvanceFromInstance(tickInstanceId)
            } else {
              currentPositionMs = nextPos
            }
          }
        }
      }
    }
  }

  fun setPlayingState(playing: Boolean) {
    if (isReleased) return
    pausedForTransientFocusLoss = false
    applyPlayingState(playing)
  }

  private fun applyPlayingState(playing: Boolean) {
    if (isReleased) return
    val wasPlaying = isPlaying
    if (playing) {
      MusicPlayerEngine.clearInternalPlaybackPaused()
    } else if (wasPlaying) {
      MusicPlayerEngine.recordInternalPlaybackPaused()
    }
    isPlaying = playing
    val activeId = currentTrack?.id
    if (playing && activeId != null && lastCountedPlayTrackId != activeId) {
      lastCountedPlayTrackId = activeId
      recordTrackPlayStats(trackId = activeId, incrementPlayCount = true, persistImmediately = true)
    } else if (!playing) {
      flushPlayStats()
    }
    prepareAndSyncMediaPlayer(forceRestart = false)
  }

  fun togglePlayPause() {
    setPlayingState(!isPlaying)
  }

  private fun recordSkipIfEligible(requireActivePlayback: Boolean = false) {
    val outgoingTrack = currentTrack ?: return
    if (!MusicPlayerEngine.isSkipEligible(
        currentPositionMs = currentPositionMs,
        trackDurationMs = trackDurationMs,
        isPlaying = isPlaying,
        requireActivePlayback = requireActivePlayback,
      )
    ) {
      return
    }
    recordTrackPlayStats(
      trackId = outgoingTrack.id,
      incrementSkipCount = true,
      persistImmediately = true,
    )
  }

  fun stepToTrack(
    newIndex: Int,
    autoPlay: Boolean = isPlaying,
    recordSkipOnSwitch: Boolean = true,
  ) {
    if (isReleased || playbackQueue.isEmpty()) return
    val clamped = newIndex.coerceIn(0, playbackQueue.lastIndex)
    val prevId = playbackQueue.getOrNull(currentQueueIndex)?.id
    val target = playbackQueue[clamped]
    if (recordSkipOnSwitch && prevId != null && target.id != prevId) {
      recordSkipIfEligible(requireActivePlayback = true)
    }
    activePlayInstanceId++
    currentQueueIndex = clamped
    currentPositionMs = 0L
    trackDurationMs = target.durationMs.coerceAtLeast(1000L)
    if (autoPlay) {
      pausedForTransientFocusLoss = false
      if (target.id == prevId) {
        lastCountedPlayTrackId = target.id
      } else {
        lastCountedPlayTrackId = target.id
      }
      recordTrackPlayStats(trackId = target.id, incrementPlayCount = true, persistImmediately = true)
    }
    isPlaying = autoPlay
    prepareAndSyncMediaPlayer(forceRestart = true)
  }

  fun playTrackInContext(
    track: MusicTrack,
    contextTracks: List<MusicTrack>,
  ) {
    if (isReleased) return
    pausedForTransientFocusLoss = false
    if (currentTrack?.id != null && currentTrack?.id != track.id) {
      recordSkipIfEligible(requireActivePlayback = true)
    }
    activePlayInstanceId++
    val queueList = if (contextTracks.isNotEmpty()) contextTracks else listOf(track)
    unshuffledQueue = queueList
    if (shuffleMode.isEnabled) {
      val (shuffled, idx) = MusicPlayerEngine.applyShuffleModeToQueue(
        baseQueue = queueList,
        currentQueue = queueList,
        anchorTrackId = track.id,
        mode = shuffleMode,
        playStats = playStats,
      )
      playbackQueue = shuffled
      currentQueueIndex = idx
    } else {
      playbackQueue = queueList
      val idx = queueList.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
      currentQueueIndex = idx
    }
    currentPositionMs = 0L
    trackDurationMs = track.durationMs.coerceAtLeast(1000L)
    lastCountedPlayTrackId = track.id
    recordTrackPlayStats(trackId = track.id, incrementPlayCount = true, persistImmediately = true)
    isPlaying = true
    prepareAndSyncMediaPlayer(forceRestart = true)
  }

  /**
   * Starts shuffled playback of [contextTracks] while preserving [contextTracks] as [unshuffledQueue]
   * so turning shuffle off restores the original context order. If [shuffleMode] is currently
   * [MusicShuffleMode.OFF], activates [MusicShuffleMode.SHUFFLE]; if already in
   * [MusicShuffleMode.SMART_SHUFFLE], preserves smart shuffle.
   */
  fun playShuffledContext(
    contextTracks: List<MusicTrack>,
    random: kotlin.random.Random = kotlin.random.Random.Default,
  ) {
    if (isReleased || contextTracks.isEmpty()) return
    pausedForTransientFocusLoss = false
    val activeMode = if (shuffleMode == MusicShuffleMode.OFF) {
      shuffleMode = MusicShuffleMode.SHUFFLE
      prefs?.edit()
        ?.putString(PREF_KEY_MUSIC_SHUFFLE_MODE, MusicShuffleMode.SHUFFLE.name)
        ?.putBoolean(PREF_KEY_MUSIC_SHUFFLE, true)
        ?.apply()
      MusicShuffleMode.SHUFFLE
    } else {
      shuffleMode
    }
    val (shuffled, _) = MusicPlayerEngine.applyShuffleModeToQueue(
      baseQueue = contextTracks,
      currentQueue = contextTracks,
      anchorTrackId = null,
      mode = activeMode,
      playStats = playStats,
      random = random,
    )
    val startTrack = shuffled.first()
    if (currentTrack?.id != null && currentTrack?.id != startTrack.id) {
      recordSkipIfEligible(requireActivePlayback = true)
    }
    activePlayInstanceId++
    unshuffledQueue = contextTracks
    playbackQueue = shuffled
    currentQueueIndex = 0
    currentPositionMs = 0L
    trackDurationMs = startTrack.durationMs.coerceAtLeast(1000L)
    lastCountedPlayTrackId = startTrack.id
    recordTrackPlayStats(trackId = startTrack.id, incrementPlayCount = true, persistImmediately = true)
    isPlaying = true
    prepareAndSyncMediaPlayer(forceRestart = true)
  }

  /**
   * Generates a ~1-hour contextual Mix playlist seeded by [seed] (Song, Artist, Album, or Genre)
   * and immediately starts playing it in its curated mix order without re-shuffling.
   */
  fun playContextualMix(
    seed: MusicMixSeed,
    random: kotlin.random.Random = kotlin.random.Random.Default,
  ): MusicPlaylist {
    val mix = MusicPlayerEngine.generateContextualMix(
      seed = seed,
      allTracks = allTracks,
      playStats = playStats,
      favoriteIds = favoriteIds,
      favoriteArtists = favoriteArtists,
      favoriteAlbums = favoriteAlbums,
      favoriteGenres = favoriteGenres,
      random = random,
      precomputedGenres = libraryGenres.takeIf { it.isNotEmpty() || allTracks.isEmpty() },
    )
    if (isReleased || mix.tracks.isEmpty()) return mix
    val startTrack = mix.tracks.first()
    pausedForTransientFocusLoss = false
    if (currentTrack?.id != null && currentTrack?.id != startTrack.id) {
      recordSkipIfEligible(requireActivePlayback = true)
    }
    activePlayInstanceId++
    unshuffledQueue = mix.tracks
    playbackQueue = mix.tracks
    currentQueueIndex = 0
    currentPositionMs = 0L
    trackDurationMs = startTrack.durationMs.coerceAtLeast(1000L)
    lastCountedPlayTrackId = startTrack.id
    recordTrackPlayStats(trackId = startTrack.id, incrementPlayCount = true, persistImmediately = true)
    isPlaying = true
    prepareAndSyncMediaPlayer(forceRestart = true)
    return mix
  }

  fun skipToNext(userInitiated: Boolean = true) {
    if (isReleased) return
    if (userInitiated) {
      recordSkipIfEligible(requireActivePlayback = false)
    }
    val nextIdx = MusicPlayerEngine.resolveNextTrackIndex(
      currentIndex = currentQueueIndex,
      queueSize = playbackQueue.size,
      repeatMode = repeatMode,
      shuffleEnabled = isShuffleEnabled,
      userInitiated = userInitiated,
    )
    if (nextIdx != null) {
      stepToTrack(nextIdx, autoPlay = if (userInitiated) isPlaying else true, recordSkipOnSwitch = false)
    } else {
      pausedForTransientFocusLoss = false
      activePlayInstanceId++
      if (isPlaying) {
        MusicPlayerEngine.recordInternalPlaybackPaused()
      }
      isPlaying = false
      currentPositionMs = 0L
      try {
        val mp = mediaPlayer
        if (mp != null) {
          if (mp.isPlaying) mp.pause()
          mp.seekTo(0)
        }
      } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
      flushPlayStats()
      syncProgressTicker()
      syncSystemMediaControls(forceMetadataUpdate = false)
    }
  }

  fun skipToPrevious() {
    if (isReleased) return
    val prevIdx = MusicPlayerEngine.resolvePreviousTrackIndex(
      currentIndex = currentQueueIndex,
      queueSize = playbackQueue.size,
      currentPositionMs = currentPositionMs,
    ) ?: return
    if (prevIdx == currentQueueIndex) {
      activePlayInstanceId++
      currentPositionMs = 0L
      if (isPlaying) {
        playbackQueue.getOrNull(currentQueueIndex)?.id?.let { id ->
          recordTrackPlayStats(trackId = id, incrementPlayCount = true, persistImmediately = true)
        }
      }
      prepareAndSyncMediaPlayer(forceRestart = true)
    } else {
      recordSkipIfEligible(requireActivePlayback = false)
      stepToTrack(prevIdx, autoPlay = isPlaying, recordSkipOnSwitch = false)
    }
  }

  fun moveQueueItem(fromIndex: Int, toIndex: Int): Boolean {
    val (updatedQueue, updatedCurrentIndex) = MusicPlayerEngine.reorderQueue(
      queue = playbackQueue,
      fromIndex = fromIndex,
      toIndex = toIndex,
      currentQueueIndex = currentQueueIndex,
    )
    if (updatedQueue !== playbackQueue) {
      playbackQueue = updatedQueue
      if (!shuffleMode.isEnabled) {
        unshuffledQueue = updatedQueue
      }
      currentQueueIndex = updatedCurrentIndex
      return true
    }
    return false
  }

  fun playNext(tracks: List<MusicTrack>) {
    if (isReleased || tracks.isEmpty()) return
    if (playbackQueue.isEmpty()) {
      playTrackInContext(tracks.first(), tracks)
      return
    }
    val insertIdx = (currentQueueIndex + 1).coerceIn(0, playbackQueue.size)
    val mutableQueue = playbackQueue.toMutableList()
    mutableQueue.addAll(insertIdx, tracks)
    playbackQueue = mutableQueue
    val mutableUnshuffled = unshuffledQueue.toMutableList()
    val unshuffledInsertIdx = (unshuffledQueue.indexOfFirst { it.id == currentTrack?.id } + 1)
      .coerceIn(0, mutableUnshuffled.size)
    mutableUnshuffled.addAll(unshuffledInsertIdx, tracks)
    unshuffledQueue = mutableUnshuffled
  }

  fun addToQueue(tracks: List<MusicTrack>) {
    if (isReleased || tracks.isEmpty()) return
    if (playbackQueue.isEmpty()) {
      playTrackInContext(tracks.first(), tracks)
      return
    }
    playbackQueue = playbackQueue + tracks
    unshuffledQueue = unshuffledQueue + tracks
  }

  fun resolveTrackFile(track: MusicTrack, context: Context? = appContext): File? {
    val existing = track.file
    if (existing != null && existing.exists()) {
      return existing
    }
    return try {
      val targetCacheDir = cacheDir ?: context?.cacheDir
      when {
        targetCacheDir != null -> MusicPlayerEngine.ensurePlayableSampleWavFile(targetCacheDir, track)
        else -> existing
      }
    } catch (_: Throwable) {
      existing
    }
  }

  fun resolveCollectionFiles(tracks: List<MusicTrack>, context: Context? = appContext): List<File> {
    return tracks.mapNotNull { resolveTrackFile(it, context) }.filter { it.exists() }
  }

  fun duplicateTrack(track: MusicTrack, context: Context? = appContext): MusicTrack {
    val resolvedFile = resolveTrackFile(track, context)
    val dupFile = if (resolvedFile != null && resolvedFile.exists()) {
      FileManagerEngine.duplicateFile(resolvedFile).getOrNull()?.also { createdDup ->
        MusicPlayerEngine.duplicateSidecarLyricsFiles(resolvedFile, createdDup)
      }
    } else {
      null
    }
    val newTitle = if (dupFile != null) {
      dupFile.nameWithoutExtension
    } else {
      "${track.title} (Copy)"
    }
    val duplicatedTrack = track.copy(
      id = dupFile?.let { "file_${it.absolutePath}" } ?: "${track.id}_copy_${System.currentTimeMillis()}",
      title = newTitle,
      file = dupFile ?: track.file,
      sizeBytes = dupFile?.length() ?: track.sizeBytes,
      lastModifiedMs = dupFile?.lastModified() ?: track.lastModifiedMs,
      isSampleTrack = if (dupFile != null) false else track.isSampleTrack,
    )
    if (dupFile != null) {
      MusicPlayerEngine.loadExistingLyricsForTrack(duplicatedTrack)?.let { dupLyrics ->
        trackLyricsMap = trackLyricsMap + (duplicatedTrack.id to dupLyrics)
      }
    }
    val idx = allTracks.indexOfFirst { it.id == track.id }
    val updatedAll = allTracks.toMutableList()
    if (idx >= 0) {
      updatedAll.add(idx + 1, duplicatedTrack)
    } else {
      updatedAll.add(0, duplicatedTrack)
    }
    allTracks = updatedAll
    MusicPlayerEngine.updateCachedLibrarySnapshot(updatedAll)
    refreshLibraryDerivedStateAfterMutation(updatedAll)
    scope.launch(ioCoroutineContext) {
      MusicPlayerEngine.saveTrackIndexCacheToDisk(tracks = updatedAll)
    }
    return duplicatedTrack
  }

  var isUpdatingFileMetadataInBackground by mutableStateOf(false)
    internal set

  var backgroundFileMetadataUpdateCount by mutableIntStateOf(0)
    internal set

  private var metadataUpdateJob: Job? = null

  suspend fun awaitPendingMetadataUpdates() {
    metadataUpdateJob?.join()
  }

  /**
   * Delegates writing updated audio metadata tags (`title`, `artist`, `album`, `genre`) onto the
   * underlying audio files of [affectedTracks] to a background task on [ioCoroutineContext],
   * refreshing file signatures (`lastModifiedMs`, `sizeBytes`) and persisting the disk index cache.
   */
  private fun scheduleBackgroundFileMetadataUpdate(
    affectedTracks: List<MusicTrack>,
  ) {
    val tracksWithFiles = affectedTracks.filter { it.file != null && it.file.exists() }
    val previousJob = metadataUpdateJob
    if (tracksWithFiles.isNotEmpty()) {
      isUpdatingFileMetadataInBackground = true
    }
    metadataUpdateJob = scope.launch(ioCoroutineContext) {
      try {
        previousJob?.join()
        val updatedById = LinkedHashMap<String, Pair<Long, Long>>()
        for (track in tracksWithFiles) {
          ensureActive()
          val file = track.file ?: continue
          if (file.exists() && MusicPlayerEngine.updateTrackFileMetadata(track, file)) {
            updatedById[track.id] = file.lastModified() to file.length()
            backgroundFileMetadataUpdateCount += 1
          }
        }
        if (updatedById.isNotEmpty() && !isReleased) {
          Snapshot.withMutableSnapshot {
            allTracks = allTracks.map { t ->
              val sig = updatedById[t.id]
              if (sig != null) t.copy(lastModifiedMs = sig.first, sizeBytes = sig.second) else t
            }
            unshuffledQueue = unshuffledQueue.map { t ->
              val sig = updatedById[t.id]
              if (sig != null) t.copy(lastModifiedMs = sig.first, sizeBytes = sig.second) else t
            }
            playbackQueue = playbackQueue.map { t ->
              val sig = updatedById[t.id]
              if (sig != null) t.copy(lastModifiedMs = sig.first, sizeBytes = sig.second) else t
            }
            sortedLibraryTracks = sortedLibraryTracks.map { t ->
              val sig = updatedById[t.id]
              if (sig != null) t.copy(lastModifiedMs = sig.first, sizeBytes = sig.second) else t
            }
          }
          MusicPlayerEngine.updateCachedLibrarySnapshot(allTracks)
        }
        MusicPlayerEngine.saveTrackIndexCacheToDisk(tracks = allTracks)
      } finally {
        if (!isReleased) {
          Snapshot.withMutableSnapshot {
            isUpdatingFileMetadataInBackground = false
          }
        }
      }
    }
  }

  fun renameTrack(track: MusicTrack, newNameInput: String, context: Context? = appContext): MusicTrack? {
    val trimmed = newNameInput.trim()
    if (trimmed.isEmpty()) return null
    val existingFile = track.file
    var renamedFile: File? = existingFile
    if (existingFile != null && existingFile.exists()) {
      val ext = existingFile.extension
      val targetFileName = if (ext.isNotEmpty() && !trimmed.contains(".")) {
        "$trimmed.$ext"
      } else {
        trimmed
      }
      val renameResult = FileManagerEngine.renameFile(existingFile, targetFileName)
      if (renameResult.isSuccess) {
        renamedFile = renameResult.getOrNull()
        if (renamedFile != null) {
          MusicPlayerEngine.renameSidecarLyricsFiles(existingFile, renamedFile)
        }
      }
    }
    val newTitle = if (renamedFile != null && trimmed.contains(".")) {
      renamedFile.nameWithoutExtension
    } else {
      trimmed.substringBeforeLast(".")
    }.ifEmpty { trimmed }
    val oldId = track.id
    val newId = renamedFile?.let { "file_${it.absolutePath}" } ?: oldId
    val updatedTrack = track.copy(
      id = newId,
      title = newTitle,
      file = renamedFile,
      sizeBytes = renamedFile?.length() ?: track.sizeBytes,
      lastModifiedMs = renamedFile?.lastModified() ?: track.lastModifiedMs,
    )
    if (oldId in trackLyricsMap || renamedFile != null) {
      val updatedLyrics = MusicPlayerEngine.loadExistingLyricsForTrack(updatedTrack) ?: trackLyricsMap[oldId]
      val nextLyricsMap = trackLyricsMap - oldId
      trackLyricsMap = if (updatedLyrics != null) nextLyricsMap + (newId to updatedLyrics) else nextLyricsMap
    }
    if (oldId != newId) {
      if (oldId in favoriteIds) {
        val nextFavs = (favoriteIds - oldId) + newId
        favoriteIds = nextFavs
        persistFavoritesInBackground(PREF_KEY_MUSIC_FAVORITES, nextFavs, separator = "|")
      }
      if (savedPlaylistEntries.any { oldId in it.trackIds }) {
        val updatedEntries = savedPlaylistEntries.map { entry ->
          if (oldId in entry.trackIds) {
            entry.copy(trackIds = entry.trackIds.map { id -> if (id == oldId) newId else id }.distinct())
          } else {
            entry
          }
        }
        savedPlaylistEntries = updatedEntries
        if (!isReleased) {
          prefs?.edit()?.putString(PREF_KEY_MUSIC_PLAYLISTS, MusicPlayerEngine.serializePlaylists(updatedEntries))?.apply()
        }
      }
      fun migrateStatsMap(map: Map<String, TrackPlayStats>): Map<String, TrackPlayStats> {
        val oldStat = map[oldId] ?: return map
        val existingNew = map[newId]
        val merged = if (existingNew != null) {
          TrackPlayStats(
            playCount = existingNew.playCount + oldStat.playCount,
            totalPlayTimeMs = existingNew.totalPlayTimeMs + oldStat.totalPlayTimeMs,
            lastPlayedAtMs = maxOf(existingNew.lastPlayedAtMs, oldStat.lastPlayedAtMs),
            skipCount = existingNew.skipCount + oldStat.skipCount,
          )
        } else {
          oldStat
        }
        return (map - oldId) + (newId to merged)
      }
      val wasSameView = viewPlayStats === playStats
      val wasSameHome = homePlayStats === playStats
      if (oldId in playStats) {
        playStats = migrateStatsMap(playStats)
        persistPlayStatsInBackground(playStats)
      }
      if (oldId in viewPlayStats) {
        viewPlayStats = if (wasSameView) playStats else migrateStatsMap(viewPlayStats)
      }
      if (oldId in homePlayStats) {
        homePlayStats = if (wasSameHome) playStats else migrateStatsMap(homePlayStats)
      }
      if (preparedTrackId == oldId) {
        preparedTrackId = newId
      }
      if (lastCountedPlayTrackId == oldId) {
        lastCountedPlayTrackId = newId
      }
      if (lastSyncedPaletteTrackId == oldId) {
        lastSyncedPaletteTrackId = newId
      }
    }
    allTracks = allTracks.map { if (it.id == oldId) updatedTrack else it }
    unshuffledQueue = unshuffledQueue.map { if (it.id == oldId) updatedTrack else it }
    playbackQueue = playbackQueue.map { if (it.id == oldId) updatedTrack else it }
    if (currentTrack?.id == newId) {
      syncSystemMediaControls(forceMetadataUpdate = true)
    }
    val snapshot = allTracks
    MusicPlayerEngine.updateCachedLibrarySnapshot(snapshot)
    refreshLibraryDerivedStateAfterMutation(snapshot)
    scheduleBackgroundFileMetadataUpdate(listOf(updatedTrack))
    return updatedTrack
  }

  /**
   * Renames an entire artist across all matching tracks in the library and active playback queues,
   * updating favorite artist/album references, active drill-down state, and adjusting the `artist`
   * metadata on affected audio files in a background task.
   */
  fun renameArtist(oldArtistName: String, newArtistName: String): Int {
    val oldTrimmed = oldArtistName.trim()
    val newTrimmed = newArtistName.trim()
    if (oldTrimmed.isEmpty() || newTrimmed.isEmpty() || oldTrimmed == newTrimmed) return 0
    val affectedTracks = ArrayList<MusicTrack>()
    allTracks = allTracks.map { track ->
      if (track.artist.trim().equals(oldTrimmed, ignoreCase = true)) {
        val updated = track.copy(artist = newTrimmed)
        affectedTracks.add(updated)
        updated
      } else {
        track
      }
    }
    if (affectedTracks.isEmpty()) return 0
    unshuffledQueue = unshuffledQueue.map { track ->
      if (track.artist.trim().equals(oldTrimmed, ignoreCase = true)) track.copy(artist = newTrimmed) else track
    }
    playbackQueue = playbackQueue.map { track ->
      if (track.artist.trim().equals(oldTrimmed, ignoreCase = true)) track.copy(artist = newTrimmed) else track
    }
    if (favoriteArtists.any { it.equals(oldTrimmed, ignoreCase = true) }) {
      val updatedFavArtists = favoriteArtists
        .filterNot { it.equals(oldTrimmed, ignoreCase = true) }
        .toSet() + newTrimmed
      favoriteArtists = updatedFavArtists
      persistFavoritesInBackground(PREF_KEY_MUSIC_FAVORITE_ARTISTS, updatedFavArtists, separator = "\n")
    }
    val updatedFavAlbums = favoriteAlbums.map { entry ->
      if (entry.contains("|")) {
        val albumPart = entry.substringBefore("|")
        val artistPart = entry.substringAfter("|")
        if (artistPart.trim().equals(oldTrimmed, ignoreCase = true)) {
          "$albumPart|$newTrimmed"
        } else {
          entry
        }
      } else {
        entry
      }
    }.toSet()
    if (updatedFavAlbums != favoriteAlbums) {
      favoriteAlbums = updatedFavAlbums
      persistFavoritesInBackground(PREF_KEY_MUSIC_FAVORITE_ALBUMS, updatedFavAlbums, separator = "\n")
    }
    if (selectedArtistName?.trim()?.equals(oldTrimmed, ignoreCase = true) == true) {
      selectedArtistName = newTrimmed
    }
    selectedAlbumKey?.let { key ->
      if (key.contains("|")) {
        val albumPart = key.substringBefore("|")
        val artistPart = key.substringAfter("|")
        if (artistPart.trim().equals(oldTrimmed, ignoreCase = true)) {
          selectedAlbumKey = "$albumPart|$newTrimmed"
        }
      }
    }
    val snapshot = allTracks
    MusicPlayerEngine.updateCachedLibrarySnapshot(snapshot)
    refreshLibraryDerivedStateAfterMutation(snapshot)
    scheduleBackgroundFileMetadataUpdate(affectedTracks)
    return affectedTracks.size
  }

  /**
   * Renames an entire album across all matching tracks in the library and active playback queues,
   * updating favorite album references, active drill-down state, and adjusting the `album`
   * metadata on affected audio files in a background task.
   */
  fun renameAlbum(oldAlbumName: String, artistName: String = "", newAlbumName: String): Int {
    val oldTrimmed = oldAlbumName.trim()
    val artistTrimmed = artistName.trim()
    val newTrimmed = newAlbumName.trim()
    if (oldTrimmed.isEmpty() || newTrimmed.isEmpty() || oldTrimmed == newTrimmed) return 0
    val ignoreArtistFilter = artistTrimmed.isEmpty() ||
      artistTrimmed.equals("Various Artists", ignoreCase = true) ||
      MusicPlayerEngine.isSingleFolderAlbumName(oldTrimmed)
    fun matches(track: MusicTrack): Boolean {
      return track.album.trim().equals(oldTrimmed, ignoreCase = true) &&
        (ignoreArtistFilter || track.artist.trim().equals(artistTrimmed, ignoreCase = true))
    }
    val affectedTracks = ArrayList<MusicTrack>()
    var matchedArtist = artistTrimmed
    allTracks = allTracks.map { track ->
      if (matches(track)) {
        if (matchedArtist.isEmpty()) matchedArtist = track.artist
        val updated = track.copy(album = newTrimmed)
        affectedTracks.add(updated)
        updated
      } else {
        track
      }
    }
    if (affectedTracks.isEmpty()) return 0
    unshuffledQueue = unshuffledQueue.map { track ->
      if (matches(track)) track.copy(album = newTrimmed) else track
    }
    playbackQueue = playbackQueue.map { track ->
      if (matches(track)) track.copy(album = newTrimmed) else track
    }
    if (MusicPlayerEngine.isAlbumFavorite(oldTrimmed, matchedArtist, favoriteAlbums)) {
      val withoutOld = MusicPlayerEngine.toggleFavoriteAlbum(favoriteAlbums, oldTrimmed, matchedArtist)
      val withNew = MusicPlayerEngine.toggleFavoriteAlbum(withoutOld, newTrimmed, matchedArtist)
      favoriteAlbums = withNew
      persistFavoritesInBackground(PREF_KEY_MUSIC_FAVORITE_ALBUMS, withNew, separator = "\n")
    }
    selectedAlbumKey?.let { key ->
      val keyAlbum = key.substringBefore("|").trim()
      val keyArtist = key.substringAfter("|", "").trim()
      if (
        keyAlbum.equals(oldTrimmed, ignoreCase = true) &&
        (artistTrimmed.isEmpty() || keyArtist.isEmpty() || keyArtist.equals(artistTrimmed, ignoreCase = true))
      ) {
        val targetArtist = keyArtist.ifEmpty { matchedArtist }
        selectedAlbumKey = if (targetArtist.isNotEmpty()) "$newTrimmed|$targetArtist" else newTrimmed
      }
    }
    val snapshot = allTracks
    MusicPlayerEngine.updateCachedLibrarySnapshot(snapshot)
    refreshLibraryDerivedStateAfterMutation(snapshot)
    scheduleBackgroundFileMetadataUpdate(affectedTracks)
    return affectedTracks.size
  }

  /**
   * Renames an entire genre across all matching tracks in the library and active playback queues,
   * updating favorite genre references, active drill-down state, and adjusting the `genre`
   * metadata on affected audio files in a background task.
   */
  fun renameGenre(oldGenreName: String, newGenreName: String): Int {
    val oldTrimmed = oldGenreName.trim()
    val newTrimmed = newGenreName.trim()
    if (oldTrimmed.isEmpty() || newTrimmed.isEmpty() || oldTrimmed == newTrimmed) return 0
    val affectedTracks = ArrayList<MusicTrack>()
    allTracks = allTracks.map { track ->
      if (track.genre.trim().equals(oldTrimmed, ignoreCase = true)) {
        val updated = track.copy(genre = newTrimmed)
        affectedTracks.add(updated)
        updated
      } else {
        track
      }
    }
    if (affectedTracks.isEmpty()) return 0
    unshuffledQueue = unshuffledQueue.map { track ->
      if (track.genre.trim().equals(oldTrimmed, ignoreCase = true)) track.copy(genre = newTrimmed) else track
    }
    playbackQueue = playbackQueue.map { track ->
      if (track.genre.trim().equals(oldTrimmed, ignoreCase = true)) track.copy(genre = newTrimmed) else track
    }
    if (favoriteGenres.any { it.equals(oldTrimmed, ignoreCase = true) }) {
      val updatedFavGenres = favoriteGenres
        .filterNot { it.equals(oldTrimmed, ignoreCase = true) }
        .toSet() + newTrimmed
      favoriteGenres = updatedFavGenres
      persistFavoritesInBackground(PREF_KEY_MUSIC_FAVORITE_GENRES, updatedFavGenres, separator = "\n")
    }
    if (selectedGenreName?.trim()?.equals(oldTrimmed, ignoreCase = true) == true) {
      selectedGenreName = newTrimmed
    }
    val snapshot = allTracks
    MusicPlayerEngine.updateCachedLibrarySnapshot(snapshot)
    refreshLibraryDerivedStateAfterMutation(snapshot)
    scheduleBackgroundFileMetadataUpdate(affectedTracks)
    return affectedTracks.size
  }

  /**
   * Deletes all [tracksToDelete] from disk (when backed by local files), the library, and the
   * playback queue, updating playback state cleanly.
   */
  fun deleteTracks(tracksToDelete: Collection<MusicTrack>): Int {
    if (tracksToDelete.isEmpty()) return 0
    val idsToDelete = tracksToDelete.map { it.id }.toSet()
    tracksToDelete.forEach { track ->
      track.file?.let { file ->
        MusicPlayerEngine.deleteSidecarLyricsFiles(file)
        if (file.exists()) {
          FileManagerEngine.deleteFileOrDirectory(file)
        }
      }
    }
    if (trackLyricsMap.keys.any { it in idsToDelete }) {
      trackLyricsMap = trackLyricsMap - idsToDelete
    }
    val wasCurrentDeleted = currentTrack?.id in idsToDelete
    val oldQueueIdx = if (playbackQueue.isEmpty()) {
      0
    } else {
      currentQueueIndex.coerceIn(0, playbackQueue.lastIndex)
    }
    val removedBeforeCurrent = playbackQueue.take(oldQueueIdx).count { it.id in idsToDelete }
    val beforeCount = allTracks.size
    allTracks = allTracks.filterNot { it.id in idsToDelete }
    val deletedCount = beforeCount - allTracks.size
    unshuffledQueue = unshuffledQueue.filterNot { it.id in idsToDelete }
    val newPlaybackQueue = playbackQueue.filterNot { it.id in idsToDelete }
    playbackQueue = newPlaybackQueue
    if (favoriteIds.any { it in idsToDelete }) {
      val nextFavs = favoriteIds - idsToDelete
      favoriteIds = nextFavs
      persistFavoritesInBackground(PREF_KEY_MUSIC_FAVORITES, nextFavs, separator = "|")
    }
    if (newPlaybackQueue.isEmpty()) {
      activePlayInstanceId++
      currentQueueIndex = 0
      isPlaying = false
      currentPositionMs = 0L
      abandonSystemAudioFocus()
      releaseMediaPlayer()
      syncProgressTicker()
      syncSystemMediaControls(forceMetadataUpdate = true)
    } else {
      currentQueueIndex = (oldQueueIdx - removedBeforeCurrent).coerceIn(0, newPlaybackQueue.lastIndex)
      if (wasCurrentDeleted) {
        activePlayInstanceId++
        currentPositionMs = 0L
        prepareAndSyncMediaPlayer(forceRestart = true)
      }
    }
    val snapshot = allTracks
    MusicPlayerEngine.updateCachedLibrarySnapshot(snapshot)
    refreshLibraryDerivedStateAfterMutation(snapshot)
    scope.launch(ioCoroutineContext) {
      MusicPlayerEngine.saveTrackIndexCacheToDisk(tracks = snapshot)
    }
    return deletedCount
  }

  fun deleteTrack(track: MusicTrack) {
    deleteTracks(listOf(track))
  }

  /**
   * Bulk-deletes an entire artist and all of their songs from the library.
   */
  fun deleteArtist(artistName: String): Int {
    val trimmed = artistName.trim()
    if (trimmed.isEmpty()) return 0
    val matching = allTracks.filter { it.artist.trim().equals(trimmed, ignoreCase = true) }
    val deleted = deleteTracks(matching)
    if (favoriteArtists.any { it.equals(trimmed, ignoreCase = true) }) {
      val next = favoriteArtists.filterNot { it.equals(trimmed, ignoreCase = true) }.toSet()
      favoriteArtists = next
      persistFavoritesInBackground(PREF_KEY_MUSIC_FAVORITE_ARTISTS, next, separator = "\n")
    }
    if (selectedArtistName?.trim()?.equals(trimmed, ignoreCase = true) == true) {
      selectedArtistName = null
    }
    return deleted
  }

  /**
   * Bulk-deletes an entire album and all of its songs from the library.
   */
  fun deleteAlbum(albumName: String, artistName: String = ""): Int {
    val trimmedAlbum = albumName.trim()
    val trimmedArtist = artistName.trim()
    if (trimmedAlbum.isEmpty()) return 0
    val ignoreArtistFilter = trimmedArtist.isEmpty() ||
      trimmedArtist.equals("Various Artists", ignoreCase = true) ||
      MusicPlayerEngine.isSingleFolderAlbumName(trimmedAlbum)
    val matching = allTracks.filter { track ->
      track.album.trim().equals(trimmedAlbum, ignoreCase = true) &&
        (ignoreArtistFilter || track.artist.trim().equals(trimmedArtist, ignoreCase = true))
    }
    val deleted = deleteTracks(matching)
    if (MusicPlayerEngine.isAlbumFavorite(trimmedAlbum, trimmedArtist, favoriteAlbums)) {
      val next = MusicPlayerEngine.toggleFavoriteAlbum(favoriteAlbums, trimmedAlbum, trimmedArtist)
      favoriteAlbums = next
      persistFavoritesInBackground(PREF_KEY_MUSIC_FAVORITE_ALBUMS, next, separator = "\n")
    }
    selectedAlbumKey?.let { key ->
      val keyAlbum = key.substringBefore("|").trim()
      val keyArtist = key.substringAfter("|", "").trim()
      if (
        keyAlbum.equals(trimmedAlbum, ignoreCase = true) &&
        (trimmedArtist.isEmpty() || keyArtist.isEmpty() || keyArtist.equals(trimmedArtist, ignoreCase = true))
      ) {
        selectedAlbumKey = null
      }
    }
    return deleted
  }

  /**
   * Bulk-deletes an entire genre and all of its songs from the library.
   */
  fun deleteGenre(genreName: String): Int {
    val trimmed = genreName.trim()
    if (trimmed.isEmpty()) return 0
    val matching = allTracks.filter { it.genre.trim().equals(trimmed, ignoreCase = true) }
    val deleted = deleteTracks(matching)
    if (favoriteGenres.any { it.equals(trimmed, ignoreCase = true) }) {
      val next = favoriteGenres.filterNot { it.equals(trimmed, ignoreCase = true) }.toSet()
      favoriteGenres = next
      persistFavoritesInBackground(PREF_KEY_MUSIC_FAVORITE_GENRES, next, separator = "\n")
    }
    if (selectedGenreName?.trim()?.equals(trimmed, ignoreCase = true) == true) {
      selectedGenreName = null
    }
    return deleted
  }

  fun updateSeekDrag(fraction: Float) {
    isDraggingSeek = true
    dragSeekFraction = fraction.coerceIn(0f, 1f)
  }

  fun finishSeekDrag() {
    val targetMs = (dragSeekFraction * trackDurationMs).toLong().coerceIn(0L, trackDurationMs)
    isDraggingSeek = false
    seekToPositionMs(targetMs)
  }

  fun seekToPositionMs(positionMs: Long) {
    val targetMs = positionMs.coerceIn(0L, trackDurationMs)
    currentPositionMs = targetMs
    try {
      mediaPlayer?.seekTo(targetMs.toInt())
    } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
    syncSystemMediaControls(forceMetadataUpdate = false)
  }

  fun setPlaybackSpeedValue(speed: Float) {
    if (!speed.isFinite()) return
    val clamped = speed.coerceIn(0.5f, 2.0f)
    playbackSpeed = clamped
    applyPlaybackSpeed(mediaPlayer)
    syncSystemMediaControls(forceMetadataUpdate = false)
  }

  fun cyclePlaybackSpeed() {
    val idx = MusicPlayerEngine.PLAYBACK_SPEED_OPTIONS.indexOfFirst { it == playbackSpeed }
    val nextIdx = if (idx >= 0) (idx + 1) % MusicPlayerEngine.PLAYBACK_SPEED_OPTIONS.size else 2
    setPlaybackSpeedValue(MusicPlayerEngine.PLAYBACK_SPEED_OPTIONS[nextIdx])
  }

  /**
   * Pauses playback when Bluetooth headphones (or active external headphones) disconnect.
   * Returns `true` if playback was active and has now been paused.
   */
  fun onBluetoothHeadphonesDisconnected(): Boolean {
    if (isReleased || !isPlaying) return false
    bluetoothDisconnectPauseCount += 1
    setPlayingState(false)
    return true
  }

  /**
   * Evaluates an incoming audio/Bluetooth disconnect broadcast [Intent] (or action string) and pauses
   * playback if currently playing.
   */
  fun handleAudioDisconnectIntent(intent: Intent?): Boolean {
    if (intent == null) return false
    val action = intent.action
    val btState = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, BluetoothProfile.STATE_DISCONNECTED)
    val prevBtState = intent.getIntExtra(BluetoothProfile.EXTRA_PREVIOUS_STATE, BluetoothProfile.STATE_CONNECTED)
    val scoState = intent.getIntExtra(AudioManager.EXTRA_SCO_AUDIO_STATE, AudioManager.SCO_AUDIO_STATE_DISCONNECTED)
    val prevScoState = intent.getIntExtra(AudioManager.EXTRA_SCO_AUDIO_PREVIOUS_STATE, AudioManager.SCO_AUDIO_STATE_CONNECTED)
    val effectivePrev = if (action == AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED) prevScoState else prevBtState
    if (MusicPlayerEngine.shouldPauseOnAudioDisconnectBroadcast(
        action = action,
        bluetoothState = btState,
        previousBluetoothState = effectivePrev,
        scoAudioState = scoState,
      )
    ) {
      return onBluetoothHeadphonesDisconnected()
    }
    return false
  }

  /**
   * Handles an action from Android system media player controls or media notification buttons.
   */
  fun handleMediaControlAction(action: String?): Boolean {
    if (isReleased || action.isNullOrBlank()) return false
    return when (action) {
      MusicPlayerEngine.ACTION_MEDIA_PLAY -> {
        if (currentTrack == null && allTracks.isNotEmpty()) {
          playTrackInContext(allTracks.first(), allTracks)
        } else {
          setPlayingState(true)
        }
        true
      }
      MusicPlayerEngine.ACTION_MEDIA_PAUSE,
      MusicPlayerEngine.ACTION_MEDIA_STOP -> {
        setPlayingState(false)
        true
      }
      MusicPlayerEngine.ACTION_MEDIA_PLAY_PAUSE -> {
        if (currentTrack == null && allTracks.isNotEmpty()) {
          playTrackInContext(allTracks.first(), allTracks)
        } else {
          togglePlayPause()
        }
        true
      }
      MusicPlayerEngine.ACTION_MEDIA_NEXT -> {
        if (playbackQueue.isEmpty() && allTracks.isNotEmpty()) {
          unshuffledQueue = allTracks
          playbackQueue = allTracks
          currentQueueIndex = 0
        }
        skipToNext(userInitiated = true)
        true
      }
      MusicPlayerEngine.ACTION_MEDIA_PREVIOUS -> {
        if (playbackQueue.isEmpty() && allTracks.isNotEmpty()) {
          unshuffledQueue = allTracks
          playbackQueue = allTracks
          currentQueueIndex = 0
        }
        skipToPrevious()
        true
      }
      MusicPlayerEngine.ACTION_MEDIA_TOGGLE_FAVORITE -> {
        val active = currentTrack ?: allTracks.firstOrNull() ?: return false
        toggleFavorite(active.id)
        true
      }
      MusicPlayerEngine.ACTION_MEDIA_CYCLE_REPEAT -> {
        cycleRepeatMode()
        true
      }
      MusicPlayerEngine.ACTION_MEDIA_CYCLE_SHUFFLE -> {
        cycleShuffleMode()
        true
      }
      else -> false
    }
  }

  /**
   * Handles hardware or Bluetooth AVRCP media button key events.
   */
  fun handleMediaKeyEvent(keyCode: Int, keyAction: Int = KeyEvent.ACTION_DOWN): Boolean {
    if (isReleased || keyAction != KeyEvent.ACTION_DOWN) return false
    return when (keyCode) {
      KeyEvent.KEYCODE_MEDIA_PLAY -> handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_PLAY)
      KeyEvent.KEYCODE_MEDIA_PAUSE,
      KeyEvent.KEYCODE_MEDIA_STOP -> handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_PAUSE)
      KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
      KeyEvent.KEYCODE_HEADSETHOOK -> handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_PLAY_PAUSE)
      KeyEvent.KEYCODE_MEDIA_NEXT -> handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_NEXT)
      KeyEvent.KEYCODE_MEDIA_PREVIOUS -> handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_PREVIOUS)
      else -> false
    }
  }

  private fun requestSystemAudioFocus() {
    val am = audioManager
    if (am == null) {
      hasSystemAudioFocus = true
      return
    }
    try {
      val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val req = (audioFocusRequest as? AudioFocusRequest) ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
          .setAcceptsDelayedFocusGain(true)
          .setOnAudioFocusChangeListener(audioFocusListener, Handler(Looper.getMainLooper()))
          .build()
          .also { audioFocusRequest = it }
        am.requestAudioFocus(req)
      } else {
        @Suppress("DEPRECATION")
        am.requestAudioFocus(
          audioFocusListener,
          AudioManager.STREAM_MUSIC,
          AudioManager.AUDIOFOCUS_GAIN,
        )
      }
      hasSystemAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED ||
        result == AudioManager.AUDIOFOCUS_REQUEST_DELAYED
    } catch (_: Throwable) {
      hasSystemAudioFocus = true
    }
  }

  private fun abandonSystemAudioFocus() {
    hasSystemAudioFocus = false
    pausedForTransientFocusLoss = false
    val am = audioManager ?: return
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        (audioFocusRequest as? AudioFocusRequest)?.let { am.abandonAudioFocusRequest(it) }
      } else {
        @Suppress("DEPRECATION")
        am.abandonAudioFocus(audioFocusListener)
      }
    } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
  }

  private fun initSystemAudioAndMediaControls() {
    if (isInspection || appContext == null) return

    // 1. Register Bluetooth & Audio Becoming Noisy disconnect receiver
    try {
      val disconnectReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
          handleAudioDisconnectIntent(intent)
        }
      }
      val disconnectFilter = IntentFilter().apply {
        addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
        addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
        addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        addAction(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED)
      }
      ContextCompat.registerReceiver(
        appContext,
        disconnectReceiver,
        disconnectFilter,
        ContextCompat.RECEIVER_EXPORTED,
      )
      audioDisconnectReceiver = disconnectReceiver
    } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }

    // 2. Register AudioDeviceCallback for immediate Bluetooth/headphone device removal detection
    try {
      val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
          if (removedDevices == null || !isPlaying) return
          val disconnectedHeadphones = removedDevices.any { device ->
            device.isSink && MusicPlayerEngine.isHeadphoneOrBluetoothAudioDeviceType(device.type)
          }
          if (disconnectedHeadphones) {
            onBluetoothHeadphonesDisconnected()
          }
        }
      }
      audioManager?.registerAudioDeviceCallback(callback, null)
      audioDeviceCallback = callback
    } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }

    // 3. Register Media Control BroadcastReceiver for notification action PendingIntents
    try {
      val controlReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
          handleMediaControlAction(intent?.action)
        }
      }
      val controlFilter = IntentFilter().apply {
        addAction(MusicPlayerEngine.ACTION_MEDIA_PLAY)
        addAction(MusicPlayerEngine.ACTION_MEDIA_PAUSE)
        addAction(MusicPlayerEngine.ACTION_MEDIA_PLAY_PAUSE)
        addAction(MusicPlayerEngine.ACTION_MEDIA_NEXT)
        addAction(MusicPlayerEngine.ACTION_MEDIA_PREVIOUS)
        addAction(MusicPlayerEngine.ACTION_MEDIA_TOGGLE_FAVORITE)
        addAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_REPEAT)
        addAction(MusicPlayerEngine.ACTION_MEDIA_CYCLE_SHUFFLE)
        addAction(MusicPlayerEngine.ACTION_MEDIA_STOP)
      }
      ContextCompat.registerReceiver(
        appContext,
        controlReceiver,
        controlFilter,
        ContextCompat.RECEIVER_NOT_EXPORTED,
      )
      mediaControlReceiver = controlReceiver
    } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }

    // 4. Create Android platform MediaSession for system media player controls (Lock screen, Quick Settings, Bluetooth AVRCP)
    try {
      val session = MediaSession(appContext, "ToolboxMusicPlayerSession")
      val launchIntent = MusicPlayerEngine.createSystemMediaLaunchIntent(appContext)
      val sessionActivityPi = PendingIntent.getActivity(
        appContext,
        MusicPlayerEngine.MEDIA_NOTIFICATION_ID,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      session.setSessionActivity(sessionActivityPi)
      session.setCallback(
        object : MediaSession.Callback() {
          override fun onPlay() {
            handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_PLAY)
          }

          override fun onPause() {
            handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_PAUSE)
          }

          override fun onStop() {
            handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_STOP)
          }

          override fun onSkipToNext() {
            handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_NEXT)
          }

          override fun onSkipToPrevious() {
            handleMediaControlAction(MusicPlayerEngine.ACTION_MEDIA_PREVIOUS)
          }

          override fun onSeekTo(pos: Long) {
            seekToPositionMs(pos)
          }

          override fun onSetPlaybackSpeed(speed: Float) {
            setPlaybackSpeedValue(speed)
          }

          override fun onCustomAction(action: String, extras: Bundle?) {
            handleMediaControlAction(action)
          }

          override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
            val keyEvent: KeyEvent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
            } else {
              @Suppress("DEPRECATION")
              mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
            }
            if (keyEvent != null && handleMediaKeyEvent(keyEvent.keyCode, keyEvent.action)) {
              return true
            }
            return super.onMediaButtonEvent(mediaButtonIntent)
          }
        }
      )
      mediaSession = session
      ensureMediaNotificationChannel()
    } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
  }

  private fun ensureMediaNotificationChannel() {
    val ctx = appContext ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      try {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(MusicPlayerEngine.MEDIA_NOTIFICATION_CHANNEL_ID) == null) {
          val channel = NotificationChannel(
            MusicPlayerEngine.MEDIA_NOTIFICATION_CHANNEL_ID,
            MusicPlayerEngine.MEDIA_NOTIFICATION_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW,
          ).apply {
            description = "System media player controls for the Toolbox Music Player"
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
          }
          nm.createNotificationChannel(channel)
        }
      } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
    }
  }

  internal fun syncSystemMediaControls(
    forceMetadataUpdate: Boolean = false,
    notifyPlatformInBackground: Boolean = false,
  ) {
    val track = currentTrack
    // Strictly reflects the individual song's favorite state (not artist or album favorite status)
    val isFav = track != null && track.id in favoriteIds
    val shuffleIconRes = MusicPlayerEngine.resolveSystemMediaShuffleIconRes(shuffleMode)
    val repeatIconRes = MusicPlayerEngine.resolveSystemMediaRepeatIconRes(repeatMode)
    val favIconRes = MusicPlayerEngine.resolveSystemMediaFavoriteIconRes(isFav)
    val cachedArt = if (track != null && !isInspection) {
      MusicPlayerEngine.getCachedAlbumArtBitmap(track, 360)
    } else {
      null
    }

    val snapshotPositionMs = currentPositionMs
    val snapshotDurationMs = trackDurationMs
    val snapshotIsPlaying = isPlaying
    val snapshotHasAudioFocus = hasSystemAudioFocus
    val snapshotSpeed = playbackSpeed
    val snapshotShuffleMode = shuffleMode
    val snapshotRepeatMode = repeatMode

    systemMediaControlState = if (track == null || isReleased) {
      SystemMediaControlState(isActive = false, hasAudioFocus = false)
    } else {
      SystemMediaControlState(
        isActive = true,
        hasAudioFocus = snapshotHasAudioFocus,
        trackId = track.id,
        title = track.title,
        artist = track.artist,
        album = track.album,
        genre = track.genre,
        durationMs = snapshotDurationMs,
        positionMs = snapshotPositionMs,
        isPlaying = snapshotIsPlaying,
        playbackSpeed = snapshotSpeed,
        isFavorite = isFav,
        shuffleMode = snapshotShuffleMode,
        repeatMode = snapshotRepeatMode,
        shuffleIconRes = shuffleIconRes,
        repeatIconRes = repeatIconRes,
        favoriteIconRes = favIconRes,
        customActionIds = listOf(
          MusicPlayerEngine.ACTION_MEDIA_CYCLE_SHUFFLE,
          MusicPlayerEngine.ACTION_MEDIA_TOGGLE_FAVORITE,
        ),
        hasArtworkBitmap = cachedArt != null,
        actions = MusicPlayerEngine.SYSTEM_MEDIA_PLAYBACK_ACTIONS,
      )
    }

    if (isInspection || appContext == null) return
    val session = mediaSession ?: return

    var shouldRefreshWidgets = false
    val applyPlatformSync = {
      if (track == null || isReleased) {
        shouldRefreshWidgets = lastNotifiedTrackId != null || lastSyncedMediaMetadataTrackId != null
        try {
          session.isActive = false
          val stopState = PlaybackState.Builder()
            .setState(PlaybackState.STATE_STOPPED, 0L, 0f)
            .setActions(MusicPlayerEngine.SYSTEM_MEDIA_PLAYBACK_ACTIONS)
            .build()
          session.setPlaybackState(stopState)
        } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
        try {
          val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
          nm?.cancel(MusicPlayerEngine.MEDIA_NOTIFICATION_ID)
        } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
        lastSyncedMediaMetadataTrackId = null
        lastSyncedMediaMetadataDurationMs = -1L
        lastSyncedMediaArtworkBitmap = null
        lastNotifiedTrackId = null
        lastNotifiedIsPlaying = null
        lastNotifiedShuffleIconRes = 0
        lastNotifiedRepeatIconRes = 0
        lastNotifiedFavoriteIconRes = 0
        lastNotifiedArtworkBitmap = null
        lastNotifiedColorRgb = 0
      } else {
        // 1. Update PlaybackState (isolated try/catch so metadata/notification errors never block transport state):
        //    - CustomAction 0 (left of playback controls): Shuffle (cycles OFF -> SHUFFLE -> SMART_SHUFFLE)
        //    - Transport controls: Previous / Play-Pause / Next
        //    - CustomAction 1 (right of playback controls): Star / Favorite for the individual song (reflects track.id in favoriteIds)
        try {
          session.isActive = true
          val stateInt = if (snapshotIsPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
          val effectiveSpeed = if (snapshotIsPlaying) snapshotSpeed else 0f
          val shuffleLabel = MusicPlayerEngine.resolveSystemMediaShuffleLabel(snapshotShuffleMode)
          val favLabel = MusicPlayerEngine.resolveSystemMediaFavoriteLabel(isFav)
          val playbackState = PlaybackState.Builder()
            .setState(stateInt, snapshotPositionMs.coerceAtLeast(0L), effectiveSpeed)
            .setActions(MusicPlayerEngine.SYSTEM_MEDIA_PLAYBACK_ACTIONS)
            .addCustomAction(
              PlaybackState.CustomAction.Builder(
                MusicPlayerEngine.ACTION_MEDIA_CYCLE_SHUFFLE,
                shuffleLabel,
                shuffleIconRes,
              ).build()
            )
            .addCustomAction(
              PlaybackState.CustomAction.Builder(
                MusicPlayerEngine.ACTION_MEDIA_TOGGLE_FAVORITE,
                favLabel,
                favIconRes,
              ).build()
            )
            .build()
          session.setPlaybackState(playbackState)
        } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }

        // 2. Load artwork asynchronously if not yet in memory
        if (cachedArt == null && mediaArtworkLoadJob?.isActive != true) {
          val targetId = track.id
          mediaArtworkLoadJob = scope.launch {
            try {
              val loadedArt = MusicPlayerEngine.loadAlbumArtBitmapAsync(track, sizePx = 360)
              if (!isReleased && currentTrack?.id == targetId && loadedArt != lastSyncedMediaArtworkBitmap) {
                syncSystemMediaControls(forceMetadataUpdate = true)
              }
            } catch (_: kotlinx.coroutines.CancellationException) {
              throw kotlinx.coroutines.CancellationException()
            } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
          }
        }

        val safeMediaArt = MusicPlayerEngine.prepareSystemMediaArtworkBitmap(cachedArt, maxDimPx = 240)

        // 3. Update MediaMetadata when track, duration, or artwork changes (bounded below Binder IPC limits)
        val metadataChanged = forceMetadataUpdate ||
          lastSyncedMediaMetadataTrackId != track.id ||
          lastSyncedMediaMetadataDurationMs != snapshotDurationMs ||
          lastSyncedMediaArtworkBitmap !== cachedArt
        if (metadataChanged) {
          lastSyncedMediaMetadataTrackId = track.id
          lastSyncedMediaMetadataDurationMs = snapshotDurationMs
          lastSyncedMediaArtworkBitmap = cachedArt

          fun buildBaseMetadataBuilder(): MediaMetadata.Builder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, track.id)
            .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, track.album)
            .putString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST, track.artist)
            .putString(MediaMetadata.METADATA_KEY_GENRE, track.genre)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, snapshotDurationMs)
            .putLong(MediaMetadata.METADATA_KEY_TRACK_NUMBER, track.trackNumber.toLong())
            .putLong(MediaMetadata.METADATA_KEY_YEAR, track.year.toLong())

          try {
            val metaBuilder = buildBaseMetadataBuilder()
            if (safeMediaArt != null) {
              metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, safeMediaArt)
              metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ART, safeMediaArt)
            }
            session.setMetadata(metaBuilder.build())
          } catch (_: Throwable) {
            // Fallback without duplicate bitmap keys if OEM Binder buffer is tight
            try {
              val fallbackBuilder = buildBaseMetadataBuilder()
              val compactArt = MusicPlayerEngine.prepareSystemMediaArtworkBitmap(cachedArt, maxDimPx = 144)
              if (compactArt != null) {
                fallbackBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, compactArt)
              }
              session.setMetadata(fallbackBuilder.build())
            } catch (_: Throwable) {
              try {
                session.setMetadata(buildBaseMetadataBuilder().build())
              } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
            }
          }
        }

        // 4. Only post/update the MediaStyle Notification when notification-visible fields change
        val notifPalette = MusicPlayerEngine.resolveTrackPalette(track)
        val notifColorRgb = ((notifPalette.dominantColor.red * 255f).roundToInt().coerceIn(0, 255) shl 16) or
          ((notifPalette.dominantColor.green * 255f).roundToInt().coerceIn(0, 255) shl 8) or
          (notifPalette.dominantColor.blue * 255f).roundToInt().coerceIn(0, 255)

        val notificationNeedsUpdate = forceMetadataUpdate ||
          lastNotifiedTrackId != track.id ||
          lastNotifiedIsPlaying != snapshotIsPlaying ||
          lastNotifiedShuffleIconRes != shuffleIconRes ||
          lastNotifiedFavoriteIconRes != favIconRes ||
          lastNotifiedRepeatIconRes != repeatIconRes ||
          lastNotifiedArtworkBitmap !== cachedArt ||
          lastNotifiedColorRgb != notifColorRgb
        if (notificationNeedsUpdate) {
          shouldRefreshWidgets = true
          lastNotifiedTrackId = track.id
          lastNotifiedIsPlaying = snapshotIsPlaying
          lastNotifiedShuffleIconRes = shuffleIconRes
          lastNotifiedFavoriteIconRes = favIconRes
          lastNotifiedRepeatIconRes = repeatIconRes
          lastNotifiedArtworkBitmap = cachedArt
          lastNotifiedColorRgb = notifColorRgb
          try {
            postSystemMediaNotification(
              track = track,
              isPlayingSnapshot = snapshotIsPlaying,
              shuffleModeSnapshot = snapshotShuffleMode,
              isFavorite = isFav,
              shuffleIconRes = shuffleIconRes,
              favIconRes = favIconRes,
              notifColorRgb = notifColorRgb,
              artworkBitmap = safeMediaArt,
              session = session,
            )
          } catch (_: Throwable) {
            try {
              postSystemMediaNotification(
                track = track,
                isPlayingSnapshot = snapshotIsPlaying,
                shuffleModeSnapshot = snapshotShuffleMode,
                isFavorite = isFav,
                shuffleIconRes = shuffleIconRes,
                favIconRes = favIconRes,
                notifColorRgb = notifColorRgb,
                artworkBitmap = null,
                session = session,
              )
            } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
          }
        }
      }
    }

    if (notifyPlatformInBackground) {
      mediaControlSyncJob?.cancel()
      mediaControlSyncJob = scope.launch(ioCoroutineContext) {
        applyPlatformSync()
        if (shouldRefreshWidgets) {
          MusicPlayerEngine.refreshAllWidgetsForMediaStateChange(appContext)
        }
      }
    } else {
      applyPlatformSync()
      if (shouldRefreshWidgets) {
        MusicPlayerEngine.refreshAllWidgetsForMediaStateChange(appContext)
      }
    }
  }

  private fun buildMediaActionPendingIntent(action: String, requestCode: Int): PendingIntent {
    val intent = Intent(appContext, MusicMediaControlReceiver::class.java).apply {
      this.action = action
      setPackage(appContext?.packageName)
      putExtra(MusicPlayerEngine.EXTRA_FROM_INTERNAL_MEDIA_NOTIFICATION, true)
    }
    return PendingIntent.getBroadcast(
      appContext,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun postSystemMediaNotification(
    track: MusicTrack,
    isPlayingSnapshot: Boolean,
    shuffleModeSnapshot: MusicShuffleMode,
    isFavorite: Boolean,
    shuffleIconRes: Int,
    favIconRes: Int,
    notifColorRgb: Int,
    artworkBitmap: Bitmap?,
    session: MediaSession,
  ) {
    val ctx = appContext ?: return
    ensureMediaNotificationChannel()
    val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    if (
      !dev.knoir.toolbox.ui.main.NavigationPreferencesBridge.isPermissionGranted(
        dev.knoir.toolbox.ui.main.AppPermission.POST_NOTIFICATIONS,
      )
    ) {
      try {
        nm.cancel(MusicPlayerEngine.MEDIA_NOTIFICATION_ID)
      } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
      return
    }
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(
        ctx,
        Manifest.permission.POST_NOTIFICATIONS,
      ) != PackageManager.PERMISSION_GRANTED
    ) {
      return
    }

    val launchIntent = MusicPlayerEngine.createSystemMediaLaunchIntent(ctx)
    val contentPi = PendingIntent.getActivity(
      ctx,
      MusicPlayerEngine.MEDIA_NOTIFICATION_ID,
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val shuffleAction = Notification.Action.Builder(
      Icon.createWithResource(ctx, shuffleIconRes),
      MusicPlayerEngine.resolveSystemMediaShuffleLabel(shuffleModeSnapshot),
      buildMediaActionPendingIntent(MusicPlayerEngine.ACTION_MEDIA_CYCLE_SHUFFLE, 100),
    ).build()

    val prevAction = Notification.Action.Builder(
      Icon.createWithResource(ctx, R.drawable.ic_media_skip_previous),
      "Previous",
      buildMediaActionPendingIntent(MusicPlayerEngine.ACTION_MEDIA_PREVIOUS, 101),
    ).build()

    val playPauseIcon = if (isPlayingSnapshot) {
      R.drawable.ic_media_pause
    } else {
      R.drawable.ic_media_play
    }
    val playPauseTitle = if (isPlayingSnapshot) "Pause" else "Play"
    val playPauseAction = Notification.Action.Builder(
      Icon.createWithResource(ctx, playPauseIcon),
      playPauseTitle,
      buildMediaActionPendingIntent(MusicPlayerEngine.ACTION_MEDIA_PLAY_PAUSE, 102),
    ).build()

    val nextAction = Notification.Action.Builder(
      Icon.createWithResource(ctx, R.drawable.ic_media_skip_next),
      "Next",
      buildMediaActionPendingIntent(MusicPlayerEngine.ACTION_MEDIA_NEXT, 103),
    ).build()

    val favoriteAction = Notification.Action.Builder(
      Icon.createWithResource(ctx, favIconRes),
      MusicPlayerEngine.resolveSystemMediaFavoriteLabel(isFavorite),
      buildMediaActionPendingIntent(MusicPlayerEngine.ACTION_MEDIA_TOGGLE_FAVORITE, 104),
    ).build()

    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Notification.Builder(ctx, MusicPlayerEngine.MEDIA_NOTIFICATION_CHANNEL_ID)
    } else {
      @Suppress("DEPRECATION")
      Notification.Builder(ctx)
    }

    val mediaStyle = Notification.MediaStyle()
      .setMediaSession(session.sessionToken)
      .setShowActionsInCompactView(1, 2, 3)

    builder
      .setSmallIcon(R.drawable.ic_tool_music_player_foreground)
      .setContentTitle(track.title)
      .setContentText("${track.artist} • ${track.album}")
      .setSubText(track.genre)
      .setContentIntent(contentPi)
      .setDeleteIntent(buildMediaActionPendingIntent(MusicPlayerEngine.ACTION_MEDIA_STOP, 105))
      .setVisibility(Notification.VISIBILITY_PUBLIC)
      .setCategory(Notification.CATEGORY_TRANSPORT)
      .setOngoing(isPlayingSnapshot)
      .setAutoCancel(false)
      .setOnlyAlertOnce(true)
      .setColor((0xFF000000 or (notifColorRgb.toLong() and 0xFFFFFFL)).toInt())
      .setStyle(mediaStyle)
      .addAction(shuffleAction)
      .addAction(prevAction)
      .addAction(playPauseAction)
      .addAction(nextAction)
      .addAction(favoriteAction)

    if (artworkBitmap != null) {
      builder.setLargeIcon(artworkBitmap)
    }

    try {
      nm.notify(MusicPlayerEngine.MEDIA_NOTIFICATION_ID, builder.build())
      dev.knoir.toolbox.ui.main.NavigationPreferencesBridge.activeRepository?.recordPermissionUsage(
        dev.knoir.toolbox.ui.main.AppPermission.POST_NOTIFICATIONS,
        Tool.MUSIC,
      )
    } catch (_: SecurityException) {}
  }

  private fun releaseSystemAudioAndMediaControls() {
    abandonSystemAudioFocus()
    val ctx = appContext
    if (ctx != null) {
      audioDisconnectReceiver?.let { receiver ->
        try {
          ctx.unregisterReceiver(receiver)
        } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
      }
      mediaControlReceiver?.let { receiver ->
        try {
          ctx.unregisterReceiver(receiver)
        } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
      }
      audioDeviceCallback?.let { cb ->
        try {
          audioManager?.unregisterAudioDeviceCallback(cb)
        } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
      }
      try {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(MusicPlayerEngine.MEDIA_NOTIFICATION_ID)
      } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
    }
    audioDisconnectReceiver = null
    mediaControlReceiver = null
    audioDeviceCallback = null
    mediaSession?.let { session ->
      try {
        session.isActive = false
        session.release()
      } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
    }
    mediaSession = null
    systemMediaControlState = SystemMediaControlState(isActive = false)
  }

  fun cycleSleepTimer() {
    selectSleepTimer(sleepTimerPreset.next())
  }

  fun selectSleepTimer(preset: SleepTimerPreset) {
    sleepTimerPreset = preset
    sleepRemainingMs = preset.durationMs
    sleepTimerJob?.cancel()
    if (preset != SleepTimerPreset.OFF && sleepRemainingMs > 0L) {
      sleepTimerJob = scope.launch {
        while (isActive && !isReleased && sleepTimerPreset != SleepTimerPreset.OFF && sleepRemainingMs > 0L) {
          delay(1000L)
          sleepRemainingMs = (sleepRemainingMs - 1000L).coerceAtLeast(0L)
          if (sleepRemainingMs == 0L) {
            setPlayingState(false)
            sleepTimerPreset = SleepTimerPreset.OFF
          }
        }
      }
    }
  }

  /**
   * Releases all resources (MediaPlayer and background coroutines) when the host Activity is destroyed.
   */
  fun release() {
    if (isReleased) return
    isReleased = true
    if (MusicPlayerEngine.activeSessionState === this) {
      MusicPlayerEngine.activeSessionState = null
    }
    flushPlayStats()
    progressJob?.cancel()
    sleepTimerJob?.cancel()
    libraryLoadJob?.cancel()
    lyricsIndexJob?.cancel()
    lyricsGenerationJobs.values.forEach { it.cancel() }
    lyricsGenerationJobs.clear()
    paletteLoadJob?.cancel()
    mediaArtworkLoadJob?.cancel()
    favoritesRecalcJob?.cancel()
    statsAndSortRecalcJob?.cancel()
    libraryRebuildJob?.cancel()
    prefsPersistJob?.cancel()
    playStatsPersistJob?.cancel()
    mediaControlSyncJob?.cancel()
    scope.cancel()
    releaseMediaPlayer()
    releaseSystemAudioAndMediaControls()
  }
}


