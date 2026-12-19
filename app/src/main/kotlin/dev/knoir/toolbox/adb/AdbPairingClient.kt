package dev.knoir.toolbox.adb

import android.net.ssl.SSLSockets
import android.os.Build
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import javax.crypto.AEADBadTagException
import javax.net.ssl.SSLSocket

/**
 * Pure-Kotlin implementation of the Android 11+ Wireless Debugging pairing protocol
 * (`_adb-tls-pairing._tcp`): TLS 1.3 mTLS handshake → RFC 5705 keying material export
 * (`"adb-label\0"`) → BoringSSL-compatible SPAKE2 over Ed25519 → AES-128-GCM `PeerInfo` exchange.
 */
internal class AdbPairingClient(
  private val keyManager: AdbKeyManager,
  private val keyMaterialExporter: ((SSLSocket, String, ByteArray?, Int) -> ByteArray?)? = null,
) {
  companion object {
    private const val PROTOCOL_VERSION: Byte = 1
    private const val PACKET_TYPE_SPAKE2_MSG: Byte = 0
    private const val PACKET_TYPE_PEER_INFO: Byte = 1
    private const val PEER_INFO_TYPE_RSA_PUB_KEY: Byte = 0
    private const val PEER_INFO_TYPE_DEVICE_GUID: Byte = 1
    private const val PEER_INFO_STRUCT_SIZE = 8192
    private const val MAX_PAYLOAD_SIZE = 16 * 1024
    private const val EXPORTED_KEY_LABEL = "adb-label\u0000"
    private const val EXPORTED_KEY_SIZE = 64
  }

  /**
   * Pairs with `adbd` on `[host]:[pairPort]` using the 6-digit [pairingCode].
   * Returns a human-readable confirmation string containing the device GUID if provided.
   */
  fun pair(
    host: String,
    pairPort: Int,
    pairingCode: String,
    timeoutMs: Int = 15_000,
  ): String {
    if (keyMaterialExporter == null && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      throw UnsupportedOperationException(
        "Wireless Debugging TLS pairing requires Android 12 (API 31) or higher. " +
          "On older Android versions, use legacy adb tcpip 5555.",
      )
    }

    val sslContext = keyManager.createTlsContext()
    val rawSocket = Socket()
    rawSocket.connect(InetSocketAddress(host, pairPort), timeoutMs)
    rawSocket.soTimeout = timeoutMs

    val sslSocket = sslContext.socketFactory.createSocket(
      rawSocket,
      host,
      pairPort,
      true,
    ) as SSLSocket

    sslSocket.use { socket ->
      socket.soTimeout = timeoutMs
      if ("TLSv1.3" in socket.supportedProtocols) {
        socket.enabledProtocols = arrayOf("TLSv1.3")
      }
      socket.startHandshake()

      val exportedKey = exportKeyingMaterial(socket)
        ?: throw IOException("TLS 1.3 keying material export failed on $host:$pairPort")

      val codeBytes = pairingCode.toByteArray(StandardCharsets.US_ASCII)
      val combinedPassword = ByteArray(codeBytes.size + exportedKey.size)
      System.arraycopy(codeBytes, 0, combinedPassword, 0, codeBytes.size)
      System.arraycopy(exportedKey, 0, combinedPassword, codeBytes.size, exportedKey.size)

      val input = DataInputStream(socket.inputStream)
      val output = DataOutputStream(socket.outputStream)

      // 1. Exchange SPAKE2 messages
      val spake2 = AdbSpake2.Context(role = AdbSpake2.Role.ALICE)
      val clientSpakeMsg = spake2.generateMessage(combinedPassword)
      writePairingPacket(output, PACKET_TYPE_SPAKE2_MSG, clientSpakeMsg)

      val (serverMsgType, serverSpakeMsg) = readPairingPacket(input)
      if (serverMsgType != PACKET_TYPE_SPAKE2_MSG) {
        throw IOException("Expected SPAKE2 packet from $host:$pairPort, got type $serverMsgType")
      }

      val sharedKey = spake2.processMessage(serverSpakeMsg)
      val cipher = AdbSpake2.PairingCipher(sharedKey)

      // 2. Exchange AES-128-GCM encrypted PeerInfo structs (8192 bytes each)
      val clientPeerInfo = buildClientPeerInfo(keyManager.getAdbPublicKeyBytes(includeNullTerminator = true))
      val encryptedClientPeerInfo = cipher.encrypt(clientPeerInfo)
      writePairingPacket(output, PACKET_TYPE_PEER_INFO, encryptedClientPeerInfo)

      val (peerInfoType, encryptedServerPeerInfo) = readPairingPacket(input)
      if (peerInfoType != PACKET_TYPE_PEER_INFO) {
        throw IOException("Expected PEER_INFO packet from $host:$pairPort, got type $peerInfoType")
      }

      val decryptedServerPeerInfo = try {
        cipher.decrypt(encryptedServerPeerInfo)
      } catch (_: AEADBadTagException) {
        throw IllegalStateException("Pairing rejected: wrong 6-digit pairing code or session expired.")
      }

      val guid = parseServerPeerInfoGuid(decryptedServerPeerInfo)
      return if (guid.isNotEmpty()) {
        "Successfully paired to $host:$pairPort [guid=$guid]"
      } else {
        "Successfully paired to $host:$pairPort"
      }
    }
  }

  private fun exportKeyingMaterial(socket: SSLSocket): ByteArray? {
    keyMaterialExporter?.let { exporter ->
      return exporter(socket, EXPORTED_KEY_LABEL, null, EXPORTED_KEY_SIZE)
    }
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      SSLSockets.exportKeyingMaterial(socket, EXPORTED_KEY_LABEL, null, EXPORTED_KEY_SIZE)
    } else {
      null
    }
  }

  internal fun writePairingPacket(
    output: DataOutputStream,
    type: Byte,
    payload: ByteArray,
  ) {
    val header = ByteBuffer.allocate(6).order(ByteOrder.BIG_ENDIAN)
      .put(PROTOCOL_VERSION)
      .put(type)
      .putInt(payload.size)
      .array()
    output.write(header)
    output.write(payload)
    output.flush()
  }

  internal fun readPairingPacket(input: DataInputStream): Pair<Byte, ByteArray> {
    val header = ByteArray(6)
    input.readFully(header)
    val buf = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN)
    val version = buf.get()
    val type = buf.get()
    val payloadSize = buf.int
    if (version != PROTOCOL_VERSION) {
      throw IOException("Unsupported ADB pairing protocol version: $version")
    }
    if (payloadSize < 0 || payloadSize > MAX_PAYLOAD_SIZE) {
      throw IOException("Invalid ADB pairing payload size: $payloadSize")
    }
    val payload = ByteArray(payloadSize)
    input.readFully(payload)
    return type to payload
  }

  private fun buildClientPeerInfo(adbPublicKey: ByteArray): ByteArray {
    val peerInfo = ByteArray(PEER_INFO_STRUCT_SIZE)
    peerInfo[0] = PEER_INFO_TYPE_RSA_PUB_KEY
    val copyLen = minOf(adbPublicKey.size, PEER_INFO_STRUCT_SIZE - 1)
    System.arraycopy(adbPublicKey, 0, peerInfo, 1, copyLen)
    return peerInfo
  }

  private fun parseServerPeerInfoGuid(peerInfo: ByteArray): String {
    if (peerInfo.size < 2) return ""
    if (peerInfo[0] != PEER_INFO_TYPE_DEVICE_GUID) return ""
    var end = 1
    while (end < peerInfo.size && peerInfo[end] != 0.toByte()) {
      end++
    }
    return String(peerInfo, 1, end - 1, StandardCharsets.UTF_8).trim()
  }
}
