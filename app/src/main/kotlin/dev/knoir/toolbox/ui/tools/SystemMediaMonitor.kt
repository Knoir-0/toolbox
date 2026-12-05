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
 * Snapshot of the Android system media player controls state published by [MusicPlaybackSession]
 * via [MediaSession] and [Notification.MediaStyle].
 */
data class SystemMediaControlState(
  val isActive: Boolean = false,
  val hasAudioFocus: Boolean = false,
  val trackId: String? = null,
  val title: String = "",
  val artist: String = "",
  val album: String = "",
  val genre: String = "",
  val durationMs: Long = 0L,
  val positionMs: Long = 0L,
  val isPlaying: Boolean = false,
  val playbackSpeed: Float = 1.0f,
  val isFavorite: Boolean = false,
  val shuffleMode: MusicShuffleMode = MusicShuffleMode.OFF,
  val repeatMode: MusicRepeatMode = MusicRepeatMode.OFF,
  val shuffleIconRes: Int = R.drawable.ic_media_shuffle_off,
  val repeatIconRes: Int = R.drawable.ic_media_repeat_off,
  val favoriteIconRes: Int = R.drawable.ic_media_favorite_off,
  val customActionIds: List<String> = emptyList(),
  val hasArtworkBitmap: Boolean = false,
  val actions: Long = 0L,
)

/**
 * An extra action button exposed by an external Android media player session
 * (via [PlaybackState.CustomAction] on its [MediaSession] or via non-transport
 * [Notification.Action] items on its media notification).
 */
data class SystemMediaCustomAction(
  val action: String,
  val label: String,
  val iconResId: Int = 0,
  val iconBitmap: Bitmap? = null,
  val extras: Bundle? = null,
  val pendingIntent: PendingIntent? = null,
)

/**
 * Metadata and extracted [AlbumArtPalette] for whichever media session is currently active in the
 * Android system media player (either the built-in Toolbox Music Player or an external media app).
 */
data class SystemMediaPlayingInfo(
  val title: String,
  val artist: String = "",
  val album: String = "",
  val genre: String = "",
  val sourcePackage: String = "",
  val sourceAppName: String = "",
  val isExternalApp: Boolean = false,
  val isPlaying: Boolean = false,
  val palette: AlbumArtPalette,
  val artworkBitmap: Bitmap? = null,
  val durationMs: Long = 0L,
  val positionMs: Long = 0L,
  val positionUpdateElapsedRealtimeMs: Long = 0L,
  val playbackSpeed: Float = 1.0f,
  val canSeek: Boolean = false,
  val canSkipNext: Boolean = true,
  val canSkipPrevious: Boolean = true,
  val customActions: List<SystemMediaCustomAction> = emptyList(),
)

/**
 * BroadcastReceiver that routes system media notification and Home Screen AppWidget transport
 * actions to the active [MusicPlaybackSession] (or external Android system media session).
 */
class MusicMediaControlReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context?, intent: Intent?) {
    val action = intent?.action ?: return
    val fromInternalNotification = intent.getBooleanExtra(
      MusicPlayerEngine.EXTRA_FROM_INTERNAL_MEDIA_NOTIFICATION,
      false,
    )
    MusicPlayerWidgets.handleWidgetAction(
      context = context,
      action = action,
      forceInternalSession = fromInternalNotification,
    )
  }
}

/**
 * NotificationListenerService that observes active [MediaSession] controllers and media
 * notifications across the Android system media player so the app's dynamic media theme colors can
 * follow external media players (e.g. Spotify, YouTube Music, Pocket Casts) as well as the
 * built-in Music Player.
 */
class ToolboxMediaListenerService : NotificationListenerService() {
  companion object {
    @Volatile
    internal var activeInstance: ToolboxMediaListenerService? = null
  }

  private var sessionManager: MediaSessionManager? = null
  private val trackedControllers = mutableMapOf<MediaController, MediaController.Callback>()
  private val serviceHandler by lazy { Handler(Looper.getMainLooper()) }

