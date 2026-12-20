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
 * Represents a storage folder in the Music Player tool (either the default `/Music` folder or a
 * user-added custom folder via Android's scoped storage access).
 */
@Immutable
data class MusicFolder(
  val folderName: String,
  val displayPath: String,
  val treeUri: String? = null,
  val customAbsolutePath: String? = null,
  val isCustom: Boolean = customAbsolutePath != null ||
    !(displayPath.equals("/Music", ignoreCase = true) || folderName.equals("Music", ignoreCase = true)),
) {
  val isDefaultMusicFolder: Boolean
    get() = !isCustom &&
      customAbsolutePath == null &&
      (displayPath.equals("/Music", ignoreCase = true) || folderName.equals("Music", ignoreCase = true))

  val pillLabel: String
    get() = folderName.ifBlank { displayPath.trim('/').substringAfterLast('/').ifBlank { "Music" } }

  val folderPath: String
    get() = displayPath

  val absolutePath: String?
    get() = customAbsolutePath
}

val DEFAULT_MUSIC_SCOPED_FOLDER = MusicFolder(
  folderName = "Music",
  displayPath = "/Music",
)

/**
 * Link to a preferred music or audio streaming app displayed in the floating bottom pill bar
 * on the Music Player Home view.
 */
@Immutable
data class PreferredMusicAppLink(
  val id: String,
  val label: String,
  val packageName: String,
  val webUrl: String = "",
  val accentRgb: Int = 0x1DB954,
  val isCustom: Boolean = false,
  val isInstalled: Boolean = false,
)

val DEFAULT_SCOPED_MUSIC_FOLDER_NAMES: List<String> = listOf("Music", "Audio", "Recordings")
val FULL_FILES_DEFAULT_MUSIC_FOLDER_NAMES: List<String> = listOf("Music", "Audio", "Recordings", "Download")
val DEFAULT_MUSIC_FOLDER_NAMES: List<String> = FULL_FILES_DEFAULT_MUSIC_FOLDER_NAMES
val SINGLE_ALBUM_FOLDER_NAMES: Set<String> = setOf("Audio", "Recordings")

/**
 * Primary library browse tabs in the Music Player tool.
 */
enum class MusicLibraryTab(
  val displayName: String,
) {
  HOME("Home"),
  PLAYLISTS("Playlists"),
  SONGS("Songs"),
  ALBUMS("Albums"),
  ARTISTS("Artists"),
  GENRES("Genres"),
  ;

  companion object {
    val DEFAULT: MusicLibraryTab = HOME

    fun fromNameOrDefault(name: String?): MusicLibraryTab {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find { it.name.equals(name.trim(), ignoreCase = true) } ?: DEFAULT
    }
  }
}

/**
 * View presentation modes for Artist, Album, Song, and Genre tabs.
 */
enum class MusicViewMode(
  val displayName: String,
) {
  LIST("List"),
  CARD("Card"),
  ;

  fun toggle(): MusicViewMode = if (this == LIST) CARD else LIST

  companion object {
    val DEFAULT: MusicViewMode = LIST

    fun fromNameOrDefault(name: String?): MusicViewMode {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find { it.name.equals(name.trim(), ignoreCase = true) } ?: DEFAULT
    }
  }
}

/**
 * Shuffle modes for playback queue ordering.
 */
enum class MusicShuffleMode(
  val displayName: String,
) {
  OFF("Shuffle Off"),
  SHUFFLE("Shuffle"),
  SMART_SHUFFLE("Smart Shuffle"),
  ;

  val isEnabled: Boolean
    get() = this != OFF

  fun next(): MusicShuffleMode = when (this) {
    OFF -> SHUFFLE
    SHUFFLE -> SMART_SHUFFLE
    SMART_SHUFFLE -> OFF
  }

  companion object {
    fun fromNameOrDefault(name: String?): MusicShuffleMode {
      if (name.isNullOrBlank()) return OFF
      if (name.equals("true", ignoreCase = true)) return SHUFFLE
      if (name.equals("false", ignoreCase = true)) return OFF
      return entries.find { it.name.equals(name.trim(), ignoreCase = true) } ?: OFF
    }
  }
}

/**
 * Repeat modes for playback queue progression.
 */
enum class MusicRepeatMode(
  val displayName: String,
) {
  OFF("Repeat Off"),
  REPEAT_ALL("Repeat All"),
  REPEAT_ONE("Repeat One"),
  ;

  fun next(): MusicRepeatMode = when (this) {
    OFF -> REPEAT_ALL
    REPEAT_ALL -> REPEAT_ONE
    REPEAT_ONE -> OFF
  }

  companion object {
    fun fromNameOrDefault(name: String?): MusicRepeatMode {
      if (name.isNullOrBlank()) return OFF
      return entries.find { it.name.equals(name.trim(), ignoreCase = true) } ?: OFF
    }
  }
}

/**
 * Sorting options for tracks in the Music Player.
 */
enum class MusicSortOrder(
  val displayName: String,
) {
  TITLE_ASC("Title (A to Z)"),
  TITLE_DESC("Title (Z to A)"),
  ARTIST_ASC("Artist (A to Z)"),
  ALBUM_ASC("Album (A to Z)"),
  DURATION_DESC("Duration (Longest)"),
  DURATION_ASC("Duration (Shortest)"),
  YEAR_DESC("Year (Newest)"),
  MOST_PLAYED("Most Played"),
  RECENTLY_PLAYED("Recently Played"),
  RANDOM("Random"),
  ;

  companion object {
    val DEFAULT: MusicSortOrder = TITLE_ASC

    fun fromNameOrDefault(name: String?): MusicSortOrder {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find { it.name.equals(name.trim(), ignoreCase = true) } ?: DEFAULT
    }
  }
}

/**
 * Grouping options for organizing items in the Music Player Songs and Albums views.
 */
enum class MusicGroupOption(
  val displayName: String,
) {
  ALBUM("Album"),
  ARTIST("Artist"),
  GENRE("Genre"),
  YEAR("Year"),
  NONE("None"),
  ;

  companion object {
    val DEFAULT: MusicGroupOption = NONE

    val SONGS_OPTIONS: List<MusicGroupOption> = listOf(ALBUM, ARTIST, GENRE, YEAR, NONE)
    val ALBUMS_OPTIONS: List<MusicGroupOption> = listOf(ARTIST, GENRE, YEAR, NONE)

    fun fromNameOrDefault(name: String?): MusicGroupOption {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find { it.name.equals(name.trim(), ignoreCase = true) } ?: DEFAULT
    }
  }
}

/**
 * Holds a combined group-by and sort-by configuration for a Music Player section or folder.
 */
@Immutable
data class MusicSortGroupConfig(
  val groupOption: MusicGroupOption = MusicGroupOption.DEFAULT,
  val sortOrder: MusicSortOrder = MusicSortOrder.DEFAULT,
)

/**
 * Sleep timer presets for automatic playback pause.
 */
enum class SleepTimerPreset(
  val label: String,
  val durationMs: Long,
) {
  OFF("Off", 0L),
  TEN_MIN("10 min", 10 * 60_000L),
  FIFTEEN_MIN("15 min", 15 * 60_000L),
  TWENTY_MIN("20 min", 20 * 60_000L),
  THIRTY_MIN("30 min", 30 * 60_000L),
  SIXTY_MIN("60 min", 60 * 60_000L),
  ;

  fun next(): SleepTimerPreset {
    val values = entries
    return values[(ordinal + 1) % values.size]
  }
}

/**
 * Color palette extracted from a track or album's artwork [Bitmap] so the Music Player
 * background, mini-player bar, and controls dynamically follow the album art.
 */
@Immutable
data class AlbumArtPalette(
  val dominantColor: Color,
  val secondaryColor: Color,
  val accentColor: Color,
  val darkSurfaceColor: Color,
  val deepBackgroundColor: Color,
  val onBackgroundColor: Color,
  val onSecondaryBackgroundColor: Color,
  val dominantHex: String,
  val secondaryHex: String,
  val accentHex: String,
)

/**
 * Represents a single music track in the library.
 */
@Immutable
data class MusicTrack(
  val id: String,
  val title: String,
  val artist: String,
  val album: String,
  val genre: String,
  val durationMs: Long,
  val trackNumber: Int = 1,
  val year: Int = 2026,
  val file: File? = null,
  val sizeBytes: Long = 0L,
  val lastModifiedMs: Long = 0L,
  val artworkPrimaryRgb: Int = 0x5E35B1,
  val artworkSecondaryRgb: Int = 0x1E88E5,
  val artworkAccentRgb: Int = 0xFF80AB,
  val isSampleTrack: Boolean = false,
  val sampleBaseFreqHz: Double = 261.63,
  val bitrateKbps: Int = 320,
  val sampleRateHz: Int = 44_100,
  val channels: Int = 2,
) {
  val durationFormatted: String = AudioRecorderEngine.formatDurationMs(durationMs)

  val sizeFormatted: String
    get() = if (sizeBytes > 0L) FileManagerEngine.formatFileSize(sizeBytes) else "2.4 MB"

  val trackNumberFormatted: String
    get() = "#$trackNumber"

  val formatLabel: String
    get() {
      val ext = file?.extension?.uppercase(Locale.US)?.takeIf { it.isNotEmpty() }
      return when {
        ext != null -> "$ext Audio"
        isSampleTrack -> "WAV (16-bit PCM)"
        else -> "MP3 Audio"
      }
    }

  val bitrateFormatted: String
    get() = "${bitrateKbps.coerceAtLeast(64)} kbps"

  val sampleRateFormatted: String
    get() = String.format(Locale.US, "%.1f kHz", sampleRateHz.coerceAtLeast(8_000) / 1000.0)

  val channelsLabel: String
    get() = if (channels <= 1) "Mono (1 ch)" else "Stereo ($channels ch)"

  val sourceLabel: String
    get() = file?.name ?: if (isSampleTrack) "${id}.wav (Sample Library)" else "${title}.mp3"
}

/**
 * Represents an Album aggregated from tracks in the library.
 */
@Immutable
data class MusicAlbum(
  val name: String,
  val artist: String,
  val year: Int,
  val genre: String,
  val tracks: List<MusicTrack>,
) {
  val key: String = "$name|$artist"
  val songCount: Int = tracks.size
  val totalDurationMs: Long = tracks.sumOf { it.durationMs }
  val totalDurationFormatted: String = AudioRecorderEngine.formatDurationMs(totalDurationMs)
  val representativeTrack: MusicTrack? = tracks.firstOrNull()
  val summaryText: String = run {
    val countLabel = if (songCount == 1) "1 song" else "$songCount songs"
    "$artist • $countLabel"
  }
  private val trackIdSet: Set<String> =
    if (tracks.isEmpty()) emptySet() else tracks.mapTo(HashSet(tracks.size)) { it.id }

  fun containsTrack(trackId: String?): Boolean = !trackId.isNullOrBlank() && trackId in trackIdSet
}

/**
 * Represents an Artist aggregated from tracks and albums in the library.
 */
@Immutable
data class MusicArtist(
  val name: String,
  val albums: List<MusicAlbum>,
  val tracks: List<MusicTrack>,
) {
  val albumCount: Int = albums.size
  val songCount: Int = tracks.size
  val totalDurationMs: Long = tracks.sumOf { it.durationMs }
  val totalDurationFormatted: String = AudioRecorderEngine.formatDurationMs(totalDurationMs)
  val representativeTrack: MusicTrack? = tracks.firstOrNull()
  val genres: List<String> = if (tracks.isEmpty()) emptyList() else tracks.map { it.genre }.distinct()
  val summaryText: String = run {
    val albumLabel = if (albumCount == 1) "1 album" else "$albumCount albums"
    val songLabel = if (songCount == 1) "1 song" else "$songCount songs"
    "$albumLabel • $songLabel"
  }
  private val trackIdSet: Set<String> =
    if (tracks.isEmpty()) emptySet() else tracks.mapTo(HashSet(tracks.size)) { it.id }

  fun containsTrack(trackId: String?): Boolean = !trackId.isNullOrBlank() && trackId in trackIdSet
}

/**
 * Represents a musical Genre aggregated from tracks in the library.
 */
@Immutable
data class MusicGenre(
  val name: String,
  val tracks: List<MusicTrack>,
  val albums: List<MusicAlbum>,
  val artists: List<String>,
) {
  val songCount: Int = tracks.size
  val albumCount: Int = albums.size
  val artistCount: Int = artists.size
  val totalDurationMs: Long = tracks.sumOf { it.durationMs }
  val totalDurationFormatted: String = AudioRecorderEngine.formatDurationMs(totalDurationMs)
  val representativeTrack: MusicTrack? = tracks.firstOrNull()
  val summaryText: String = run {
    val songLabel = if (songCount == 1) "1 song" else "$songCount songs"
    val artistLabel = if (artistCount == 1) "1 artist" else "$artistCount artists"
    "$songLabel • $artistLabel"
  }
  private val trackIdSet: Set<String> =
    if (tracks.isEmpty()) emptySet() else tracks.mapTo(HashSet(tracks.size)) { it.id }

  fun containsTrack(trackId: String?): Boolean = !trackId.isNullOrBlank() && trackId in trackIdSet
}

/**
 * Persisted playback statistics for a single track.
 */
@Immutable
data class TrackPlayStats(
  val playCount: Int = 0,
  val totalPlayTimeMs: Long = 0L,
  val lastPlayedAtMs: Long = 0L,
  val skipCount: Int = 0,
) {
  companion object {
    /**
     * Maximum points contributed by recency (1/4 of a single play's 60,000 points),
     * weighting recent plays into Most Played without overpowering play count or full plays.
     */
    const val MAX_RECENCY_BONUS_POINTS = 15_000L
  }

  /**
   * Computes a bounded recency bonus (`0..MAX_RECENCY_BONUS_POINTS`) from [lastPlayedAtMs]
   * relative to [referenceTimeMs] so recently played tracks receive a light boost in Most Played
   * without overpowering play count, calculated full plays, or total listen time.
   */
  fun recencyBonusPoints(referenceTimeMs: Long = 0L): Long {
    if (lastPlayedAtMs <= 0L || !hasBeenPlayed) return 0L
    return if (referenceTimeMs > 0L) {
      val ref = max(referenceTimeMs, lastPlayedAtMs)
      val ageMs = (ref - lastPlayedAtMs).coerceAtLeast(0L)
      val decay = 1.0 / (1.0 + kotlin.math.ln(1.0 + ageMs.toDouble()) / 10.0)
      (MAX_RECENCY_BONUS_POINTS.toDouble() * decay).roundToLong()
    } else {
      val scale = kotlin.math.ln(1.0 + lastPlayedAtMs.toDouble()) /
        kotlin.math.ln(1.0 + 2_000_000_000_000.0)
      (MAX_RECENCY_BONUS_POINTS.toDouble() * scale.coerceIn(0.0, 1.0)).roundToLong()
    }
  }

  /**
   * Combined engagement score blending play count and total listen time:
   * each play contributes 60,000 points (equivalent to 1 minute of listening) plus 1 point per
   * millisecond of actual listen time, a light recency bonus, and a tie-breaker penalty per skip.
   */
  val engagementScore: Long
    get() = playCount.toLong() * 60_000L + totalPlayTimeMs + recencyBonusPoints() - skipCount.toLong() * 25L

  /**
   * Number of equivalent full track completions based on [totalPlayTimeMs] divided by [trackDurationMs].
   */
  fun calculatedFullPlays(trackDurationMs: Long): Double {
    if (totalPlayTimeMs <= 0L) return 0.0
    val safeDurationMs = trackDurationMs.coerceAtLeast(1_000L).toDouble()
    return totalPlayTimeMs.toDouble() / safeDurationMs
  }

  /**
   * Human-friendly formatted value for [calculatedFullPlays] (e.g. "0", "2", or "1.5").
   */
  fun formattedFullPlays(trackDurationMs: Long): String {
    val fullPlays = calculatedFullPlays(trackDurationMs)
    if (fullPlays < 0.05) return "0"
    val roundedTenths = (fullPlays * 10.0).roundToLong()
    return if (roundedTenths % 10L == 0L) {
      (roundedTenths / 10L).toString()
    } else {
      String.format(Locale.US, "%.1f", roundedTenths / 10.0)
    }
  }

  /**
   * Track-aware engagement score used to sort the Most Played playlist:
   * combines play count, calculated full plays (60,000 points per full play), and total listen time,
   * with a light recency bonus from [lastPlayedAtMs] and skips weighted very lightly (-25 points per skip,
   * or `0` when [ignoreSkips] is `true`).
   */
  fun engagementScoreForTrack(
    trackDurationMs: Long,
    referenceTimeMs: Long = 0L,
    ignoreSkips: Boolean = false,
  ): Long {
    val fullPlaysScore = (calculatedFullPlays(trackDurationMs) * 60_000.0).roundToLong()
    val skipPenalty = if (ignoreSkips) 0L else skipCount.toLong() * 25L
    val recencyBonus = recencyBonusPoints(referenceTimeMs)
    return playCount.toLong() * 60_000L + fullPlaysScore + totalPlayTimeMs + recencyBonus - skipPenalty
  }

  val hasBeenPlayed: Boolean
    get() = playCount > 0 || totalPlayTimeMs > 0L || lastPlayedAtMs > 0L

  val hasRecordedActivity: Boolean
    get() = hasBeenPlayed || skipCount > 0

  val totalPlayTimeFormatted: String
    get() = AudioRecorderEngine.formatDurationMs(totalPlayTimeMs)

  val lastPlayedFormatted: String
    get() = if (lastPlayedAtMs > 0L) FileManagerEngine.formatTimestamp(lastPlayedAtMs) else "Never"
}

/**
 * Persisted metadata entry for a user-saved Playlist.
 */
@Immutable
data class SavedPlaylistEntry(
  val id: String,
  val name: String,
  val trackIds: List<String>,
  val createdAtMs: Long = 0L,
)

/**
 * Represents a resolved Playlist of tracks in the Music Player.
 */
@Immutable
data class MusicPlaylist(
  val id: String,
  val name: String,
  val tracks: List<MusicTrack>,
  val createdAtMs: Long = 0L,
  val subtitle: String = "",
  val isGeneratedHomeMix: Boolean = false,
) {
  val isFavorites: Boolean = id == MusicPlayerEngine.FAVORITES_PLAYLIST_ID
  val isMostPlayed: Boolean = id == MusicPlayerEngine.MOST_PLAYED_PLAYLIST_ID
  val isRecentlyPlayed: Boolean = id == MusicPlayerEngine.RECENTLY_PLAYED_PLAYLIST_ID
  val isBuiltIn: Boolean = isFavorites || isMostPlayed || isRecentlyPlayed || isGeneratedHomeMix
  val songCount: Int = tracks.size
  val totalDurationMs: Long = tracks.sumOf { it.durationMs }
  val totalDurationFormatted: String = AudioRecorderEngine.formatDurationMs(totalDurationMs)
  val representativeTrack: MusicTrack? = tracks.firstOrNull()
  val artists: List<String> = if (tracks.isEmpty()) emptyList() else tracks.map { it.artist }.distinct()
  val genres: List<String> =
    if (tracks.isEmpty()) emptyList() else tracks.map { it.genre }.filter { it.isNotBlank() }.distinct()
  val summaryText: String = run {
    val songLabel = if (songCount == 1) "1 song" else "$songCount songs"
    if (subtitle.isNotBlank()) {
      "$subtitle • $songLabel • $totalDurationFormatted"
    } else {
      "$songLabel • $totalDurationFormatted"
    }
  }
  private val trackIdSet: Set<String> =
    if (tracks.isEmpty()) emptySet() else tracks.mapTo(HashSet(tracks.size)) { it.id }

  fun containsTrack(trackId: String?): Boolean = !trackId.isNullOrBlank() && trackId in trackIdSet
}

/**
 * Seed specification for generating a contextual ~1-hour Mix playlist from a Song, Artist,
 * Album, or Genre context menu.
 */
sealed class MusicMixSeed {
  abstract val displayName: String
  abstract val kindLabel: String

  data class Song(val track: MusicTrack) : MusicMixSeed() {
    override val displayName: String get() = track.title
    override val kindLabel: String get() = "Song"
  }

  data class Artist(val artist: MusicArtist) : MusicMixSeed() {
    override val displayName: String get() = artist.name
    override val kindLabel: String get() = "Artist"
  }

  data class Album(val album: MusicAlbum) : MusicMixSeed() {
    override val displayName: String get() = album.name
    override val kindLabel: String get() = "Album"
  }

  data class Genre(val genre: MusicGenre) : MusicMixSeed() {
    override val displayName: String get() = genre.name
    override val kindLabel: String get() = "Genre"
  }
}

/**
 * Represents a grouped section of [MusicTrack] items under a common [title] header.
 */
@Immutable
data class MusicTrackGroup(
  val title: String,
  val tracks: List<MusicTrack>,
)

/**
 * Represents a grouped section of [MusicAlbum] items under a common [title] header.
 */
@Immutable
data class MusicAlbumGroup(
  val title: String,
  val albums: List<MusicAlbum>,
)

/**
 * Single timestamped lyric line parsed from a sidecar `.lrc` or `.srt` lyric file.
 */
@Immutable
data class MusicLyricLine(
  val startMs: Long,
  val endMs: Long,
  val text: String,
  val hasExplicitEnd: Boolean = false,
) {
  constructor(startMs: Long, endMs: Long, text: String) : this(
    startMs = startMs,
    endMs = endMs,
    text = text,
    hasExplicitEnd = false,
  )

  val timestampFormatted: String = MusicPlayerEngine.formatLrcTimestamp(startMs)
}

/**
 * Parsed synchronized lyrics document associated with a [MusicTrack].
 */
@Immutable
data class MusicLyricsDocument(
  val lines: List<MusicLyricLine>,
  val plainText: String = lines.joinToString("\n") { it.text },
  val sourceFile: File? = null,
  val sourceFormat: String = "LRC",
  val isInstrumental: Boolean = false,
) {
  val hasLyrics: Boolean
    get() = lines.isNotEmpty() && !isInstrumental
}


