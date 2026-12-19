package dev.knoir.toolbox.adb

import java.io.DataInputStream
import java.io.DataOutputStream
import java.math.BigInteger
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.security.interfaces.RSAPublicKey
import java.util.Base64
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.crypto.AEADBadTagException
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PureKotlinAdbTest {

  @Test
  fun keyManager_generatesPersistsEncodesAndSelfSignsX509() {
    val tempDir = Files.createTempDirectory("tb_adb_keys").toFile()
    try {
      val km1 = AdbKeyManager(tempDir)
      val kp1 = km1.getOrCreateKeyPair()
      val pub1 = kp1.public as RSAPublicKey
      assertEquals(2048, pub1.modulus.bitLength())

      // Reload from disk returns the exact same RSA keypair
      val km2 = AdbKeyManager(tempDir)
      val kp2 = km2.getOrCreateKeyPair()
      assertEquals(pub1.modulus, (kp2.public as RSAPublicKey).modulus)
      assertEquals(pub1.publicExponent, (kp2.public as RSAPublicKey).publicExponent)

      // Verify 524-byte Android RSAPublicKey struct layout
      val struct = AdbKeyManager.encodeAndroidRsaPublicKeyStruct(pub1)
      assertEquals(524, struct.size)
      val buf = ByteBuffer.wrap(struct).order(ByteOrder.LITTLE_ENDIAN)
      assertEquals(64, buf.int) // len = 64 32-bit words
      val n0inv = buf.int.toLong() and 0xFFFFFFFFL
      val n0 = pub1.modulus.remainder(BigInteger.ONE.shiftLeft(32)).toLong()
      // n0 * n0inv ≡ -1 (mod 2^32)
      assertEquals(0xFFFFFFFFL, (n0 * n0inv) and 0xFFFFFFFFL)
      buf.position(520)
      assertEquals(pub1.publicExponent.toInt(), buf.int)

      // Encoded ADB public key is Base64(524 bytes) + " toolbox@android\0"
      val wirePub = km1.getAdbPublicKeyBytes(includeNullTerminator = true)
      assertEquals(0.toByte(), wirePub.last())
      val wireText = String(wirePub, 0, wirePub.size - 1, StandardCharsets.US_ASCII)
      val parts = wireText.split(' ')
      assertEquals(2, parts.size)
      assertEquals(AdbKeyManager.DEFAULT_KEY_LABEL, parts[1])
      assertEquals(524, Base64.getDecoder().decode(parts[0]).size)

      // Self-signed X.509v3 certificate verifies against its own public key and is valid now
      val cert = km1.getOrCreateCertificate()
      cert.checkValidity()
      cert.verify(kp1.public)
      assertTrue(cert.subjectX500Principal.name.contains("CN=toolbox"))

      // Legacy AUTH token signature succeeds and produces 256-byte RSA-2048 signature
      val sig = km1.signAuthToken(ByteArray(20) { it.toByte() })
      assertEquals(256, sig.size)
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun spake2_constantsMatchBoringSslCoordinatesAndHavePrimeOrderL() {
    val (mx, my) = AdbSpake2.Ed25519.M.toAffine()
    assertEquals(
      BigInteger("31406539342727633121250288103050113562375374900226415211311216773867585644232"),
      mx,
    )
    assertEquals(
      BigInteger("21177308356423958466833845032658859666296341766942662650232962324899758529114"),
      my,
    )

    val (nx, ny) = AdbSpake2.Ed25519.N.toAffine()
    assertEquals(
      BigInteger("49918732221787544735331783592030787422991506689877079631459872391322455579424"),
      nx,
    )
    assertEquals(
      BigInteger("54629554431565467720832445949441049581317094546788069926228343916274969994000"),
      ny,
    )

    // Encode/decode round-trip
    val encM = AdbSpake2.Ed25519.encode(AdbSpake2.Ed25519.M)
    val decM = AdbSpake2.Ed25519.decode(encM)
    assertNotNull(decM)
    assertEquals(AdbSpake2.Ed25519.M.toAffine(), decM!!.toAffine())

    // Both M and N lie on the Ed25519 curve (order divides 8*L)
    val order8L = AdbSpake2.Ed25519.L.shiftLeft(3)
    assertTrue(AdbSpake2.Ed25519.scalarMult(AdbSpake2.Ed25519.M, order8L).isIdentity())
    assertTrue(AdbSpake2.Ed25519.scalarMult(AdbSpake2.Ed25519.N, order8L).isIdentity())
  }

  @Test
  fun spake2_aliceAndBobAgreeOnSharedKeyAndAesGcmCipherWithSamePassword() {
    val password = "482915-tls-exported-key-material".toByteArray(StandardCharsets.UTF_8)
    val alice = AdbSpake2.Context(AdbSpake2.Role.ALICE)
    val bob = AdbSpake2.Context(AdbSpake2.Role.BOB)

    val aliceMsg = alice.generateMessage(password)
    val bobMsg = bob.generateMessage(password)
    assertEquals(32, aliceMsg.size)
    assertEquals(32, bobMsg.size)

    val aliceKey = alice.processMessage(bobMsg)
    val bobKey = bob.processMessage(aliceMsg)
    assertEquals(64, aliceKey.size)
    assertArrayEquals(aliceKey, bobKey)

    // AES-128-GCM sequential nonce round-trip
    val aliceCipher = AdbSpake2.PairingCipher(aliceKey)
    val bobCipher = AdbSpake2.PairingCipher(bobKey)
    repeat(3) { seq ->
      val plain = "peer-info-message-$seq".toByteArray(StandardCharsets.UTF_8)
      val ct = aliceCipher.encrypt(plain)
      assertArrayEquals(plain, bobCipher.decrypt(ct))
    }
  }

  @Test
  fun spake2_mismatchedPasswordProducesDifferentKeysAndFailsGcmDecryption() {
    val alice = AdbSpake2.Context(AdbSpake2.Role.ALICE)
    val bob = AdbSpake2.Context(AdbSpake2.Role.BOB)

    val aliceMsg = alice.generateMessage("123456".toByteArray(StandardCharsets.US_ASCII))
    val bobMsg = bob.generateMessage("654321".toByteArray(StandardCharsets.US_ASCII))

    val aliceKey = alice.processMessage(bobMsg)
    val bobKey = bob.processMessage(aliceMsg)
    assertFalse(aliceKey.contentEquals(bobKey))

    val aliceCipher = AdbSpake2.PairingCipher(aliceKey)
    val bobCipher = AdbSpake2.PairingCipher(bobKey)
    val ct = aliceCipher.encrypt("secret".toByteArray(StandardCharsets.UTF_8))
    try {
      bobCipher.decrypt(ct)
      fail("Expected AEADBadTagException for mismatched pairing password")
    } catch (_: AEADBadTagException) {
      // expected
    }
  }

  @Test
  fun pairingClient_completesEndToEndTlsSpake2PeerInfoExchangeOverLoopback() {
    val clientDir = Files.createTempDirectory("tb_pair_client").toFile()
    val serverDir = Files.createTempDirectory("tb_pair_server").toFile()
    val executor = Executors.newSingleThreadExecutor()
    try {
      val clientKm = AdbKeyManager(clientDir)
      val serverKm = AdbKeyManager(serverDir)
      val serverSslCtx = serverKm.createTlsContext()
      val fixedExportedKey = ByteArray(64) { (it * 3 + 7).toByte() }
      val expectedCode = "482915"
      var receivedClientPubKey = ""

      val serverSocket = serverSslCtx.serverSocketFactory.createServerSocket(
        0,
        1,
        InetAddress.getByName("127.0.0.1"),
      ) as SSLServerSocket
      val port = serverSocket.localPort

      val serverTask = executor.submit {
        serverSocket.use { ss ->
          val sock = ss.accept() as SSLSocket
          sock.use { s ->
            s.startHandshake()
            val input = DataInputStream(s.inputStream)
            val output = DataOutputStream(s.outputStream)
            val helper = AdbPairingClient(serverKm)

            val (type1, clientSpakeMsg) = helper.readPairingPacket(input)
            assertEquals(0.toByte(), type1)

            val pw = expectedCode.toByteArray(StandardCharsets.US_ASCII) + fixedExportedKey
            val bob = AdbSpake2.Context(AdbSpake2.Role.BOB)
            val serverSpakeMsg = bob.generateMessage(pw)
            helper.writePairingPacket(output, 0, serverSpakeMsg)

            val sharedKey = bob.processMessage(clientSpakeMsg)
            val cipher = AdbSpake2.PairingCipher(sharedKey)

            val (type2, encClientPeerInfo) = helper.readPairingPacket(input)
            assertEquals(1.toByte(), type2)
            val decClientPeerInfo = cipher.decrypt(encClientPeerInfo)
            assertEquals(8192, decClientPeerInfo.size)
            assertEquals(0.toByte(), decClientPeerInfo[0])
            var end = 1
            while (end < decClientPeerInfo.size && decClientPeerInfo[end] != 0.toByte()) end++
            receivedClientPubKey = String(decClientPeerInfo, 1, end - 1, StandardCharsets.US_ASCII)

            val serverPeerInfo = ByteArray(8192)
            serverPeerInfo[0] = 1 // ADB_DEVICE_GUID
            val guidBytes = "adb-mock-device-guid\u0000".toByteArray(StandardCharsets.US_ASCII)
            System.arraycopy(guidBytes, 0, serverPeerInfo, 1, guidBytes.size)
            helper.writePairingPacket(output, 1, cipher.encrypt(serverPeerInfo))
          }
        }
      }

      val client = AdbPairingClient(
        keyManager = clientKm,
        keyMaterialExporter = { _, label, _, len ->
          assertEquals("adb-label\u0000", label)
          assertEquals(64, len)
          fixedExportedKey
        },
      )

      val msg = client.pair("127.0.0.1", port, expectedCode, timeoutMs = 10_000)
      serverTask.get(10, TimeUnit.SECONDS)

      assertTrue("Expected guid in pairing result: $msg", msg.contains("guid=adb-mock-device-guid"))
      assertTrue(receivedClientPubKey.endsWith(" toolbox@android"))
    } finally {
      executor.shutdownNow()
      clientDir.deleteRecursively()
      serverDir.deleteRecursively()
    }
  }

  @Test
  fun adbTransport_handlesAuthAndShellV2DemuxingOverLoopback() {
    val keyDir = Files.createTempDirectory("tb_adb_transport").toFile()
    val executor = Executors.newSingleThreadExecutor()
    try {
      val km = AdbKeyManager(keyDir)
      val serverSocket = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
      val port = serverSocket.localPort

      val serverTask = executor.submit {
        serverSocket.use { ss ->
          ss.accept().use { s ->
            val input = DataInputStream(s.inputStream)
            val output = DataOutputStream(s.outputStream)

            // 1. Expect CNXN from client
            val cnxn = AdbTransport.readPacket(input)
            assertEquals(AdbTransport.A_CNXN, cnxn.command)

            // 2. Challenge with AUTH TOKEN
            AdbTransport.writePacket(output, AdbTransport.A_AUTH, AdbTransport.AUTH_TOKEN, 0, ByteArray(20) { 0x5A })
            val authSig = AdbTransport.readPacket(input)
            assertEquals(AdbTransport.A_AUTH, authSig.command)
            assertEquals(AdbTransport.AUTH_SIGNATURE, authSig.arg0)
            assertEquals(256, authSig.data.size)

            // 3. Respond with CNXN advertising shell_v2
            AdbTransport.writePacket(
              output,
              AdbTransport.A_CNXN,
              AdbTransport.A_VERSION,
              256 * 1024,
              "device::ro.product.name=toolbox;features=shell_v2,cmd\u0000".toByteArray(StandardCharsets.UTF_8),
            )

            // 4. Expect OPEN shell,v2,raw:...
            val open = AdbTransport.readPacket(input)
            assertEquals(AdbTransport.A_OPEN, open.command)
            val clientLocalId = open.arg0
            val service = String(open.data, StandardCharsets.UTF_8).trimEnd('\u0000')
            assertTrue(service.startsWith("shell,v2,raw:"))

            val remoteId = 42
            AdbTransport.writePacket(output, AdbTransport.A_OKAY, remoteId, clientLocalId, ByteArray(0))

            // 5. Send shell_v2 frames split across two WRTE packets (stdout + stderr + exit=7)
            fun v2Frame(id: Byte, payload: ByteArray): ByteArray {
              val b = ByteBuffer.allocate(5 + payload.size).order(ByteOrder.LITTLE_ENDIAN)
              b.put(id).putInt(payload.size).put(payload)
              return b.array()
            }
            val combined = v2Frame(AdbTransport.SHELL_V2_ID_STDOUT, "hello_v2\n".toByteArray()) +
              v2Frame(AdbTransport.SHELL_V2_ID_STDERR, "warn_v2\n".toByteArray()) +
              v2Frame(AdbTransport.SHELL_V2_ID_EXIT, byteArrayOf(7))

            // Split mid-frame to test reassembly
            val splitAt = 7
            AdbTransport.writePacket(output, AdbTransport.A_WRTE, remoteId, clientLocalId, combined.copyOfRange(0, splitAt))
            assertEquals(AdbTransport.A_OKAY, AdbTransport.readPacket(input).command)

            AdbTransport.writePacket(output, AdbTransport.A_WRTE, remoteId, clientLocalId, combined.copyOfRange(splitAt, combined.size))
            assertEquals(AdbTransport.A_OKAY, AdbTransport.readPacket(input).command)

            // 6. Close stream
            AdbTransport.writePacket(output, AdbTransport.A_CLSE, remoteId, clientLocalId, ByteArray(0))
            assertEquals(AdbTransport.A_CLSE, AdbTransport.readPacket(input).command)
          }
        }
      }

      val transport = AdbTransport.connect("127.0.0.1", port, km, connectTimeoutMs = 5_000)
      transport.use { t ->
        assertTrue(t.supportsShellV2)
        val res = t.executeShell("echo hello_v2", timeoutMs = 5_000L)
        assertFalse(res.timedOut)
        assertTrue(res.usedShellV2)
        assertEquals("hello_v2\n", res.stdout)
        assertEquals("warn_v2\n", res.stderr)
        assertEquals(7, res.exitCode)
      }
      serverTask.get(10, TimeUnit.SECONDS)
    } finally {
      executor.shutdownNow()
      keyDir.deleteRecursively()
    }
  }
}