  private val activeSessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
    bindExternalControllers(controllers)
    MusicPlayerEngine.syncExternalSystemMediaSessions(applicationContext)
  }

  override fun onCreate() {
    super.onCreate()
    activeInstance = this
  }

  override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
    super.onConfigurationChanged(newConfig)
    MusicPlayerEngine.refreshAllWidgetsForMediaStateChange(
      context = applicationContext,
      forceThemeWidgetsRefresh = true,
    )
  }

  override fun onDestroy() {
    if (activeInstance === this) {
      activeInstance = null
    }
    super.onDestroy()
  }

  override fun onListenerConnected() {
    super.onListenerConnected()
    activeInstance = this
    refreshCachedMediaNotifications()
    try {
      val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
      sessionManager = msm
      val component = ComponentName(this, ToolboxMediaListenerService::class.java)
      msm.addOnActiveSessionsChangedListener(activeSessionsListener, component, serviceHandler)
      val initial = msm.getActiveSessions(component)
      bindExternalControllers(initial)
      MusicPlayerEngine.syncExternalSystemMediaSessions(applicationContext)
    } catch (_: Throwable) {
      MusicPlayerEngine.syncExternalSystemMediaSessions(applicationContext)
    }
  }

  override fun onListenerDisconnected() {
    if (activeInstance === this) {
      activeInstance = null
    }
    clearTrackedControllers()
    try {
      sessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener)
    } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
    sessionManager = null
    super.onListenerDisconnected()
  }

  internal fun refreshCachedMediaNotifications() {
    try {
      val list = activeNotifications ?: return
      val seenPackages = mutableSetOf<String>()
      for (sbn in list) {
        val pkg = sbn?.packageName ?: continue
        if (pkg == packageName) continue
        val parsed = parseMediaStatusBarNotification(sbn) ?: continue
        seenPackages.add(pkg)
        MusicPlayerEngine.activeMediaNotifications[pkg] = parsed
      }
      val toRemove = MusicPlayerEngine.activeMediaNotifications.keys.filter { it !in seenPackages }
      for (pkg in toRemove) {
        MusicPlayerEngine.activeMediaNotifications.remove(pkg)
      }
    } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
  }

  private fun parseMediaStatusBarNotification(
    sbn: StatusBarNotification,
  ): MusicPlayerEngine.CachedExternalMediaNotification? {
    return try {
      val notification = sbn.notification ?: return null
      val pkg = sbn.packageName ?: return null
      if (pkg == packageName) return null
      if (MusicPlayerEngine.isIgnoredPhoneOrCallNotification(applicationContext, pkg, notification)) {
        return null
      }
      val extras = notification.extras ?: return null
      val template = try { extras.getString(Notification.EXTRA_TEMPLATE).orEmpty() } catch (_: Throwable) { "" }
      val hasMediaSession = try { extras.containsKey(Notification.EXTRA_MEDIA_SESSION) } catch (_: Throwable) { false }
      val isMediaNotification = notification.category == Notification.CATEGORY_TRANSPORT ||
        hasMediaSession ||
        template.contains("Media", ignoreCase = true)
      if (!isMediaNotification) return null

      val title = try {
        (extras.getCharSequence(Notification.EXTRA_TITLE)
          ?: extras.getCharSequence(Notification.EXTRA_TITLE_BIG))?.toString().orEmpty()
      } catch (_: Throwable) { "" }
      val artist = try {
        extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
      } catch (_: Throwable) { "" }
      val album = try {
        (extras.getCharSequence(Notification.EXTRA_SUB_TEXT)
          ?: extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT))?.toString().orEmpty()
      } catch (_: Throwable) { "" }
      val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
      val colorRgb = notification.color.takeIf { it != 0 }
      val postedAtMs = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
      val sessionToken = MusicPlayerEngine.extractNotificationMediaSessionToken(notification)
      val existingCached = MusicPlayerEngine.activeMediaNotifications[pkg]
      val sameNotificationMetadata = existingCached != null &&
        existingCached.title == title &&
        existingCached.artist == artist &&
        existingCached.album == album &&
        existingCached.isOngoing == isOngoing &&
        existingCached.colorRgb == colorRgb &&
        existingCached.sessionToken == sessionToken
      if (sameNotificationMetadata && existingCached.postedAtMs == postedAtMs) {
        return existingCached
      }
      val rawArtworkBitmap = MusicPlayerEngine.extractNotificationArtworkBitmap(applicationContext, notification)
      val artworkBitmap = if (
        sameNotificationMetadata &&
        MusicPlayerEngine.areBitmapsVisuallyEquivalent(rawArtworkBitmap, existingCached.artworkBitmap)
      ) {
        existingCached.artworkBitmap
      } else {
        rawArtworkBitmap
      }
      val rawCustomActions = MusicPlayerEngine.extractNotificationCustomActions(applicationContext, notification)
      val customActions = if (
        sameNotificationMetadata &&
        rawCustomActions.size == existingCached.customActions.size &&
        rawCustomActions.indices.all { idx ->
          val a = rawCustomActions[idx]
          val b = existingCached.customActions[idx]
          a.action == b.action &&
            a.label == b.label &&
            a.iconResId == b.iconResId &&
            MusicPlayerEngine.areBitmapsVisuallyEquivalent(a.iconBitmap, b.iconBitmap)
        }
      ) {
        existingCached.customActions
      } else {
        rawCustomActions
      }
      if (
        sameNotificationMetadata &&
        artworkBitmap === existingCached.artworkBitmap &&
        customActions === existingCached.customActions
      ) {
        return existingCached
      }

      MusicPlayerEngine.CachedExternalMediaNotification(
        packageName = pkg,
        title = title,
        artist = artist,
        album = album,
        isOngoing = isOngoing,
        colorRgb = colorRgb,
        artworkBitmap = artworkBitmap,
        sessionToken = sessionToken,
        contentIntent = notification.contentIntent,
        customActions = customActions,
        postedAtMs = postedAtMs,
      )
    } catch (_: Throwable) {
      null
    }
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    super.onNotificationPosted(sbn)
    if (sbn == null) return
    try {
      val parsed = parseMediaStatusBarNotification(sbn) ?: return
      MusicPlayerEngine.activeMediaNotifications[parsed.packageName] = parsed

      try {
        val msm = sessionManager ?: (getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager)
        if (msm != null) {
          val component = ComponentName(this, ToolboxMediaListenerService::class.java)
          val controllers = msm.getActiveSessions(component)
          bindExternalControllers(controllers)
        }
      } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }

      MusicPlayerEngine.syncExternalSystemMediaSessions(applicationContext)
    } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    super.onNotificationRemoved(sbn)
    try {
      val pkg = sbn?.packageName ?: return
      if (pkg == packageName) return
      val removed = MusicPlayerEngine.activeMediaNotifications.remove(pkg)
      if (removed != null && !MusicPlayerEngine.isIgnoredPhoneOrCallPackage(applicationContext, pkg)) {
        MusicPlayerEngine.syncExternalSystemMediaSessions(applicationContext)
      }
    } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
  }

  private fun bindExternalControllers(controllers: List<MediaController>?) {
    val validControllers = controllers.orEmpty().filter {
      try {
        it.packageName != packageName &&
          !MusicPlayerEngine.isIgnoredPhoneOrCallMediaController(applicationContext, it)
      } catch (_: Throwable) {
        false
      }
    }
    val currentTokens = trackedControllers.keys.mapNotNull {
      try { it.sessionToken } catch (_: Throwable) { null }
    }.toSet()
    val desiredTokens = validControllers.mapNotNull {
      try { it.sessionToken } catch (_: Throwable) { null }
    }.toSet()
    if (currentTokens == desiredTokens && trackedControllers.size == validControllers.size) {
      return
    }
    clearTrackedControllers()
    for (controller in validControllers) {
      val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
          MusicPlayerEngine.syncExternalSystemMediaSessions(applicationContext)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
          MusicPlayerEngine.syncExternalSystemMediaSessions(applicationContext)
        }

        override fun onSessionDestroyed() {
          MusicPlayerEngine.syncExternalSystemMediaSessions(applicationContext)
        }
      }
      try {
        controller.registerCallback(callback, serviceHandler)
        trackedControllers[controller] = callback
      } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
    }
  }

  private fun clearTrackedControllers() {
    for ((ctrl, cb) in trackedControllers) {
      try {
        ctrl.unregisterCallback(cb)
      } catch (e: Throwable) { ToolboxLogger.w("MusicPlayerEngine", "Suppressed Throwable", e) }
    }
    trackedControllers.clear()
  }
}


