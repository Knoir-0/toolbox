package dev.knoir.toolbox.ui.tools

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import dev.knoir.toolbox.R
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.createStandaloneToolIntent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/**
 * Interactive system notification helper allowing single-device Android 11+ Wireless Debugging
 * pairing without split-screen: the user stays inside Android Settings → Wireless Debugging →
 * "Pair device with pairing code", pulls down the notification shade, and types the 6-digit code
 * directly into the inline [RemoteInput] reply field while Toolbox auto-detects the pairing port
 * via mDNS.
 */
object WirelessAdbPairingNotificationHelper {

  const val CHANNEL_ID = "wireless_adb_pairing_channel"
  const val CHANNEL_NAME = "Wireless ADB Pairing"
  const val NOTIFICATION_ID = 42088

  const val ACTION_SUBMIT_PAIRING_CODE = "dev.knoir.toolbox.terminal.ACTION_SUBMIT_PAIRING_CODE"
  const val ACTION_CANCEL_PAIRING = "dev.knoir.toolbox.terminal.ACTION_CANCEL_PAIRING"
  const val KEY_REMOTE_INPUT_PAIRING_CODE = "key_wireless_adb_pairing_code"

  @Volatile
  internal var activeController: TerminalController? = null

  fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          CHANNEL_NAME,
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = "Inline 6-digit pairing code entry for local Wireless Debugging"
          enableVibration(false)
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun showPairingReadyNotification(
    context: Context,
    host: String,
    pairPort: Int,
    hasDetectedPairingService: Boolean,
  ): Boolean {
    ensureNotificationChannel(context)
    if (!TodoNotificationHelper.hasNotificationPermission(context)) return false

    val title = if (hasDetectedPairingService) {
      "Wireless ADB Pairing Port :$pairPort Found"
    } else {
      "Wireless ADB Pairing Ready"
    }
    val body = if (hasDetectedPairingService) {
      "Tap 'Enter 6-Digit Code' below and submit the Wi-Fi pairing code shown on screen."
    } else {
      "Open Wireless Debugging → 'Pair device with pairing code'. Port auto-detects via mDNS."
    }

    postNotification(
      context = context,
      title = title,
      body = body,
      includeCodeReplyAction = true,
      ongoing = true,
      indeterminateProgress = false,
      host = host,
      pairPort = pairPort,
    )
    return true
  }

  fun showPairingProgressNotification(
    context: Context,
    host: String,
    pairPort: Int,
  ) {
    ensureNotificationChannel(context)
    if (!TodoNotificationHelper.hasNotificationPermission(context)) return
    postNotification(
      context = context,
      title = "Pairing with $host:$pairPort...",
      body = "Pairing via built-in ADB (TLS 1.3 + SPAKE2)...",
      includeCodeReplyAction = false,
      ongoing = true,
      indeterminateProgress = true,
      host = host,
      pairPort = pairPort,
    )
  }

  fun showPairingResultNotification(
    context: Context,
    success: Boolean,
    title: String,
    message: String,
    host: String,
    pairPort: Int,
  ) {
    ensureNotificationChannel(context)
    if (!TodoNotificationHelper.hasNotificationPermission(context)) return
    postNotification(
      context = context,
      title = title,
      body = message,
      includeCodeReplyAction = !success,
      ongoing = false,
      indeterminateProgress = false,
      host = host,
      pairPort = pairPort,
    )
  }

  fun cancelNotification(context: Context) {
    runCatching {
      NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
  }

  private fun postNotification(
    context: Context,
    title: String,
    body: String,
    includeCodeReplyAction: Boolean,
    ongoing: Boolean,
    indeterminateProgress: Boolean,
    host: String,
    pairPort: Int,
  ) {
    val openIntent = createStandaloneToolIntent(context, Tool.TERMINAL)
    val openPendingIntent = PendingIntent.getActivity(
      context,
      NOTIFICATION_ID,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val builder = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_monochrome)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setContentIntent(openPendingIntent)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_STATUS)
      .setOnlyAlertOnce(true)
      .setOngoing(ongoing)
      .setAutoCancel(!ongoing)

    if (indeterminateProgress) {
      builder.setProgress(0, 0, true)
    }

    if (includeCodeReplyAction) {
      val remoteInput = RemoteInput.Builder(KEY_REMOTE_INPUT_PAIRING_CODE)
        .setLabel("6-digit Wi-Fi pairing code")
        .build()

      val replyIntent = Intent(context, WirelessAdbPairingReceiver::class.java).apply {
        action = ACTION_SUBMIT_PAIRING_CODE
        putExtra("extra_host", host)
        putExtra("extra_pair_port", pairPort)
      }
      val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
      } else {
        PendingIntent.FLAG_UPDATE_CURRENT
      }
      val replyPendingIntent = PendingIntent.getBroadcast(
        context,
        NOTIFICATION_ID + 1,
        replyIntent,
        replyFlags,
      )

      val replyAction = NotificationCompat.Action.Builder(
        0,
        "Enter 6-Digit Code",
        replyPendingIntent,
      )
        .addRemoteInput(remoteInput)
        .setAllowGeneratedReplies(false)
        .build()

      builder.addAction(replyAction)

      val cancelIntent = Intent(context, WirelessAdbPairingReceiver::class.java).apply {
        action = ACTION_CANCEL_PAIRING
      }
      val cancelPendingIntent = PendingIntent.getBroadcast(
        context,
        NOTIFICATION_ID + 2,
        cancelIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      builder.addAction(0, "Cancel", cancelPendingIntent)
    }

    runCatching {
      NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
    }
  }
}

