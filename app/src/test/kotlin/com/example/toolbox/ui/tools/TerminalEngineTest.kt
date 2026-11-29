package com.example.toolbox.ui.tools

import com.example.toolbox.ui.main.Tool
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.security.interfaces.RSAPublicKey
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalEngineTest {

  @Test
  fun terminalTool_isRegisteredBeforeSettings() {
    assertEquals(Tool.SETTINGS, Tool.entries.last())
    assertTrue(Tool.entries.indexOf(Tool.TERMINAL) < Tool.entries.indexOf(Tool.SETTINGS))
  }

  @Test
  fun ansiParser_stripsAndParsesSgrColorsAndBold() {
    val raw = "\u001B[1;32mToolbox\u001B[0m \u001B[31mError\u001B[0m Plain"
    assertEquals("Toolbox Error Plain", TerminalAnsiParser.stripAnsi(raw))

    val segments = TerminalAnsiParser.parse(raw)
    assertEquals(4, segments.size)
    assertEquals("Toolbox", segments[0].text)
    assertTrue(segments[0].isBold)
    assertEquals(32, segments[0].fgAnsiCode)

    assertEquals(" ", segments[1].text)
    assertFalse(segments[1].isBold)
    assertEquals(null, segments[1].fgAnsiCode)

    assertEquals("Error", segments[2].text)
    assertEquals(31, segments[2].fgAnsiCode)

    assertEquals(" Plain", segments[3].text)
    assertEquals(null, segments[3].fgAnsiCode)
  }

  @Test
  fun adbProtocol_packetEncodeAndDecodeRoundTrips() {
    val payload = "shell:id\u0000".toByteArray(StandardCharsets.UTF_8)
    val packet = AdbProtocol.AdbPacket(
      command = AdbProtocol.CMD_OPEN,
      arg0 = 1,
      arg1 = 0,
      payload = payload,
    )
    assertEquals("OPEN", packet.commandName)

    val encoded = packet.encode()
    assertEquals(24 + payload.size, encoded.size)

    val header = encoded.copyOfRange(0, 24)
    val body = encoded.copyOfRange(24, encoded.size)
    val decoded = AdbProtocol.AdbPacket.decode(header, body)

    assertEquals(AdbProtocol.CMD_OPEN, decoded.command)
    assertEquals(1, decoded.arg0)
    assertEquals(0, decoded.arg1)
    assertArrayEquals(payload, decoded.payload)

    val buf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
    assertEquals(AdbProtocol.CMD_OPEN, buf.int)
    assertEquals(1, buf.int)
    assertEquals(0, buf.int)
    assertEquals(payload.size, buf.int)
    val expectedChecksum = payload.fold(0) { acc, b -> acc + (b.toInt() and 0xFF) }
    assertEquals(expectedChecksum, buf.int)
    assertEquals(AdbProtocol.CMD_OPEN xor -1, buf.int)
  }

  @Test
  fun adbProtocol_rsaKeyGenerationAndSigningWorks() {
    val repo = TerminalPreferencesRepository(context = null)
    val kp = repo.getOrCreateAdbRsaKeyPair()
    assertNotNull(kp.public)
    assertNotNull(kp.private)

    val pubBytes = AdbProtocol.encodeAndroidRsaPublicKey(kp.public as RSAPublicKey, "toolbox@test")
    val pubStr = String(pubBytes, StandardCharsets.UTF_8)
    assertTrue(pubStr.endsWith(" toolbox@test\u0000"))

    val token = ByteArray(20) { (it + 1).toByte() }
    val sig = AdbProtocol.signAdbToken(kp.private, token)
    assertEquals(256, sig.size)
  }

  @Test
  fun localShellExecution_runsCommandAndTracksWorkingDirectory() {
    val controller = TerminalController(context = null)
    assertEquals(TerminalBackendMode.LOCAL_SHELL, controller.backendMode.value)

    val echoRes = controller.executeLocalShellCommandBlocking("echo hello_toolbox")
    assertEquals(0, echoRes.exitCode)
    assertEquals("hello_toolbox", echoRes.stdout.trim())
    assertEquals(TerminalBackendMode.LOCAL_SHELL, echoRes.backendMode)
  }

  @Test
  fun backendSwitch_switchesBetweenOption1LocalShellAndOption3WirelessAdb() {
    val controller = TerminalController(context = null)
    assertEquals(TerminalBackendMode.LOCAL_SHELL, controller.backendMode.value)

    controller.selectBackendMode(TerminalBackendMode.WIRELESS_ADB)
    assertEquals(TerminalBackendMode.WIRELESS_ADB, controller.backendMode.value)

    controller.selectBackendMode(TerminalBackendMode.LOCAL_SHELL)
    assertEquals(TerminalBackendMode.LOCAL_SHELL, controller.backendMode.value)
  }

  @Test
  fun catalogFilter_filtersByQueryCategoryAndFavorites() {
    val repo = TerminalPreferencesRepository(context = null)
    val initialFavs = repo.loadFavoriteCommandIds()
    assertTrue(initialFavs.isEmpty())

    val favs = repo.toggleFavoriteCommand("dump_battery")
    assertTrue(favs.contains("dump_battery"))

    val allResults = TerminalCatalog.filterPresets(
      query = "",
      category = TerminalCommandCategory.ALL,
      favoriteIds = favs,
    )
    assertEquals(TerminalCatalog.BUILT_IN_PRESETS.size, allResults.size)

    val dumpsysResults = TerminalCatalog.filterPresets(
      query = "dumpsys battery",
      category = TerminalCommandCategory.ALL,
      favoriteIds = favs,
    )
    assertTrue(dumpsysResults.any { it.id == "dump_battery" })
  }

  @Test
  fun hiddenShellEasterEggs_respondToClassicUnixCommands() {
    val controller = TerminalController(context = null)

    val deniedSandwich = controller.executeLocalShellCommandBlocking("make me a sandwich")
    assertEquals(0, deniedSandwich.exitCode)
    assertEquals(TerminalEasterEggs.MAKE_SANDWICH_DENIED, deniedSandwich.stdout)

    val sudoSandwich = controller.executeLocalShellCommandBlocking("sudo make me a sandwich")
    assertEquals(0, sudoSandwich.exitCode)
    assertEquals(TerminalEasterEggs.SUDO_MAKE_SANDWICH_GRANTED, sudoSandwich.stdout)

    val cowsayRes = controller.executeLocalShellCommandBlocking("cowsay hello toolbox")
    assertTrue(cowsayRes.stdout.contains("< hello toolbox >"))
    assertTrue(cowsayRes.stdout.contains("(oo)\\_______"))

    val slRes = controller.executeLocalShellCommandBlocking("sl")
    assertTrue(slRes.stdout.contains("Choo choo!"))

    val fortuneRes = controller.executeLocalShellCommandBlocking("fortune")
    assertTrue(GOOD_POSITIVE_MESSAGES.contains(fortuneRes.stdout))

    val neofetchRes = controller.executeLocalShellCommandBlocking("neofetch")
    assertTrue(TerminalAnsiParser.stripAnsi(neofetchRes.stdout).contains("toolbox@android"))

    val matrixRes = controller.executeLocalShellCommandBlocking("matrix")
    assertTrue(TerminalAnsiParser.stripAnsi(matrixRes.stdout).contains("Wake up, Neo..."))
  }
  @Test
  fun localShellExecution_timeoutKillsProcessAndReturns124() {
    val controller = TerminalController(context = null)
    val start = System.currentTimeMillis()
    val res = controller.executeLocalShellCommandBlocking(
      command = "sleep 30",
      workingDirectory = System.getProperty("java.io.tmpdir") ?: "/",
      customEnv = emptyMap(),
      timeoutMs = 500L,
    )
    val elapsed = System.currentTimeMillis() - start
    assertEquals(TerminalController.TIMEOUT_EXIT_CODE, res.exitCode)
    assertTrue(res.stderr.contains("timed out"))
    assertTrue("Timed-out command took too long: ${elapsed}ms", elapsed < 10_000L)
    val proc = controller.lastLocalProcess
    assertNotNull(proc)
    assertFalse(proc!!.isAlive)
    controller.dispose()
  }

  @Test
  fun compoundExportCommands_areRunByShellNotSwallowed() {
    val controller = TerminalController(context = null)
    val res = controller.executeLocalShellCommandBlocking("export A=1 && echo \$A")
    assertEquals(0, res.exitCode)
    assertEquals("1", res.stdout.trim())

    val pathRes = controller.executeLocalShellCommandBlocking("export PATH=\"\$PATH:/x\" && echo ok")
    assertEquals(0, pathRes.exitCode)
    assertEquals("ok", pathRes.stdout.trim())

    assertTrue(TerminalController.containsShellOperators("export A=1 && echo \$A"))
    assertTrue(TerminalController.containsShellOperators("export A=1; echo"))
    assertFalse(TerminalController.containsShellOperators("export A=1"))
  }

  @Test
  fun executeCommand_compoundExportProducesShellOutput() {
    val controller = TerminalController(context = null)
    controller.executeCommand("export A=1 && echo \$A")
    val deadline = System.currentTimeMillis() + 10_000L
    var stdout: TerminalOutputEntry? = null
    while (System.currentTimeMillis() < deadline) {
      stdout = controller.outputEntries.value.lastOrNull { it.kind == TerminalLineKind.STDOUT }
      if (stdout != null && !controller.isRunning.value) break
      Thread.sleep(20)
    }
    assertNotNull(stdout)
    assertEquals("1", stdout!!.rawText.trim())
    assertFalse(controller.customEnvVars.value.containsKey("A"))
    controller.dispose()
  }

  @Test
  fun standaloneExport_expandsVariablesAgainstCurrentEnvironment() {
    val controller = TerminalController(context = null)
    controller.executeCommand("export BASE_VAR=hello")
    assertEquals("hello", controller.customEnvVars.value["BASE_VAR"])
    controller.executeCommand("export DERIVED=\"\${BASE_VAR}-\$BASE_VAR\"")
    assertEquals("hello-hello", controller.customEnvVars.value["DERIVED"])
    controller.executeCommand("export LITERAL='\$BASE_VAR'")
    assertEquals("\$BASE_VAR", controller.customEnvVars.value["LITERAL"])
    val home = controller.executeLocalShellCommandBlocking("cd ~ && pwd")
    assertEquals(0, home.exitCode)
    assertEquals(
      java.io.File(home.stdout.trim()).canonicalPath,
      java.io.File(home.updatedWorkingDirectory).canonicalPath,
    )
    assertEquals("1-", TerminalController.expandEnvReferences("\$Y-\$UNKNOWN_VAR", mapOf("Y" to "1")))
    controller.dispose()
  }

  @Test
  fun ansiParser_consumesExtendedColorArgumentsAsUnits() {
    val bold256 = TerminalAnsiParser.parse("\u001B[1;38;5;0mX")
    assertEquals("X", bold256.single().text)
    assertTrue(bold256.single().isBold)
    assertEquals(30, bold256.single().fgAnsiCode)

    // 38;2;1;0;0 must not be read as bold (1) + reset (0)
    val trueColor = TerminalAnsiParser.parse("\u001B[1m\u001B[38;2;1;0;0mY")
    assertTrue(trueColor.single().isBold)

    // 48;5;1 must not be interpreted as bold
    val bg = TerminalAnsiParser.parse("\u001B[48;5;1mZ")
    assertFalse(bg.single().isBold)
    assertEquals(41, bg.single().bgAnsiCode)
  }

  @Test
  fun adbReadPacket_rejectsBadMagicAndOversizedPayload() {
    val good = AdbProtocol.AdbPacket(AdbProtocol.CMD_OKAY, 1, 2, byteArrayOf(1, 2, 3)).encode()
    val decoded = AdbProtocol.readPacket(java.io.DataInputStream(java.io.ByteArrayInputStream(good)))
    assertEquals(AdbProtocol.CMD_OKAY, decoded.command)
    assertArrayEquals(byteArrayOf(1, 2, 3), decoded.payload)

    val badMagic = good.copyOf()
    badMagic[20] = (badMagic[20].toInt() xor 0x01).toByte()
    assertThrows(java.io.IOException::class.java) {
      AdbProtocol.readPacket(java.io.DataInputStream(java.io.ByteArrayInputStream(badMagic)))
    }

    val oversized = good.copyOf()
    ByteBuffer.wrap(oversized).order(ByteOrder.LITTLE_ENDIAN).putInt(12, AdbProtocol.MAX_PAYLOAD + 1)
    assertThrows(java.io.IOException::class.java) {
      AdbProtocol.readPacket(java.io.DataInputStream(java.io.ByteArrayInputStream(oversized)))
    }
  }

  @Test
  fun autocomplete_escapesSpacesInCompletedNames() {
    val dir = java.nio.file.Files.createTempDirectory("tb_term_ac").toFile()
    try {
      java.io.File(dir, "My Folder").mkdirs()
      java.io.File(dir, "My Folder/inner file.txt").writeText("x")
      val controller = TerminalController(context = null)
      controller.executeLocalShellCommandBlocking("true") // warm-up
      val path = dir.absolutePath
      val completed = controller.autocompleteInput("cd $path/My")
      assertEquals("cd $path/My\\ Folder/", completed)
      val nested = controller.autocompleteInput("cat $path/My\\ Folder/in")
      assertEquals("cat $path/My\\ Folder/inner\\ file.txt", nested)
      controller.dispose()
    } finally {
      dir.deleteRecursively()
    }
  }

  @Test
  fun spake2_pointsAndScalarMultMatchBoringSslPrecompTables() {
    val (mx, my) = AdbSpake2.M.toAffine()
    assertEquals(
      java.math.BigInteger("31406539342727633121250288103050113562375374900226415211311216773867585644232"),
      mx,
    )
    assertEquals(
      java.math.BigInteger("21177308356423958466833845032658859666296341766942662650232962324899758529114"),
      my,
    )

    val (nx, ny) = AdbSpake2.N.toAffine()
    assertEquals(
      java.math.BigInteger("49918732221787544735331783592030787422991506689877079631459872391322455579424"),
      nx,
    )
    assertEquals(
      java.math.BigInteger("54629554431565467720832445949441049581317094546788069926228343916274969994000"),
      ny,
    )

    // Verify [2^64] M matches entry index 1 (bytes 64..127) of BoringSSL's kSpakeMSmallPrecomp
    val mTimes2Pow64 = AdbSpake2.scalarMult(AdbSpake2.M, java.math.BigInteger.ONE.shiftLeft(64))
    val (mx64, my64) = mTimes2Pow64.toAffine()
    val expectedMx64 = AdbSpake2.hexToBytes(
      "0389afc0612d9e35eb0e03e0b7fba5bc44be0c890a0fd659479ee63d369dff44",
    )
    val expectedMy64 = AdbSpake2.hexToBytes(
      "5eacabe53ad5b0359f6d7fbac0850ef4703f13904c501aeec5eb69fe9842871d",
    )
    assertArrayEquals(expectedMx64, AdbSpake2.encodeLittleEndian32(mx64))
    assertArrayEquals(expectedMy64, AdbSpake2.encodeLittleEndian32(my64))

    // Verify [2^64] N matches entry index 1 (bytes 64..127) of BoringSSL's kSpakeNSmallPrecomp
    val nTimes2Pow64 = AdbSpake2.scalarMult(AdbSpake2.N, java.math.BigInteger.ONE.shiftLeft(64))
    val (nx64, ny64) = nTimes2Pow64.toAffine()
    val expectedNx64 = AdbSpake2.hexToBytes(
      "93f157976ef06e45374af40b1851f54f673cdcec84edd0ebcafbdbff7feba823",
    )
    val expectedNy64 = AdbSpake2.hexToBytes(
      "688713646a10f745e00f3221597c0e50ad56d712697b58f8b93ba5bb4d1b871c",
    )
    assertArrayEquals(expectedNx64, AdbSpake2.encodeLittleEndian32(nx64))
    assertArrayEquals(expectedNy64, AdbSpake2.encodeLittleEndian32(ny64))
  }

  @Test
  fun spake2AndPairingCipher_exchangePeerInfoAndRejectWrongCodeOrBitFlips() {
    val password = "482915".toByteArray(StandardCharsets.UTF_8) + ByteArray(64) { (it * 3).toByte() }
    repeat(8) {
      val client = AdbSpake2(AdbSpake2.Role.CLIENT)
      val server = AdbSpake2(AdbSpake2.Role.SERVER)

      val clientMsg = client.generateMessage(password)
      val serverMsg = server.generateMessage(password)
      assertEquals(32, clientMsg.size)
      assertEquals(32, serverMsg.size)

      val clientKey = client.processMessage(serverMsg)
      val serverKey = server.processMessage(clientMsg)
      assertNotNull(clientKey)
      assertNotNull(serverKey)
      assertArrayEquals(clientKey, serverKey)

      val clientCipher = AdbPairingCipher(clientKey!!)
      val serverCipher = AdbPairingCipher(serverKey!!)
      val payload = "hello_adb_pairing_peer_info".toByteArray(StandardCharsets.UTF_8)
      val encrypted = clientCipher.encrypt(payload)
      assertEquals(payload.size + 16, encrypted.size)
      assertArrayEquals(payload, serverCipher.decrypt(encrypted))
    }

    // Wrong 6-digit code must fail AEAD decryption
    val wrongClient = AdbSpake2(AdbSpake2.Role.CLIENT)
    val rightServer = AdbSpake2(AdbSpake2.Role.SERVER)
    val cMsg = wrongClient.generateMessage("000000".toByteArray(StandardCharsets.UTF_8))
    val sMsg = rightServer.generateMessage("999999".toByteArray(StandardCharsets.UTF_8))
    val cKey = wrongClient.processMessage(sMsg)!!
    val sKey = rightServer.processMessage(cMsg)!!
    assertFalse(cKey.contentEquals(sKey))

    val wrongCipher = AdbPairingCipher(cKey)
    val rightCipher = AdbPairingCipher(sKey)
    val sealed = wrongCipher.encrypt(ByteArray(128) { 0x42 })
    assertThrows(javax.crypto.AEADBadTagException::class.java) {
      rightCipher.decrypt(sealed)
    }

    // Corrupted SPAKE2 message bit must never yield matching keys
    val alice = AdbSpake2(AdbSpake2.Role.CLIENT)
    val bob = AdbSpake2(AdbSpake2.Role.SERVER)
    val aMsg = alice.generateMessage(password)
    val bMsg = bob.generateMessage(password)
    val corrupted = aMsg.copyOf()
    corrupted[5] = (corrupted[5].toInt() xor 0x04).toByte()
    val aSecret = alice.processMessage(bMsg)
    val bSecret = bob.processMessage(corrupted)
    assertFalse(aSecret != null && bSecret != null && aSecret.contentEquals(bSecret))
  }

  @Test
  fun x509CertificateGenerator_producesValidSelfSignedCertificate() {
    val repo = TerminalPreferencesRepository(context = null)
    val kp = repo.getOrCreateAdbRsaKeyPair()
    val cert = repo.getOrCreateAdbCertificate()
    cert.checkValidity()
    cert.verify(kp.public)
    assertEquals(kp.public, cert.publicKey)
  }

  @Test
  fun parseHostPortInput_extractsInlinePortWhenPresent() {
    assertEquals("192.168.1.42" to 37891, parseHostPortInput("192.168.1.42:37891", 37000))
    assertEquals("127.0.0.1" to 41234, parseHostPortInput(" 127.0.0.1:41234 ", 5555))
    assertEquals("127.0.0.1" to 5555, parseHostPortInput("127.0.0.1", 5555))
    assertEquals("127.0.0.1" to 5555, parseHostPortInput("", 5555))
  }

  @Test
  fun wirelessAdbClient_endToEndSpake2TlsPairingAndStlsShellExecution() = kotlinx.coroutines.runBlocking {
    val clientRepo = TerminalPreferencesRepository(context = null)
    val serverRepo = TerminalPreferencesRepository(context = null)
    val serverKeyPair = serverRepo.getOrCreateAdbRsaKeyPair()
    val serverCert = serverRepo.getOrCreateAdbCertificate()

    // Deterministic test TLS keying material binding the TLS 1.3 channel (since OpenJDK 17
    // SSLSocket on desktop test runners predates JDK 25's exportKeyingMaterialData API, while
    // Android uses public android.net.ssl.SSLSockets.exportKeyingMaterial).
    val sharedTlsExport = ByteArray(AdbPairingProtocol.EXPORTED_KEY_SIZE) { (0xA5 xor it).toByte() }
    val expectedPairingCode = "482915"
    val authorizedRsaPublicKeys = java.util.Collections.synchronizedSet(mutableSetOf<RSAPublicKey>())

    fun buildServerSslContext(): javax.net.ssl.SSLContext {
      val trustAll = arrayOf<javax.net.ssl.X509TrustManager>(
        object : javax.net.ssl.X509TrustManager {
          override fun checkClientTrusted(
            chain: Array<out java.security.cert.X509Certificate>?,
            authType: String?,
          ) {
            require(!chain.isNullOrEmpty()) { "Client did not present an X.509 certificate" }
          }

          override fun checkServerTrusted(
            chain: Array<out java.security.cert.X509Certificate>?,
            authType: String?,
          ) = Unit

          override fun getAcceptedIssuers(): Array<java.security.cert.X509Certificate> = emptyArray()
        },
      )
      val km = arrayOf<javax.net.ssl.KeyManager>(
        object : javax.net.ssl.X509ExtendedKeyManager() {
          override fun getClientAliases(
            keyType: String?,
            issuers: Array<out java.security.Principal>?,
          ): Array<String> = emptyArray()

          override fun chooseClientAlias(
            keyType: Array<out String>?,
            issuers: Array<out java.security.Principal>?,
            socket: java.net.Socket?,
          ): String? = null

          override fun getServerAliases(
            keyType: String?,
            issuers: Array<out java.security.Principal>?,
          ): Array<String> = arrayOf("adb-server")

          override fun chooseServerAlias(
            keyType: String?,
            issuers: Array<out java.security.Principal>?,
            socket: java.net.Socket?,
          ): String = "adb-server"

          override fun chooseEngineServerAlias(
            keyType: String?,
            issuers: Array<out java.security.Principal>?,
            engine: javax.net.ssl.SSLEngine?,
          ): String = "adb-server"

          override fun getCertificateChain(alias: String?): Array<java.security.cert.X509Certificate> =
            arrayOf(serverCert)

          override fun getPrivateKey(alias: String?): java.security.PrivateKey = serverKeyPair.private
        },
      )
      return javax.net.ssl.SSLContext.getInstance("TLSv1.3").apply {
        init(km, trustAll, java.security.SecureRandom())
      }
    }

    val serverSslContext = buildServerSslContext()

    // 1. Start mock AOSP Wireless Debugging SPAKE2+TLS pairing server (accepts 2 attempts: 1 bad code, 1 good code)
    val pairingServerSocket = (serverSslContext.serverSocketFactory.createServerSocket(
      0,
      4,
      java.net.InetAddress.getByName("127.0.0.1"),
    ) as javax.net.ssl.SSLServerSocket).apply {
      needClientAuth = true
      enabledProtocols = arrayOf("TLSv1.3")
    }
    val pairingPort = pairingServerSocket.localPort

    val pairingServerThread = Thread {
      repeat(2) {
        pairingServerSocket.accept().use { sock ->
          val ssl = sock as javax.net.ssl.SSLSocket
          ssl.startHandshake()
          val peerCerts = ssl.session.peerCertificates
          val clientX509 = peerCerts.first() as java.security.cert.X509Certificate
          val tlsIn = java.io.DataInputStream(ssl.inputStream)
          val tlsOut = java.io.DataOutputStream(ssl.outputStream)

          val fullPswd = expectedPairingCode.toByteArray(StandardCharsets.UTF_8) + sharedTlsExport
          val serverSpake = AdbSpake2(AdbSpake2.Role.SERVER)
          val serverMsg = serverSpake.generateMessage(fullPswd)

          val (msgType, clientMsg) = AdbPairingProtocol.readPacket(tlsIn)
          assertEquals(AdbPairingProtocol.TYPE_SPAKE2_MSG, msgType)
          AdbPairingProtocol.writePacket(tlsOut, AdbPairingProtocol.TYPE_SPAKE2_MSG, serverMsg)

          val sharedKey = serverSpake.processMessage(clientMsg) ?: return@use
          val serverCipher = AdbPairingCipher(sharedKey)

          val (peerInfoType, encClientPeerInfo) = AdbPairingProtocol.readPacket(tlsIn)
          assertEquals(AdbPairingProtocol.TYPE_PEER_INFO, peerInfoType)
          val decClientPeerInfo = try {
            serverCipher.decrypt(encClientPeerInfo)
          } catch (_: javax.crypto.AEADBadTagException) {
            return@use // Close socket on wrong code, matching adbd PairingConnectionCtx!
          }
          assertEquals(AdbPairingProtocol.PEER_INFO_SIZE, decClientPeerInfo.size)
          assertEquals(AdbPairingProtocol.PEER_INFO_TYPE_RSA_PUB_KEY, decClientPeerInfo[0])

          // Verify PeerInfo contains toolbox@android public key and authorize client's RSA public key
          val keyString = String(
            decClientPeerInfo,
            1,
            decClientPeerInfo.size - 1,
            StandardCharsets.UTF_8,
          ).substringBefore('\u0000')
          assertTrue(keyString.endsWith(" toolbox@android"))
          authorizedRsaPublicKeys.add(clientX509.publicKey as RSAPublicKey)

          val serverGuidPeerInfo = ByteArray(AdbPairingProtocol.PEER_INFO_SIZE).apply {
            this[0] = AdbPairingProtocol.PEER_INFO_TYPE_DEVICE_GUID
            val guid = "adb-mock-guid\u0000".toByteArray(StandardCharsets.UTF_8)
            System.arraycopy(guid, 0, this, 1, guid.size)
          }
          AdbPairingProtocol.writePacket(
            tlsOut,
            AdbPairingProtocol.TYPE_PEER_INFO,
            serverCipher.encrypt(serverGuidPeerInfo),
          )
        }
      }
    }.apply {
      isDaemon = true
      start()
    }

    // 2. Start mock AOSP Wireless Debugging STLS connect server
    val connectServerSocket = java.net.ServerSocket(0, 4, java.net.InetAddress.getByName("127.0.0.1"))
    val connectPort = connectServerSocket.localPort

    val connectServerThread = Thread {
      connectServerSocket.accept().use { rawSock ->
        val rawIn = java.io.DataInputStream(rawSock.getInputStream())
        val rawOut = java.io.DataOutputStream(rawSock.getOutputStream())

        val cnxn = AdbProtocol.readPacket(rawIn)
        assertEquals(AdbProtocol.CMD_CNXN, cnxn.command)

        // Require STLS upgrade (Android 11+ Wireless Debugging)
        rawOut.write(
          AdbProtocol.AdbPacket(AdbProtocol.CMD_STLS, AdbProtocol.STLS_VERSION, 0).encode(),
        )
        rawOut.flush()
        val clientStls = AdbProtocol.readPacket(rawIn)
        assertEquals(AdbProtocol.CMD_STLS, clientStls.command)

        val sslSock = serverSslContext.socketFactory.createSocket(
          rawSock,
          "127.0.0.1",
          rawSock.port,
          true,
        ) as javax.net.ssl.SSLSocket
        sslSock.useClientMode = false
        sslSock.needClientAuth = true
        sslSock.enabledProtocols = arrayOf("TLSv1.3")
        sslSock.startHandshake()

        // Verify client X.509 certificate matches the RSA public key authorized via SPAKE2 pairing!
        val presentedKey = sslSock.session.peerCertificates.first().publicKey as RSAPublicKey
        assertTrue("Client RSA key was not authorized by SPAKE2 pairing", presentedKey in authorizedRsaPublicKeys)

        val tlsIn = java.io.DataInputStream(sslSock.inputStream)
        val tlsOut = java.io.DataOutputStream(sslSock.outputStream)
        tlsOut.write(
          AdbProtocol.AdbPacket(
            command = AdbProtocol.CMD_CNXN,
            arg0 = AdbProtocol.VERSION_A_VERSION,
            arg1 = AdbProtocol.MAX_PAYLOAD,
            payload = "device::ro.product.name=toolbox\u0000".toByteArray(StandardCharsets.UTF_8),
          ).encode(),
        )
        tlsOut.flush()

        val openPkt = AdbProtocol.readPacket(tlsIn)
        assertEquals(AdbProtocol.CMD_OPEN, openPkt.command)
        val clientStreamId = openPkt.arg0
        val serverStreamId = 7
        tlsOut.write(AdbProtocol.AdbPacket(AdbProtocol.CMD_OKAY, serverStreamId, clientStreamId).encode())
        val replyBytes = "uid=2000(shell) gid=2000(shell) groups=2000(shell)\n".toByteArray(StandardCharsets.UTF_8)
        tlsOut.write(
          AdbProtocol.AdbPacket(AdbProtocol.CMD_WRTE, serverStreamId, clientStreamId, replyBytes).encode(),
        )
        tlsOut.flush()
        val ack = AdbProtocol.readPacket(tlsIn)
        assertEquals(AdbProtocol.CMD_OKAY, ack.command)
        tlsOut.write(AdbProtocol.AdbPacket(AdbProtocol.CMD_CLSE, serverStreamId, clientStreamId).encode())
        tlsOut.flush()
      }
    }.apply {
      isDaemon = true
      start()
    }

    try {
      val client = WirelessAdbClient(
        repository = clientRepo,
        keyingMaterialExporter = { _, len -> sharedTlsExport.copyOf(len) },
      )

      // Attempt 1: Wrong pairing code must fail and NOT mark repository paired
      val badResult = client.pairWithCode("127.0.0.1", pairingPort, "111111")
      assertTrue(badResult.isFailure)
      assertFalse(clientRepo.loadAdbPaired())
      assertTrue(authorizedRsaPublicKeys.isEmpty())

      // Attempt 2: Correct pairing code (even formatted with hyphen/spaces) succeeds via SPAKE2
      val goodResult = client.pairWithCode("127.0.0.1:$pairingPort", 1, "482-915")
      assertTrue("Expected pairing success, got: ${goodResult.exceptionOrNull()}", goodResult.isSuccess)
      assertTrue(clientRepo.loadAdbPaired())
      assertEquals(1, authorizedRsaPublicKeys.size)

      // Attempt 3: Connect to STLS Wireless Debugging port using the paired RSA key + X.509 cert
      val connectResult = client.testConnection("127.0.0.1", connectPort)
      assertTrue("Expected STLS connect success, got: ${connectResult.exceptionOrNull()}", connectResult.isSuccess)
      assertTrue(connectResult.getOrThrow().contains("uid=2000(shell)"))

      pairingServerThread.join(5000)
      connectServerThread.join(5000)
    } finally {
      runCatching { pairingServerSocket.close() }
      runCatching { connectServerSocket.close() }
    }
  }
}
