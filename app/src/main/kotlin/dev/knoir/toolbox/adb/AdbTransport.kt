package dev.knoir.toolbox.adb

import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.SSLSocket

/**
 * Result of a single shell command executed over an [AdbTransport] stream.
 */
internal data class AdbShellOutput(
  val stdout: String,
  val stderr: String,
  val exitCode: Int?,
  val usedShellV2: Boolean,
  val timedOut: Boolean = false,
)

/**
 * Pure-Kotlin ADB socket transport supporting:
 * - Android 11+ TLS 1.3 Wireless Debugging (`CNXN` → `STLS` upgrade → `CNXN`)
 * - Legacy TCP/IP ADB (`CNXN` → `AUTH` RSA signature / public key → `CNXN`)
 * - `shell,v2,raw:` (separate stdout, stderr, and exit code frames) with fallback to legacy `shell:`
 * - Persistent connection reuse and clean command cancellation.
 */
internal class AdbTransport private constructor(
  val host: String,
  val port: Int,
  private var socket: Socket,
  private var input: DataInputStream,
  private var output: DataOutputStream,
  val deviceBanner: String,
  val maxPayload: Int,
  val supportsShellV2: Boolean,
) : Closeable {

  companion object {
    const val A_CNXN = 0x4E584E43 // "CNXN"
    const val A_AUTH = 0x48545541 // "AUTH"
    const val A_STLS = 0x534C5453 // "STLS"
    const val A_OPEN = 0x4E45504F // "OPEN"
    const val A_OKAY = 0x59414B4F // "OKAY"
    const val A_CLSE = 0x45534C43 // "CLSE"
    const val A_WRTE = 0x45545257 // "WRTE"

    const val A_VERSION = 0x01000001
    const val A_STLS_VERSION = 0x01000000
    const val DEFAULT_MAX_PAYLOAD = 1024 * 1024

    const val AUTH_TOKEN = 1
    const val AUTH_SIGNATURE = 2
    const val AUTH_RSAPUBLICKEY = 3

    // shell,v2 protocol packet IDs
    const val SHELL_V2_ID_STDIN: Byte = 0
    const val SHELL_V2_ID_STDOUT: Byte = 1
    const val SHELL_V2_ID_STDERR: Byte = 2
    const val SHELL_V2_ID_EXIT: Byte = 3
    const val SHELL_V2_ID_CLOSE_STDIN: Byte = 4

    private const val HOST_BANNER =
      "host::features=shell_v2,cmd,stat_v2,ls_v2,fixed_push_mkdir,apex,abb," +
        "fixed_push_symlink_timestamp,abb_exec,remount_shell,track_app,sendrecv_v2"

    /**
     * Opens a TCP socket to `[host]:[port]` and completes the ADB `CNXN` + `STLS`/`AUTH` handshake.
     */
    fun connect(
      host: String,
      port: Int,
      keyManager: AdbKeyManager,
      connectTimeoutMs: Int = 10_000,
    ): AdbTransport {
      val rawSocket = Socket()
      rawSocket.connect(InetSocketAddress(host, port), connectTimeoutMs)
      rawSocket.soTimeout = connectTimeoutMs
      rawSocket.tcpNoDelay = true

      var activeSocket: Socket = rawSocket
      var input = DataInputStream(activeSocket.inputStream)
      var output = DataOutputStream(activeSocket.outputStream)
      var sentSignature = false
      var sentPublicKey = false

      try {
        writePacket(
          output = output,
          command = A_CNXN,
          arg0 = A_VERSION,
          arg1 = DEFAULT_MAX_PAYLOAD,
          data = HOST_BANNER.toByteArray(StandardCharsets.UTF_8),
        )

        while (true) {
          val packet = readPacket(input)
          when (packet.command) {
            A_STLS -> {
              // Acknowledge STLS and upgrade the live TCP socket to TLS 1.3 mTLS
              writePacket(output, A_STLS, A_STLS_VERSION, 0, ByteArray(0))
              val sslContext = keyManager.createTlsContext()
              val sslSocket = sslContext.socketFactory.createSocket(
                activeSocket,
                host,
                port,
                true,
              ) as SSLSocket
              sslSocket.soTimeout = connectTimeoutMs
              if ("TLSv1.3" in sslSocket.supportedProtocols) {
                sslSocket.enabledProtocols = arrayOf("TLSv1.3")
              }
              sslSocket.startHandshake()
              activeSocket = sslSocket
              input = DataInputStream(activeSocket.inputStream)
              output = DataOutputStream(activeSocket.outputStream)
            }

            A_AUTH -> {
              if (packet.arg0 != AUTH_TOKEN) {
                throw IOException("Unexpected ADB AUTH type: ${packet.arg0}")
              }
              if (!sentSignature) {
                sentSignature = true
                val sig = keyManager.signAuthToken(packet.data)
                writePacket(output, A_AUTH, AUTH_SIGNATURE, 0, sig)
              } else if (!sentPublicKey) {
                sentPublicKey = true
                val pubKey = keyManager.getAdbPublicKeyBytes(includeNullTerminator = true)
                writePacket(output, A_AUTH, AUTH_RSAPUBLICKEY, 0, pubKey)
              } else {
                throw IllegalStateException(
                  "Device $host:$port is unauthorized. Pair first under '2. Pair Code' or accept the debugging prompt.",
                )
              }
            }

            A_CNXN -> {
              val banner = String(packet.data, StandardCharsets.UTF_8).trimEnd('\u0000')
              val maxPayload = packet.arg1.coerceIn(4096, DEFAULT_MAX_PAYLOAD)
              val hasShellV2 = banner.contains("shell_v2")
              return AdbTransport(
                host = host,
                port = port,
                socket = activeSocket,
                input = input,
                output = output,
                deviceBanner = banner,
                maxPayload = maxPayload,
                supportsShellV2 = hasShellV2,
              )
            }

            else -> {
              throw IOException(
                "Unexpected ADB packet during handshake: 0x${packet.command.toUInt().toString(16)}",
              )
            }
          }
        }
      } catch (t: Throwable) {
        runCatching { activeSocket.close() }
        throw t
      }
    }

    internal data class AdbPacket(
      val command: Int,
      val arg0: Int,
      val arg1: Int,
      val data: ByteArray,
    )

    internal fun writePacket(
      output: DataOutputStream,
      command: Int,
      arg0: Int,
      arg1: Int,
      data: ByteArray,
    ) {
      val header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        .putInt(command)
        .putInt(arg0)
        .putInt(arg1)
        .putInt(data.size)
        .putInt(computeDataChecksum(data))
        .putInt(command xor -1)
        .array()
      output.write(header)
      if (data.isNotEmpty()) {
        output.write(data)
      }
      output.flush()
    }

    internal fun readPacket(input: DataInputStream): AdbPacket {
      val header = ByteArray(24)
      input.readFully(header)
      val buf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
      val command = buf.int
      val arg0 = buf.int
      val arg1 = buf.int
      val dataLength = buf.int
      /* dataCheck = */ buf.int
      val magic = buf.int
      if (magic != (command xor -1)) {
        throw IOException(
          "Corrupt ADB packet magic: cmd=0x${command.toUInt().toString(16)}, magic=0x${magic.toUInt().toString(16)}",
        )
      }
      if (dataLength < 0 || dataLength > 4 * 1024 * 1024) {
        throw IOException("Invalid ADB packet length: $dataLength")
      }
      val data = ByteArray(dataLength)
      if (dataLength > 0) {
        input.readFully(data)
      }
      return AdbPacket(command = command, arg0 = arg0, arg1 = arg1, data = data)
    }

    private fun computeDataChecksum(data: ByteArray): Int {
      var sum = 0
      for (b in data) {
        sum += b.toInt() and 0xFF
      }
      return sum
    }
  }

  private val nextLocalId = AtomicInteger(1)
  private val closed = AtomicBoolean(false)

  val isOpen: Boolean
    get() = !closed.get() && !socket.isClosed && socket.isConnected

  /**
   * Executes [command] over an ADB shell stream (`shell,v2,raw:` when supported, otherwise `shell:`).
   * Callers should serialize calls on a single [AdbTransport] instance.
   */
  fun executeShell(
    command: String,
    timeoutMs: Long = 30_000L,
  ): AdbShellOutput {
    check(isOpen) { "ADB transport is closed" }
    val localId = nextLocalId.getAndIncrement()
    val useV2 = supportsShellV2
    val service = if (useV2) "shell,v2,raw:$command\u0000" else "shell:$command\u0000"

    val deadlineMs = System.currentTimeMillis() + timeoutMs.coerceAtLeast(100L)
    val stdoutBuf = ByteArrayOutputStream()
    val stderrBuf = ByteArrayOutputStream()
    var v2ExitCode: Int? = null
    var remoteId = 0

    // Buffer for reassembling shell,v2 frames that span multiple ADB WRTE packets
    val v2Pending = ByteArrayOutputStream()

    fun consumeShellV2Bytes(chunk: ByteArray) {
      v2Pending.write(chunk)
      val all = v2Pending.toByteArray()
      var offset = 0
      while (all.size - offset >= 5) {
        val frameId = all[offset]
        val frameLen = ByteBuffer.wrap(all, offset + 1, 4).order(ByteOrder.LITTLE_ENDIAN).int
        if (frameLen < 0 || frameLen > 4 * 1024 * 1024) {
          throw IOException("Invalid shell_v2 frame length: $frameLen")
        }
        if (all.size - offset < 5 + frameLen) {
          break // Wait for more bytes in the next WRTE packet
        }
        val payloadStart = offset + 5
        when (frameId) {
          SHELL_V2_ID_STDOUT -> stdoutBuf.write(all, payloadStart, frameLen)
          SHELL_V2_ID_STDERR -> stderrBuf.write(all, payloadStart, frameLen)
          SHELL_V2_ID_EXIT -> if (frameLen >= 1) {
            v2ExitCode = all[payloadStart].toInt() and 0xFF
          }
        }
        offset += 5 + frameLen
      }
      v2Pending.reset()
      if (offset < all.size) {
        v2Pending.write(all, offset, all.size - offset)
      }
    }

    writePacket(output, A_OPEN, localId, 0, service.toByteArray(StandardCharsets.UTF_8))

    try {
      while (true) {
        val remaining = (deadlineMs - System.currentTimeMillis()).coerceAtLeast(1L)
        socket.soTimeout = remaining.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

        val packet = try {
          readPacket(input)
        } catch (_: SocketTimeoutException) {
          // Send Ctrl+C / close stream on timeout so the remote process doesn't linger
          if (remoteId != 0) {
            runCatching { writePacket(output, A_CLSE, localId, remoteId, ByteArray(0)) }
          }
          // Close transport so stale unread packets from the timed-out stream don't desync future commands
          close()
          return AdbShellOutput(
            stdout = stdoutBuf.toString(StandardCharsets.UTF_8.name()),
            stderr = stderrBuf.toString(StandardCharsets.UTF_8.name()),
            exitCode = null,
            usedShellV2 = useV2,
            timedOut = true,
          )
        }

        // Ignore packets belonging to previously closed streams
        if (packet.arg1 != localId && packet.command != A_CNXN) {
          continue
        }

        when (packet.command) {
          A_OKAY -> {
            if (remoteId == 0) {
              remoteId = packet.arg0
            }
          }

          A_WRTE -> {
            val senderRemoteId = packet.arg0
            if (remoteId == 0) remoteId = senderRemoteId
            if (useV2) {
              consumeShellV2Bytes(packet.data)
            } else {
              stdoutBuf.write(packet.data)
            }
            writePacket(output, A_OKAY, localId, senderRemoteId, ByteArray(0))
          }

          A_CLSE -> {
            val senderRemoteId = packet.arg0
            if (senderRemoteId != 0) {
              runCatching { writePacket(output, A_CLSE, localId, senderRemoteId, ByteArray(0)) }
            }
            return AdbShellOutput(
              stdout = stdoutBuf.toString(StandardCharsets.UTF_8.name()),
              stderr = stderrBuf.toString(StandardCharsets.UTF_8.name()),
              exitCode = v2ExitCode,
              usedShellV2 = useV2,
              timedOut = false,
            )
          }
        }
      }
    } catch (e: EOFException) {
      close()
      throw IOException("ADB connection closed unexpectedly by $host:$port", e)
    }
  }

  override fun close() {
    if (closed.compareAndSet(false, true)) {
      runCatching { socket.close() }
    }
  }
}
