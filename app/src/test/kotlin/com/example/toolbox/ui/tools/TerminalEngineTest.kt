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
}