/**
 * Handles inline 6-digit pairing code submissions from [WirelessAdbPairingNotificationHelper].
 */
class WirelessAdbPairingReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    val appContext = context.applicationContext

    when (action) {
      WirelessAdbPairingNotificationHelper.ACTION_CANCEL_PAIRING -> {
        WirelessAdbPairingNotificationHelper.activeController?.stopNotificationPairingSession()
        WirelessAdbPairingNotificationHelper.cancelNotification(appContext)
      }

      WirelessAdbPairingNotificationHelper.ACTION_SUBMIT_PAIRING_CODE -> {
        val results = RemoteInput.getResultsFromIntent(intent)
        val rawCode = results
          ?.getCharSequence(WirelessAdbPairingNotificationHelper.KEY_REMOTE_INPUT_PAIRING_CODE)
          ?.toString()
          ?.trim()
          .orEmpty()

        val liveController = WirelessAdbPairingNotificationHelper.activeController
        if (liveController != null) {
          liveController.submitNotificationPairingCode(rawCode)
          return
        }

        // Fallback if the UI controller was destroyed while Settings was in the foreground
        val pendingResult = goAsync()
        val repo = TerminalPreferencesRepository(appContext)
        val host = intent.getStringExtra("extra_host")?.ifBlank { null } ?: repo.loadAdbHost()
        val pairPort = intent.getIntExtra("extra_pair_port", repo.loadAdbPairPort())
        WirelessAdbPairingNotificationHelper.showPairingProgressNotification(appContext, host, pairPort)

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
          try {
            withTimeout(8_000L) {
              val client = WirelessAdbClient(context = appContext, repository = repo)
              val pairRes = client.pairWithCode(host = host, pairPort = pairPort, pairingCode = rawCode)
              pairRes.fold(
                onSuccess = { pairMsg ->
                  val connectPort = repo.loadAdbConnectPort()
                  val connRes = client.testConnection(host = host, port = connectPort)
                  connRes.fold(
                    onSuccess = { idOut ->
                      repo.saveBackendMode(TerminalBackendMode.WIRELESS_ADB)
                      WirelessAdbPairingNotificationHelper.showPairingResultNotification(
                        context = appContext,
                        success = true,
                        title = "Wireless ADB Connected (uid=2000)",
                        message = "Paired & connected on $host:$connectPort ($idOut). Tap to return to Terminal.",
                        host = host,
                        pairPort = pairPort,
                      )
                    },
                    onFailure = {
                      repo.saveBackendMode(TerminalBackendMode.WIRELESS_ADB)
                      WirelessAdbPairingNotificationHelper.showPairingResultNotification(
                        context = appContext,
                        success = true,
                        title = "Wireless ADB Paired",
                        message = "$pairMsg. Tap to return to Terminal and connect.",
                        host = host,
                        pairPort = pairPort,
                      )
                    },
                  )
                },
                onFailure = { err ->
                  WirelessAdbPairingNotificationHelper.showPairingResultNotification(
                    context = appContext,
                    success = false,
                    title = "Wireless ADB Pairing Failed",
                    message = err.message ?: "Verify the 6-digit pairing code and try again.",
                    host = host,
                    pairPort = pairPort,
                  )
                },
              )
            }
          } catch (_: TimeoutCancellationException) {
            WirelessAdbPairingNotificationHelper.showPairingResultNotification(
              context = appContext,
              success = false,
              title = "Wireless ADB Pairing Timed Out",
              message = "Pairing with $host:$pairPort timed out. Open Terminal and try again.",
              host = host,
              pairPort = pairPort,
            )
          } finally {
            pendingResult.finish()
          }
        }
      }
    }
  }
}
