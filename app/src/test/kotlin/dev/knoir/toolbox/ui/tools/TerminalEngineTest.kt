package dev.knoir.toolbox.ui.tools

import dev.knoir.toolbox.ui.main.Tool
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
  fun localShellExecution_runsCommandAndTracksWorkingDirectory() {
    val controller = TerminalController(context = null)
    assertEquals(TerminalBackendMode.LOCAL_SHELL, controller.backendMode.value)

    val echoRes = controller.executeLocalShellCommandBlocking("echo hello_toolbox")
    assertEquals(0, echoRes.exitCode)
    assertEquals("hello_toolbox", echoRes.stdout.trim())
    assertEquals(TerminalBackendMode.LOCAL_SHELL, echoRes.backendMode)
    controller.dispose()
  }

  @Test
  fun backendSwitch_switchesBetweenOption1LocalShellAndOption3WirelessAdb() {
    val controller = TerminalController(context = null)
    assertEquals(TerminalBackendMode.LOCAL_SHELL, controller.backendMode.value)

    controller.selectBackendMode(TerminalBackendMode.WIRELESS_ADB)
    assertEquals(TerminalBackendMode.WIRELESS_ADB, controller.backendMode.value)

    controller.selectBackendMode(TerminalBackendMode.LOCAL_SHELL)
    assertEquals(TerminalBackendMode.LOCAL_SHELL, controller.backendMode.value)
    controller.dispose()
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
    controller.dispose()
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
    controller.dispose()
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
  fun parseHostPortInput_extractsInlinePortWhenPresent() {
    assertEquals("192.168.1.42" to 37891, parseHostPortInput("192.168.1.42:37891", 37000))
    assertEquals("127.0.0.1" to 41234, parseHostPortInput(" 127.0.0.1:41234 ", 5555))
    assertEquals("127.0.0.1" to 5555, parseHostPortInput("127.0.0.1", 5555))
    assertEquals("127.0.0.1" to 5555, parseHostPortInput("", 5555))
  }

  @Test
  fun bundledAdbBinary_buildsIsolatedEnvironmentWithDedicatedPort() {
    val env = BundledAdbBinary.buildEnvironment(context = null)
    assertEquals(BundledAdbBinary.ADB_SERVER_PORT.toString(), env["ANDROID_ADB_SERVER_PORT"])
    assertEquals("0", env["ADB_MDNS"])
    assertEquals("0", env["ADB_MDNS_OPENSCREEN"])
    assertTrue(!env["HOME"].isNullOrBlank())
    assertEquals(env["HOME"], env["ANDROID_USER_HOME"])
    assertTrue(!env["TMPDIR"].isNullOrBlank())
  }

  @Test
  fun wirelessAdbClient_connectSuccessParserRejectsFailedMessagesEvenOnExitZero() {
    assertTrue(
      WirelessAdbClient.isConnectSuccess(
        AdbCommandOutput(stdout = "connected to 127.0.0.1:38421", stderr = "", exitCode = 0),
      ),
    )
    assertTrue(
      WirelessAdbClient.isConnectSuccess(
        AdbCommandOutput(stdout = "already connected to 127.0.0.1:38421", stderr = "", exitCode = 0),
      ),
    )
    assertFalse(
      WirelessAdbClient.isConnectSuccess(
        AdbCommandOutput(stdout = "failed to connect to 127.0.0.1:38421", stderr = "", exitCode = 0),
      ),
    )
    assertFalse(
      WirelessAdbClient.isConnectSuccess(
        AdbCommandOutput(stdout = "cannot connect to 127.0.0.1:38421: Connection refused", stderr = "", exitCode = 0),
      ),
    )
  }

  @Test
  fun wirelessAdbClient_pairConnectExecuteAndDisconnectViaBundledAdb() = runBlocking {
    val repo = TerminalPreferencesRepository(context = null)
    val invocations = mutableListOf<List<String>>()
    var shellCalls = 0

    val client = WirelessAdbClient(
      context = null,
      repository = repo,
      processRunner = { args, _, _ ->
        invocations.add(args)
        when (args.firstOrNull()) {
          "pair" -> {
            val target = args.getOrNull(1).orEmpty()
            val code = args.getOrNull(2).orEmpty()
            if (code == "482915") {
              AdbCommandOutput(
                stdout = "Successfully paired to $target [guid=adb-mock-guid]",
                stderr = "",
                exitCode = 0,
              )
            } else {
              AdbCommandOutput(
                stdout = "",
                stderr = "Failed: Wrong password or connection was dropped.",
                exitCode = 1,
              )
            }
          }
          "connect" -> {
            val target = args.getOrNull(1).orEmpty()
            AdbCommandOutput(stdout = "connected to $target", stderr = "", exitCode = 0)
          }
          "disconnect" -> AdbCommandOutput(stdout = "disconnected", stderr = "", exitCode = 0)
          "-s" -> {
            val cmd = args.getOrNull(3).orEmpty()
            if (cmd == "id") {
              AdbCommandOutput(
                stdout = "uid=2000(shell) gid=2000(shell) groups=2000(shell)\n",
                stderr = "",
                exitCode = 0,
              )
            } else {
              shellCalls++
              if (shellCalls == 1) {
                // Simulate dropped connection on first shell call to verify auto-reconnect
                AdbCommandOutput(stdout = "", stderr = "error: device '127.0.0.1:41234' not found", exitCode = 1)
              } else {
                AdbCommandOutput(
                  stdout = "hello_adb\n\n__TOOLBOX_EXIT_MARKER__0\n__TOOLBOX_PWD_MARKER__/data/local/tmp\n",
                  stderr = "",
                  exitCode = 0,
                )
              }
            }
          }
          else -> AdbCommandOutput(stdout = "", stderr = "unexpected args: $args", exitCode = 1)
        }
      },
    )

    // 1. Wrong code fails and does not mark paired
    val badPair = client.pairWithCode("127.0.0.1", 37111, "000000")
    assertTrue(badPair.isFailure)
    assertFalse(repo.loadAdbPaired())

    // 2. Correct code (formatted with hyphen) succeeds and marks paired
    val goodPair = client.pairWithCode("127.0.0.1:37111", 1, "482-915")
    assertTrue("Expected pairing success, got: ${goodPair.exceptionOrNull()}", goodPair.isSuccess)
    assertTrue(repo.loadAdbPaired())

    // 3. Connect & verify uid=2000(shell)
    val conn = client.testConnection("127.0.0.1", 41234)
    assertTrue("Expected connect success, got: ${conn.exceptionOrNull()}", conn.isSuccess)
    assertTrue(conn.getOrThrow().contains("uid=2000(shell)"))

    // 4. Execute command (auto-reconnects on first 'device not found' and parses cwd + exit code)
    val exec = client.executeCommand("127.0.0.1", 41234, "echo hello_adb", "/sdcard")
    assertTrue("Expected exec success, got: ${exec.exceptionOrNull()}", exec.isSuccess)
    val result = exec.getOrThrow()
    assertEquals(0, result.exitCode)
    assertEquals("hello_adb", result.stdout)
    assertEquals("/data/local/tmp", result.updatedWorkingDirectory)
    assertEquals(TerminalBackendMode.WIRELESS_ADB, result.backendMode)

    // 5. Disconnect invokes `adb disconnect`
    client.disconnect("127.0.0.1", 41234)
    assertTrue(invocations.any { it.firstOrNull() == "disconnect" && it.getOrNull(1) == "127.0.0.1:41234" })
  }

  @Test
  fun wirelessAdbClient_fallsBackToLoopbackWhenPrimaryHostRefusesConnection() = runBlocking {
    val repo = TerminalPreferencesRepository(context = null)
    val attemptedTargets = mutableListOf<String>()

    val client = WirelessAdbClient(
      context = null,
      repository = repo,
      processRunner = { args, _, _ ->
        when (args.firstOrNull()) {
          "connect" -> {
            val target = args[1]
            attemptedTargets.add(target)
            if (target.startsWith("192.168.1.42:")) {
              AdbCommandOutput(stdout = "failed to connect to $target: Connection refused", stderr = "", exitCode = 0)
            } else {
              AdbCommandOutput(stdout = "connected to $target", stderr = "", exitCode = 0)
            }
          }
          "-s" -> AdbCommandOutput(stdout = "uid=2000(shell)\n", stderr = "", exitCode = 0)
          else -> AdbCommandOutput(stdout = "", stderr = "unexpected", exitCode = 1)
        }
      },
    )

    val conn = client.testConnection("192.168.1.42", 41234)
    assertTrue(conn.isSuccess)
    assertEquals(listOf("192.168.1.42:41234", "127.0.0.1:41234"), attemptedTargets)
  }

  @Test
  fun invokesAdbCommand_detectsCommandPositionAndIgnoresLiteralArguments() {
    // Positive cases: adb in command position or inspected via prefix builtins
    assertTrue(TerminalController.invokesAdbCommand("adb"))
    assertTrue(TerminalController.invokesAdbCommand("adb devices"))
    assertTrue(TerminalController.invokesAdbCommand("adb shell pm list packages"))
    assertTrue(TerminalController.invokesAdbCommand("adb -s 127.0.0.1:41234 shell id"))
    assertTrue(TerminalController.invokesAdbCommand("adb devices | grep 127"))
    assertTrue(TerminalController.invokesAdbCommand("ANDROID_SERIAL=127.0.0.1:41234 adb shell id"))
    assertTrue(TerminalController.invokesAdbCommand("echo hi && adb version"))
    assertTrue(TerminalController.invokesAdbCommand("which adb"))
    assertTrue(TerminalController.invokesAdbCommand("command -v adb"))
    assertTrue(TerminalController.invokesAdbCommand("type adb"))
    assertTrue(TerminalController.invokesAdbCommand("echo $(adb version)"))
    assertTrue(TerminalController.invokesAdbCommand("echo \"v=$(adb version)\""))

    // Negative cases: adb only appears as data/argument or substring
    assertFalse(TerminalController.invokesAdbCommand("id"))
    assertFalse(TerminalController.invokesAdbCommand("pm list packages"))
    assertFalse(TerminalController.invokesAdbCommand("echo adb"))
    assertFalse(TerminalController.invokesAdbCommand("echo 'adb devices'"))
    assertFalse(TerminalController.invokesAdbCommand("echo '\$(adb version)'"))
    assertFalse(TerminalController.invokesAdbCommand("getprop | grep adb"))
    assertFalse(TerminalController.invokesAdbCommand("settings get global adb_enabled"))
    assertFalse(TerminalController.invokesAdbCommand("which sh"))
    assertFalse(TerminalController.invokesAdbCommand("command -v ls && echo adb"))
    assertFalse(TerminalController.invokesAdbCommand("adb_tool --help"))
    assertFalse(TerminalController.invokesAdbCommand("myadb devices"))
  }

  @Test
  fun terminalController_runsBundledAdbInBothLocalShellAndWirelessAdbModes() = runBlocking {
    val mockAdb = File.createTempFile("mock_libadb_", ".sh").apply {
      writeText(
        """
        #!/bin/sh
        printf 'MOCK_ADB port=%s args=%s\n' "${'$'}ANDROID_ADB_SERVER_PORT" "${'$'}*"
        """.trimIndent(),
      )
      setExecutable(true)
      deleteOnExit()
    }

    val controller = TerminalController(
      context = null,
      adbBinaryResolver = { mockAdb },
    )
    try {
      // 1. Local Shell mode: `adb devices` and `which adb`
      val localRes = controller.executeLocalShellCommandBlocking("adb devices")
      assertEquals(0, localRes.exitCode)
      assertEquals("MOCK_ADB port=${BundledAdbBinary.ADB_SERVER_PORT} args=devices", localRes.stdout)

      val whichRes = controller.executeLocalShellCommandBlocking("which adb")
      assertEquals(0, whichRes.exitCode)
      assertEquals(mockAdb.absolutePath, whichRes.stdout)

      // 2. Wireless ADB mode: `adb devices | grep MOCK_ADB` routes to local bundled adb instead of adbd shell
      controller.selectBackendMode(TerminalBackendMode.WIRELESS_ADB)
      controller.executeCommand("adb devices | grep MOCK_ADB")
      val deadline = System.currentTimeMillis() + 5_000L
      while (System.currentTimeMillis() < deadline) {
        val hasStdout = controller.outputEntries.value.any {
          it.kind == TerminalLineKind.STDOUT && it.rawText.contains("MOCK_ADB")
        }
        if (hasStdout && !controller.isRunning.value) break
        delay(25)
      }

      val stdoutEntry = controller.outputEntries.value.lastOrNull { it.kind == TerminalLineKind.STDOUT }
      assertNotNull("Expected STDOUT from bundled adb in Wireless ADB mode", stdoutEntry)
      assertEquals(
        "MOCK_ADB port=${BundledAdbBinary.ADB_SERVER_PORT} args=devices",
        stdoutEntry!!.rawText,
      )
      assertEquals(TerminalBackendMode.WIRELESS_ADB, stdoutEntry.backendMode)
      assertEquals(0, stdoutEntry.exitCode)
    } finally {
      controller.dispose()
      mockAdb.delete()
    }
  }
}
