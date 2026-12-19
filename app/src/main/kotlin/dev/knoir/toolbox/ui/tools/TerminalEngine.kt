package dev.knoir.toolbox.ui.tools

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.Environment
import androidx.compose.runtime.Immutable
import dev.knoir.toolbox.adb.AdbKeyManager
import dev.knoir.toolbox.adb.AdbPairingClient
import dev.knoir.toolbox.adb.AdbTransport
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.net.ConnectException
import java.net.Inet4Address
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

const val TERMINAL_PREFERENCES_NAME = "terminal_preferences"
const val PREF_KEY_TERMINAL_BACKEND = "terminal_backend_mode"
const val PREF_KEY_TERMINAL_FAVORITE_COMMANDS = "terminal_favorite_commands"
const val PREF_KEY_TERMINAL_CUSTOM_COMMANDS = "terminal_custom_commands"
const val PREF_KEY_TERMINAL_COMMAND_HISTORY = "terminal_command_history"
const val PREF_KEY_TERMINAL_ADB_HOST = "terminal_adb_host"
const val PREF_KEY_TERMINAL_ADB_CONNECT_PORT = "terminal_adb_connect_port"
const val PREF_KEY_TERMINAL_ADB_PAIR_PORT = "terminal_adb_pair_port"
const val PREF_KEY_TERMINAL_ADB_PAIRED = "terminal_adb_paired"
const val PREF_KEY_TERMINAL_FONT_SIZE_SP = "terminal_font_size_sp"

const val DEFAULT_TERMINAL_ADB_HOST = "127.0.0.1"
const val DEFAULT_TERMINAL_ADB_PORT = 5555
const val DEFAULT_TERMINAL_PAIR_PORT = 37000
const val DEFAULT_TERMINAL_FONT_SIZE_SP = 13f
const val MIN_TERMINAL_FONT_SIZE_SP = 10f
const val MAX_TERMINAL_FONT_SIZE_SP = 20f
const val MAX_TERMINAL_HISTORY_SIZE = 100
const val MAX_TERMINAL_OUTPUT_LINES = 1500

/**
 * Available execution backends for the Terminal tool:
 * - [LOCAL_SHELL]: Option 1 (default) — executes directly in `/system/bin/sh` as the app sandbox user.
 * - [WIRELESS_ADB]: Option 3 — connects over loopback (`127.0.0.1`) to Android's Wireless Debugging
 *   / local `adbd` daemon to run commands with elevated `uid=2000(shell)` privileges.
 */
enum class TerminalBackendMode(
  val title: String,
  val shortTitle: String,
  val subtitle: String,
  val promptSymbol: String,
) {
  LOCAL_SHELL(
    title = "Local Shell (sh)",
    shortTitle = "Local Shell",
    subtitle = "/system/bin/sh • App Sandbox",
    promptSymbol = "$",
  ),
  WIRELESS_ADB(
    title = "Wireless ADB (shell)",
    shortTitle = "Wireless ADB",
    subtitle = "Loopback adbd • UID 2000 Privileged",
    promptSymbol = "#",
  ),
}

/**
 * Connection lifecycle state for Option 3 ([TerminalBackendMode.WIRELESS_ADB]).
 */
enum class AdbConnectionState(val label: String) {
  DISCONNECTED("Disconnected"),
  DISCOVERING("Discovering Wireless ADB..."),
  PAIRING("Pairing with Wireless ADB..."),
  CONNECTING("Connecting to adbd..."),
  CONNECTED("Connected (uid=2000 shell)"),
  ERROR("Connection Error"),
}

/**
 * Category filter pills for the searchable command catalog overlay & quick-run presets.
 */
enum class TerminalCommandCategory(val label: String) {
  ALL("All"),
  FAVORITES("Favorites"),
  SYSTEM_INFO("System & OS"),
  NETWORK("Network"),
  PACKAGES_AND_APPS("Packages & Apps"),
  PROCESSES_AND_PERF("Processes & Perf"),
  LOGS_AND_DUMPSYS("Logs & Dumpsys"),
  STORAGE_AND_FILES("Storage & Files"),
  CUSTOM("Custom"),
}

/**
 * A curated or user-created shell command preset in the Terminal command catalog.
 */
@Immutable
data class TerminalCommandPreset(
  val id: String,
  val title: String,
  val command: String,
  val description: String,
  val category: TerminalCommandCategory,
  val requiresAdbPrivilege: Boolean = false,
  val isCustom: Boolean = false,
) {
  fun toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("command", command)
    put("description", description)
    put("category", category.name)
    put("requiresAdbPrivilege", requiresAdbPrivilege)
    put("isCustom", isCustom)
  }

  companion object {
    fun fromJson(json: JSONObject): TerminalCommandPreset? {
      val id = json.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }
      val title = json.optString("title", "").trim()
      val command = json.optString("command", "").trim()
      if (title.isEmpty() || command.isEmpty()) return null
      val description = json.optString("description", "").trim().ifEmpty { command }
      val catRaw = json.optString("category", TerminalCommandCategory.CUSTOM.name)
      val category = TerminalCommandCategory.entries.firstOrNull {
        it.name.equals(catRaw, ignoreCase = true)
      } ?: TerminalCommandCategory.CUSTOM
      return TerminalCommandPreset(
        id = id,
        title = title,
        command = command,
        description = description,
        category = category,
        requiresAdbPrivilege = json.optBoolean("requiresAdbPrivilege", false),
        isCustom = json.optBoolean("isCustom", true),
      )
    }
  }
}

/**
 * Kind of line entry in the terminal scrollback buffer.
 */
enum class TerminalLineKind {
  BANNER,
  COMMAND,
  STDOUT,
  STDERR,
  STATUS,
}

/**
 * Styled segment produced by the ANSI SGR escape sequence parser.
 */
@Immutable
data class AnsiTextSegment(
  val text: String,
  val fgAnsiCode: Int? = null,
  val bgAnsiCode: Int? = null,
  val isBold: Boolean = false,
)

/**
 * Single entry in the terminal session scrollback buffer.
 */
@Immutable
data class TerminalOutputEntry(
  val id: String = UUID.randomUUID().toString(),
  val timestampMs: Long = System.currentTimeMillis(),
  val kind: TerminalLineKind,
  val rawText: String,
  val segments: List<AnsiTextSegment> = TerminalAnsiParser.parse(rawText),
  val workingDirectory: String? = null,
  val backendMode: TerminalBackendMode = TerminalBackendMode.LOCAL_SHELL,
  val exitCode: Int? = null,
) {
  val plainText: String
    get() = segments.joinToString("") { it.text }

  val formattedTime: String
    get() = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(timestampMs))
}

/**
 * Result of executing a command on either [TerminalBackendMode.LOCAL_SHELL] or [TerminalBackendMode.WIRELESS_ADB].
 */
@Immutable
data class TerminalCommandResult(
  val command: String,
  val stdout: String,
  val stderr: String,
  val exitCode: Int,
  val updatedWorkingDirectory: String,
  val durationMs: Long,
  val backendMode: TerminalBackendMode,
)

/**
 * Discovered local mDNS Wireless ADB endpoint (`_adb-tls-connect._tcp` or `_adb-tls-pairing._tcp`).
 */
@Immutable
data class AdbDiscoveredEndpoint(
  val serviceName: String,
  val host: String,
  val port: Int,
  val isPairingService: Boolean,
)

/**
 * Extra hardware key definitions for the tactile Terminal Extra Keys row above the command bar.
 */
enum class TerminalExtraKey(
  val label: String,
  val description: String,
  val insertText: String? = null,
) {
  CTRL_C("CTRL+C", "Interrupt running process (SIGINT)"),
  TAB("TAB", "Autocomplete path or command", "\t"),
  UP("↑", "Previous command in history"),
  DOWN("↓", "Next command in history"),
  CLEAR("CLS", "Clear terminal scrollback"),
  PIPE("|", "Pipe operator", " | "),
  REDIRECT(">", "Output redirect", " > "),
  AMPERSAND("&&", "Chain commands", " && "),
  SLASH("/", "Path separator", "/"),
  DASH("-", "Flag prefix", "-"),
  TILDE("~", "Home directory", "~"),
  DOLLAR("$", "Environment variable prefix", "$"),
}

/**
 * Pure parser for ANSI VT100/xterm escape sequences (`\u001B[...m`, cursor clears, etc.).
 */
object TerminalAnsiParser {

  private val ANSI_SGR_REGEX = Regex("\u001B\\[([0-9;]*)m")
  private val OTHER_ANSI_CONTROL_REGEX = Regex("\u001B\\[[0-9;?]*[A-Za-ln-z]")

  /**
   * Strips all ANSI escape sequences from [input] and returns clean plain text.
   */
  fun stripAnsi(input: String): String {
    if (!input.contains('\u001B')) return input.replace("\r\n", "\n").replace("\r", "\n")
    return input
      .replace("\r\n", "\n")
      .replace("\r", "\n")
      .replace(ANSI_SGR_REGEX, "")
      .replace(OTHER_ANSI_CONTROL_REGEX, "")
  }

  /**
   * Parses SGR color and bold attributes (`\u001B[31m`, `\u001B[1;32m`, `\u001B[0m`) into
   * [AnsiTextSegment] items for rich Compose rendering.
   */
  fun parse(input: String): List<AnsiTextSegment> {
    val cleanedControls = input
      .replace("\r\n", "\n")
      .replace("\r", "\n")
      .replace(OTHER_ANSI_CONTROL_REGEX, "")
    if (!cleanedControls.contains('\u001B')) {
      return listOf(AnsiTextSegment(text = cleanedControls))
    }

    val segments = mutableListOf<AnsiTextSegment>()
    var currentFg: Int? = null
    var currentBg: Int? = null
    var currentBold = false
    var lastIndex = 0

    for (match in ANSI_SGR_REGEX.findAll(cleanedControls)) {
      if (match.range.first > lastIndex) {
        val sub = cleanedControls.substring(lastIndex, match.range.first)
        if (sub.isNotEmpty()) {
          segments.add(
            AnsiTextSegment(
              text = sub,
              fgAnsiCode = currentFg,
              bgAnsiCode = currentBg,
              isBold = currentBold,
            ),
          )
        }
      }
      val codesRaw = match.groupValues[1]
      if (codesRaw.isEmpty()) {
        currentFg = null
        currentBg = null
        currentBold = false
      } else {
        // Empty parameters (e.g. "1;;31") are treated as 0 per ECMA-48.
        val codes = codesRaw.split(';').map { it.toIntOrNull() ?: 0 }
        var i = 0
        while (i < codes.size) {
          val code = codes[i]
          when (code) {
            0 -> {
              currentFg = null
              currentBg = null
              currentBold = false
            }
            1 -> currentBold = true
            22 -> currentBold = false
            in 30..37, in 90..97 -> currentFg = code
            39 -> currentFg = null
            in 40..47, in 100..107 -> currentBg = code
            49 -> currentBg = null
            38, 48 -> {
              // Extended colors: consume their arguments as a unit so they are never
              // misinterpreted as reset/bold/background codes.
              val mode = codes.getOrNull(i + 1)
              val argCount = when (mode) {
                5 -> 2 // 38;5;N
                2 -> 4 // 38;2;R;G;B
                else -> 0
              }
              if (mode == 5) {
                val index = codes.getOrNull(i + 2)
                val mapped = index?.let { mapAnsi256ToBasic(it) }
                if (code == 38) currentFg = mapped else currentBg = mapped?.plus(10)
              }
              i += argCount
            }
          }
          i++
        }
      }
      lastIndex = match.range.last + 1
    }

    if (lastIndex < cleanedControls.length) {
      val tail = cleanedControls.substring(lastIndex)
      if (tail.isNotEmpty()) {
        segments.add(
          AnsiTextSegment(
            text = tail,
            fgAnsiCode = currentFg,
            bgAnsiCode = currentBg,
            isBold = currentBold,
          ),
        )
      }
    }

    return if (segments.isEmpty()) {
      listOf(AnsiTextSegment(text = ""))
    } else {
      segments
    }
  }

  /**
   * Maps the first 16 entries of the xterm 256-color palette onto the basic SGR foreground
   * codes (30–37 / 90–97). Other palette entries return `null` (default color) since the
   * renderer only understands the 16-color palette.
   */
  private fun mapAnsi256ToBasic(index: Int): Int? = when (index) {
    in 0..7 -> 30 + index
    in 8..15 -> 90 + (index - 8)
    else -> null
  }
}

/**
 * Built-in catalog of handy Android terminal commands & one-liners spanning both
 * Option 1 ([TerminalBackendMode.LOCAL_SHELL]) and Option 3 ([TerminalBackendMode.WIRELESS_ADB]).
 */
object TerminalCatalog {

  val BUILT_IN_PRESETS: List<TerminalCommandPreset> = listOf(
    // System & OS
    TerminalCommandPreset(
      id = "sys_uname",
      title = "Kernel & Architecture",
      command = "uname -a",
      description = "Display Linux kernel version, build host, and CPU architecture",
      category = TerminalCommandCategory.SYSTEM_INFO,
    ),
    TerminalCommandPreset(
      id = "sys_id",
      title = "Current User & SELinux Context",
      command = "id",
      description = "Show active UID, GID, supplemental groups, and SELinux security context",
      category = TerminalCommandCategory.SYSTEM_INFO,
    ),
    TerminalCommandPreset(
      id = "sys_props",
      title = "Device & Build Properties",
      command = "getprop | grep -E 'ro.product.model|ro.build.version.release|ro.build.version.sdk|ro.build.fingerprint'",
      description = "Query model name, Android release, API level, and build fingerprint",
      category = TerminalCommandCategory.SYSTEM_INFO,
    ),
    TerminalCommandPreset(
      id = "sys_uptime",
      title = "System Uptime & Load",
      command = "uptime",
      description = "Display time since boot and 1/5/15-minute load averages",
      category = TerminalCommandCategory.SYSTEM_INFO,
    ),
    TerminalCommandPreset(
      id = "sys_cpuinfo",
      title = "CPU Cores & Hardware",
      command = "cat /proc/cpuinfo | head -n 32",
      description = "Read processor core descriptors and hardware features from /proc/cpuinfo",
      category = TerminalCommandCategory.SYSTEM_INFO,
    ),
    TerminalCommandPreset(
      id = "sys_meminfo",
      title = "Memory Breakdown",
      command = "cat /proc/meminfo | head -n 15",
      description = "Inspect total, free, available, cached, and swap RAM from /proc/meminfo",
      category = TerminalCommandCategory.SYSTEM_INFO,
    ),

    // Network
    TerminalCommandPreset(
      id = "net_ip_addr",
      title = "Network Interfaces & IPs",
      command = "ip addr show",
      description = "List all network interfaces (wlan0, lo, rmnet) and assigned IPv4/IPv6 addresses",
      category = TerminalCommandCategory.NETWORK,
    ),
    TerminalCommandPreset(
      id = "net_ip_route",
      title = "Routing Table",
      command = "ip route show",
      description = "Show active IPv4 routing table and default gateway",
      category = TerminalCommandCategory.NETWORK,
    ),
    TerminalCommandPreset(
      id = "net_ping_dns",
      title = "Ping Google DNS (4 packets)",
      command = "ping -c 4 8.8.8.8",
      description = "Test ICMP network latency and packet loss to 8.8.8.8",
      category = TerminalCommandCategory.NETWORK,
    ),
    TerminalCommandPreset(
      id = "net_sockets",
      title = "Active Listening Sockets",
      command = "netstat -tulnp 2>/dev/null || ss -tuln",
      description = "Display active TCP and UDP listening ports",
      category = TerminalCommandCategory.NETWORK,
    ),

    // Storage & Files
    TerminalCommandPreset(
      id = "storage_df",
      title = "Disk Space Usage",
      command = "df -h",
      description = "Show human-readable mounted filesystem capacities and free space",
      category = TerminalCommandCategory.STORAGE_AND_FILES,
    ),
    TerminalCommandPreset(
      id = "storage_mounts",
      title = "Mounted Filesystems",
      command = "mount | grep -E '/data|/storage|/system'",
      description = "List mount options for system, internal data, and shared storage volumes",
      category = TerminalCommandCategory.STORAGE_AND_FILES,
    ),
    TerminalCommandPreset(
      id = "storage_ls_sdcard",
      title = "List Shared Storage (/sdcard)",
      command = "ls -la /sdcard",
      description = "List top-level folders in shared external storage",
      category = TerminalCommandCategory.STORAGE_AND_FILES,
    ),

    // Processes & Performance
    TerminalCommandPreset(
      id = "proc_ps",
      title = "Running Processes",
      command = "ps -A -o PID,USER,%CPU,%MEM,ARGS | head -n 35",
      description = "List running processes with PID, owner, CPU%, memory%, and command name",
      category = TerminalCommandCategory.PROCESSES_AND_PERF,
    ),
    TerminalCommandPreset(
      id = "proc_top_snapshot",
      title = "Top CPU Processes Snapshot",
      command = "top -b -n 1 | head -n 28",
      description = "Capture a single batch snapshot of the highest CPU/memory processes",
      category = TerminalCommandCategory.PROCESSES_AND_PERF,
    ),

    // Packages & Apps (Enhanced with Wireless ADB)
    TerminalCommandPreset(
      id = "pkg_list_third_party",
      title = "List Installed User Apps",
      command = "pm list packages -3",
      description = "List all third-party user-installed application package names",
      category = TerminalCommandCategory.PACKAGES_AND_APPS,
      requiresAdbPrivilege = true,
    ),
    TerminalCommandPreset(
      id = "pkg_toolbox_info",
      title = "Inspect Toolbox Package Info",
      command = "dumpsys package dev.knoir.toolbox | head -n 45",
      description = "Inspect version, permissions, and component flags for Toolbox",
      category = TerminalCommandCategory.PACKAGES_AND_APPS,
      requiresAdbPrivilege = true,
    ),
    TerminalCommandPreset(
      id = "pkg_wm_size",
      title = "Display Resolution & Density",
      command = "wm size && wm density",
      description = "Query physical and override screen resolution and DPI via WindowManager",
      category = TerminalCommandCategory.PACKAGES_AND_APPS,
      requiresAdbPrivilege = true,
    ),

    // Logs & Dumpsys (Option 3 Wireless ADB shines here)
    TerminalCommandPreset(
      id = "log_logcat_recent",
      title = "Recent Logcat (Last 40 Lines)",
      command = "logcat -d -t 40",
      description = "Dump the 40 most recent logcat entries (app-scoped in Local Shell, system-wide in Wireless ADB)",
      category = TerminalCommandCategory.LOGS_AND_DUMPSYS,
    ),
    TerminalCommandPreset(
      id = "log_logcat_errors",
      title = "Recent Error Logs (logcat *:E)",
      command = "logcat -d -t 30 *:E",
      description = "Dump the 30 most recent error-level logcat lines",
      category = TerminalCommandCategory.LOGS_AND_DUMPSYS,
    ),
    TerminalCommandPreset(
      id = "dump_battery",
      title = "Battery Status & Health (dumpsys)",
      command = "dumpsys battery",
      description = "Query detailed battery charge, voltage, temperature, and AC/USB power state",
      category = TerminalCommandCategory.LOGS_AND_DUMPSYS,
      requiresAdbPrivilege = true,
    ),
    TerminalCommandPreset(
      id = "dump_meminfo",
      title = "System RAM & App PSS (dumpsys meminfo)",
      command = "dumpsys meminfo dev.knoir.toolbox | head -n 40",
      description = "Inspect detailed native, Dalvik, and graphics memory allocation",
      category = TerminalCommandCategory.LOGS_AND_DUMPSYS,
      requiresAdbPrivilege = true,
    ),
    TerminalCommandPreset(
      id = "dump_activity_top",
      title = "Foreground Activity Stack",
      command = "dumpsys activity activities | grep -E 'ResumedActivity|mFocusedApp'",
      description = "Show the currently focused foreground Activity and package",
      category = TerminalCommandCategory.LOGS_AND_DUMPSYS,
      requiresAdbPrivilege = true,
    ),
    TerminalCommandPreset(
      id = "dump_thermal",
      title = "Thermal Sensors & Throttling",
      command = "dumpsys thermalservice | head -n 35",
      description = "Inspect device skin/CPU thermal sensors and throttling status",
      category = TerminalCommandCategory.LOGS_AND_DUMPSYS,
      requiresAdbPrivilege = true,
    ),
  )

  fun filterPresets(
    query: String,
    category: TerminalCommandCategory,
    favoriteIds: Set<String>,
    customPresets: List<TerminalCommandPreset> = emptyList(),
  ): List<TerminalCommandPreset> {
    val allPresets = customPresets + BUILT_IN_PRESETS
    val categoryFiltered = when (category) {
      TerminalCommandCategory.ALL -> allPresets
      TerminalCommandCategory.FAVORITES -> allPresets.filter { it.id in favoriteIds }
      TerminalCommandCategory.CUSTOM -> allPresets.filter { it.isCustom }
      else -> allPresets.filter { it.category == category }
    }
    val trimmed = query.trim()
    if (trimmed.isEmpty()) {
      return categoryFiltered.sortedWith(
        compareByDescending<TerminalCommandPreset> { it.id in favoriteIds }
          .thenByDescending { it.isCustom },
      )
    }
    val tokens = trimmed.lowercase(Locale.US).split(Regex("\\s+")).filter { it.isNotEmpty() }
    return categoryFiltered.filter { preset ->
      val haystack = "${preset.title} ${preset.command} ${preset.description} ${preset.category.label}"
        .lowercase(Locale.US)
      tokens.all { haystack.contains(it) }
    }.sortedWith(
      compareByDescending<TerminalCommandPreset> { it.id in favoriteIds }
        .thenByDescending { it.title.lowercase(Locale.US).startsWith(trimmed.lowercase(Locale.US)) }
        .thenByDescending { it.command.lowercase(Locale.US).startsWith(trimmed.lowercase(Locale.US)) },
    )
  }
}

/**
 * Classic Unix & Toolbox hidden easter egg shell commands (`sudo make me a sandwich`, `make me a sandwich`,
 * `cowsay`, `fortune`, `good`, `sl`, `matrix`, `neofetch`, `whoami --really`, `42`).
 */
object TerminalEasterEggs {

  const val MAKE_SANDWICH_DENIED = "What? Make it yourself."
  const val SUDO_MAKE_SANDWICH_GRANTED = "Okay. 🥪"

  const val STEAM_LOCOMOTIVE_ASCII = """
      ====        ________                ___________
  _D _|  |_______/        \__I_I_____===__|_________|
   |(_)---  |   H\________/ |   |        =|___ ___|
   /     |  |   H  |  |     |   |         ||_| |_||
  |      |  |   H  |__--------------------| [___] |
  | ________|___H__/__|_____/[][]~\_______|       |
  |/ |   |-----------I_____I [][] []  D   |=======|__
__/ =| o |=-~~\  /~~\  /~~\  /~~\ ____Y___________|__
 |/-=|___|=    ||    ||    ||    |_____/~\___/
  \_/      \__/  \__/  \__/  \__/      \_/
Choo choo! (You meant 'ls', didn't you?)"""

  fun renderCowsay(message: String): String {
    val clean = message.trim().ifEmpty { "Moo! Hexagons are the bestagons." }
    val borderTop = " " + "_".repeat(clean.length + 2)
    val borderBottom = " " + "-".repeat(clean.length + 2)
    return buildString {
      appendLine(borderTop)
      appendLine("< $clean >")
      appendLine(borderBottom)
      appendLine("        \\   ^__^")
      appendLine("         \\  (oo)\\_______")
      appendLine("            (__)\\       )\\/\\")
      appendLine("                ||----w |")
      append("                ||     ||")
    }
  }

  fun renderNeofetch(
    backendMode: TerminalBackendMode,
    workingDirectory: String,
  ): String {
    val deviceModel = runCatching { "${Build.MANUFACTURER} ${Build.MODEL}".trim() }
      .getOrDefault("Android Device")
      .ifBlank { "Android Device" }
    val sdkInt = runCatching { Build.VERSION.SDK_INT }.getOrDefault(36)
    val arch = runCatching { System.getProperty("os.arch") ?: "aarch64" }.getOrDefault("aarch64")
    return buildString {
      appendLine("\u001B[1;36m   _____           _ _               \u001B[0m  \u001B[1;32mtoolbox@android\u001B[0m")
      appendLine("\u001B[1;36m  |_   _|__   ___ | | |__   _____  __\u001B[0m  ---------------")
      appendLine("\u001B[1;36m    | |/ _ \\ / _ \\| | '_ \\ / _ \\ \\/ /\u001B[0m  \u001B[1mOS\u001B[0m: Android (API $sdkInt) $arch")
      appendLine("\u001B[1;36m    | | (_) | (_) | | |_) | (_) >  < \u001B[0m  \u001B[1mHost\u001B[0m: $deviceModel")
      appendLine("\u001B[1;36m    |_|\\___/ \\___/|_|_.__/ \\___/_/\\_\\\u001B[0m  \u001B[1mShell\u001B[0m: ${backendMode.shortTitle} (${backendMode.promptSymbol})")
      appendLine("                                       \u001B[1mCWD\u001B[0m: $workingDirectory")
      append("                                       \u001B[1mTools\u001B[0m: 36 offline utilities • 100% free forever")
    }
  }

  fun renderMatrixRain(): String = buildString {
    appendLine("\u001B[1;32mWake up, Neo...\u001B[0m")
    appendLine("\u001B[32m01010100 01101111 01101111 01101100 01100010 01101111 01111000\u001B[0m")
    appendLine("\u001B[1;32mThe Matrix has you...\u001B[0m")
    append("\u001B[32mFollow the white rabbit. 🐇\u001B[0m")
  }

  /**
   * Evaluates [rawCommand] against classic hidden shell easter eggs.
   * Returns a [TerminalCommandResult] if matched, or `null` to proceed with normal execution.
   */
  fun tryHandleEasterEggCommand(
    rawCommand: String,
    workingDirectory: String,
    backendMode: TerminalBackendMode,
    random: Random = Random.Default,
  ): TerminalCommandResult? {
    val trimmed = rawCommand.trim()
    if (trimmed.isEmpty()) return null
    val normalizedSpaces = trimmed.replace(Regex("\\s+"), " ")
    val lower = normalizedSpaces.lowercase(Locale.US)

    val output: String = when {
      lower == "make me a sandwich" -> MAKE_SANDWICH_DENIED
      lower == "sudo make me a sandwich" -> SUDO_MAKE_SANDWICH_GRANTED
      lower == "sl" || lower.startsWith("sl -") -> STEAM_LOCOMOTIVE_ASCII
      lower == "fortune" || lower == "good" -> pickNextGoodMessage(random = random)
      lower == "cowsay" || lower.startsWith("cowsay ") -> {
        val arg = trimmed.removePrefix(trimmed.take(6)).trim()
          .removeSurrounding("\"")
          .removeSurrounding("'")
          .ifEmpty { pickNextGoodMessage(random = random) }
        renderCowsay(arg)
      }
      lower == "matrix" || lower == "cmatrix" -> renderMatrixRain()
      lower == "neofetch" || lower == "screenfetch" -> renderNeofetch(backendMode, workingDirectory)
      lower == "42" -> "42: The answer to life, the universe, and everything."
      lower == "flux" || lower == "88mph" -> "⚡ Flux Capacitor: 1.21 Gigawatts confirmed @ 88.0 mph. Temporal displacement ready."
      else -> return null
    }

    return TerminalCommandResult(
      command = trimmed,
      stdout = output,
      stderr = "",
      exitCode = 0,
      updatedWorkingDirectory = workingDirectory,
      durationMs = 1L,
      backendMode = backendMode,
    )
  }
}

/**
 * Persistence repository for Terminal tool preferences, command history, favorites, custom commands,
 * and Wireless ADB endpoint settings.
 */
class TerminalPreferencesRepository(
  private val context: Context? = null,
) {
  private val prefs = context?.getSharedPreferences(TERMINAL_PREFERENCES_NAME, Context.MODE_PRIVATE)

  private var inMemoryBackend = TerminalBackendMode.LOCAL_SHELL
  private var inMemoryFavorites = mutableSetOf<String>()
  private var inMemoryCustomCommands = mutableListOf<TerminalCommandPreset>()
  private var inMemoryCommandHistory = mutableListOf<String>()
  private var inMemoryAdbHost = DEFAULT_TERMINAL_ADB_HOST
  private var inMemoryAdbConnectPort = DEFAULT_TERMINAL_ADB_PORT
  private var inMemoryAdbPairPort = DEFAULT_TERMINAL_PAIR_PORT
  private var inMemoryAdbPaired = false
  private var inMemoryFontSizeSp = DEFAULT_TERMINAL_FONT_SIZE_SP

  fun loadBackendMode(): TerminalBackendMode {
    val raw = prefs?.getString(PREF_KEY_TERMINAL_BACKEND, null)
    if (!raw.isNullOrBlank()) {
      TerminalBackendMode.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }?.let {
        inMemoryBackend = it
        return it
      }
    }
    return inMemoryBackend
  }

  fun saveBackendMode(mode: TerminalBackendMode) {
    inMemoryBackend = mode
    prefs?.edit()?.putString(PREF_KEY_TERMINAL_BACKEND, mode.name)?.apply()
  }

  fun loadFavoriteCommandIds(): Set<String> {
    val saved = prefs?.getStringSet(PREF_KEY_TERMINAL_FAVORITE_COMMANDS, null)
    if (saved != null) {
      inMemoryFavorites = saved.toMutableSet()
    }
    return inMemoryFavorites.toSet()
  }

  fun toggleFavoriteCommand(id: String): Set<String> {
    val current = loadFavoriteCommandIds().toMutableSet()
    if (!current.add(id)) {
      current.remove(id)
    }
    inMemoryFavorites = current
    prefs?.edit()?.putStringSet(PREF_KEY_TERMINAL_FAVORITE_COMMANDS, current)?.apply()
    return current.toSet()
  }

  fun loadCustomCommands(): List<TerminalCommandPreset> {
    val raw = prefs?.getString(PREF_KEY_TERMINAL_CUSTOM_COMMANDS, null)
    if (!raw.isNullOrBlank()) {
      try {
        val arr = JSONArray(raw)
        val list = mutableListOf<TerminalCommandPreset>()
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          TerminalCommandPreset.fromJson(obj)?.let { list.add(it) }
        }
        inMemoryCustomCommands = list
      } catch (_: Throwable) {}
    }
    return inMemoryCustomCommands.toList()
  }

  fun saveCustomCommand(preset: TerminalCommandPreset): List<TerminalCommandPreset> {
    val current = loadCustomCommands().toMutableList()
    val existingIndex = current.indexOfFirst { it.id == preset.id }
    if (existingIndex >= 0) {
      current[existingIndex] = preset
    } else {
      current.add(0, preset)
    }
    persistCustomCommands(current)
    return current.toList()
  }

  fun deleteCustomCommand(id: String): List<TerminalCommandPreset> {
    val current = loadCustomCommands().filterNot { it.id == id }
    persistCustomCommands(current)
    return current
  }

  private fun persistCustomCommands(list: List<TerminalCommandPreset>) {
    inMemoryCustomCommands = list.toMutableList()
    val arr = JSONArray()
    list.forEach { arr.put(it.toJson()) }
    prefs?.edit()?.putString(PREF_KEY_TERMINAL_CUSTOM_COMMANDS, arr.toString())?.apply()
  }

  fun loadCommandHistory(): List<String> {
    val raw = prefs?.getString(PREF_KEY_TERMINAL_COMMAND_HISTORY, null)
    if (!raw.isNullOrBlank()) {
      try {
        val arr = JSONArray(raw)
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
          val cmd = arr.optString(i, "").trim()
          if (cmd.isNotEmpty()) list.add(cmd)
        }
        inMemoryCommandHistory = list
      } catch (_: Throwable) {}
    }
    return inMemoryCommandHistory.toList()
  }

  fun recordCommandInHistory(command: String): List<String> {
    val trimmed = command.trim()
    if (trimmed.isEmpty()) return loadCommandHistory()
    val current = loadCommandHistory().toMutableList()
    current.remove(trimmed)
    current.add(trimmed)
    val capped = current.takeLast(MAX_TERMINAL_HISTORY_SIZE)
    inMemoryCommandHistory = capped.toMutableList()
    val arr = JSONArray()
    capped.forEach { arr.put(it) }
    prefs?.edit()?.putString(PREF_KEY_TERMINAL_COMMAND_HISTORY, arr.toString())?.apply()
    return capped
  }

  fun clearCommandHistory() {
    inMemoryCommandHistory.clear()
    prefs?.edit()?.remove(PREF_KEY_TERMINAL_COMMAND_HISTORY)?.apply()
  }

  fun loadAdbHost(): String =
    prefs?.getString(PREF_KEY_TERMINAL_ADB_HOST, inMemoryAdbHost)?.ifBlank { DEFAULT_TERMINAL_ADB_HOST }
      ?: inMemoryAdbHost

  fun loadAdbConnectPort(): Int =
    (prefs?.getInt(PREF_KEY_TERMINAL_ADB_CONNECT_PORT, inMemoryAdbConnectPort) ?: inMemoryAdbConnectPort)
      .coerceIn(1, 65535)

  fun loadAdbPairPort(): Int =
    (prefs?.getInt(PREF_KEY_TERMINAL_ADB_PAIR_PORT, inMemoryAdbPairPort) ?: inMemoryAdbPairPort)
      .coerceIn(1, 65535)

  fun loadAdbPaired(): Boolean =
    prefs?.getBoolean(PREF_KEY_TERMINAL_ADB_PAIRED, inMemoryAdbPaired) ?: inMemoryAdbPaired

  fun saveAdbConfig(
    host: String = loadAdbHost(),
    connectPort: Int = loadAdbConnectPort(),
    pairPort: Int = loadAdbPairPort(),
    isPaired: Boolean = loadAdbPaired(),
  ) {
    inMemoryAdbHost = host.trim().ifEmpty { DEFAULT_TERMINAL_ADB_HOST }
    inMemoryAdbConnectPort = connectPort.coerceIn(1, 65535)
    inMemoryAdbPairPort = pairPort.coerceIn(1, 65535)
    inMemoryAdbPaired = isPaired
    prefs?.edit()
      ?.putString(PREF_KEY_TERMINAL_ADB_HOST, inMemoryAdbHost)
      ?.putInt(PREF_KEY_TERMINAL_ADB_CONNECT_PORT, inMemoryAdbConnectPort)
      ?.putInt(PREF_KEY_TERMINAL_ADB_PAIR_PORT, inMemoryAdbPairPort)
      ?.putBoolean(PREF_KEY_TERMINAL_ADB_PAIRED, inMemoryAdbPaired)
      ?.apply()
  }

  fun loadFontSizeSp(): Float =
    (prefs?.getFloat(PREF_KEY_TERMINAL_FONT_SIZE_SP, inMemoryFontSizeSp) ?: inMemoryFontSizeSp)
      .coerceIn(MIN_TERMINAL_FONT_SIZE_SP, MAX_TERMINAL_FONT_SIZE_SP)

  fun saveFontSizeSp(sizeSp: Float): Float {
    val coerced = sizeSp.coerceIn(MIN_TERMINAL_FONT_SIZE_SP, MAX_TERMINAL_FONT_SIZE_SP)
    inMemoryFontSizeSp = coerced
    prefs?.edit()?.putFloat(PREF_KEY_TERMINAL_FONT_SIZE_SP, coerced)?.apply()
    return coerced
  }
}

/**
 * Parses an input host string that may optionally contain an inline `:port` suffix
 * (e.g. `"192.168.1.42:37891"` copied directly from Android's Wireless Debugging screen).
 */
internal fun parseHostPortInput(rawHost: String, fallbackPort: Int): Pair<String, Int> {
  val trimmed = rawHost.trim()
  if (trimmed.isEmpty()) return DEFAULT_TERMINAL_ADB_HOST to fallbackPort
  val firstColon = trimmed.indexOf(':')
  val lastColon = trimmed.lastIndexOf(':')
  if (firstColon > 0 && firstColon == lastColon) {
    val hostPart = trimmed.substring(0, firstColon).trim()
    val portPart = trimmed.substring(firstColon + 1).trim().toIntOrNull()
    if (hostPart.isNotEmpty() && portPart != null && portPart in 1..65535) {
      return hostPart to portPart
    }
  }
  return trimmed to fallbackPort
}

/**
 * Pure-Kotlin Wireless ADB client implementing Android 11+ Wireless Debugging pairing
 * (TLS 1.3 + SPAKE2 over Ed25519 via [AdbPairingClient]), `STLS`/legacy `AUTH` connections, and
 * `shell,v2` command execution via [AdbTransport] — with zero native binaries.
 */
class WirelessAdbClient internal constructor(
  private val context: Context? = null,
  private val repository: TerminalPreferencesRepository,
  private val fallbackHostProvider: () -> String? = { null },
  internal val pairingExecutor: ((host: String, pairPort: Int, code: String, timeoutMs: Int) -> String)? = null,
  internal val transportConnector: ((host: String, port: Int, timeoutMs: Int) -> AdbTransport)? = null,
) {
  constructor(
    context: Context? = null,
    repository: TerminalPreferencesRepository,
    fallbackHostProvider: () -> String? = { null },
  ) : this(
    context = context,
    repository = repository,
    fallbackHostProvider = fallbackHostProvider,
    pairingExecutor = null,
    transportConnector = null,
  )

  companion object {
    private const val PAIR_TIMEOUT_MS = 15_000
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val VERIFY_TIMEOUT_MS = 10_000L
    private const val COMMAND_TIMEOUT_MS = 30_000L
    private const val PWD_SENTINEL = "__TOOLBOX_PWD_MARKER__"
    private const val EXIT_SENTINEL = "__TOOLBOX_EXIT_MARKER__"

    private fun isTransportUnreachableError(error: Throwable): Boolean {
      if (error is ConnectException ||
        error is SocketTimeoutException ||
        error is NoRouteToHostException ||
        error is UnknownHostException
      ) {
        return true
      }
      val lower = error.message.orEmpty().lowercase(Locale.US)
      return lower.contains("connection refused") ||
        lower.contains("unable to connect") ||
        lower.contains("cannot connect") ||
        lower.contains("failed to connect") ||
        lower.contains("timed out") ||
        lower.contains("no route to host") ||
        lower.contains("network is unreachable") ||
        lower.contains("econnrefused")
    }
  }

  private val transportMutex = Mutex()
  private val keyManager: AdbKeyManager by lazy {
    AdbKeyManager(AdbKeyManager.defaultKeyDirectory(context))
  }

  @Volatile
  private var activeTransport: AdbTransport? = null

  @Volatile
  private var lastConnectedSerial: String? = null

  fun connectedEndpoint(): String? {
    val t = activeTransport
    return if (t != null && t.isOpen) "${t.host}:${t.port}" else null
  }

  /**
   * Pairs with Android 11+ Wireless Debugging on `[host]:[pairPort]` using TLS 1.3 + SPAKE2
   * and the user's 6-digit pairing code.
   */
  suspend fun pairWithCode(
    host: String,
    pairPort: Int,
    pairingCode: String,
  ): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      val (cleanHost, effectivePairPort) = parseHostPortInput(host, pairPort)
      val sanitizedCode = pairingCode.trim().replace(" ", "").replace("-", "")
      require(sanitizedCode.length in 6..16) { "Enter the 6-digit Wireless Debugging pairing code" }
      require(effectivePairPort in 1..65535) { "Enter a valid Wireless Debugging pairing port (1–65535)" }

      val candidates = candidateHosts(cleanHost)
      var lastError: Throwable? = null
      for (candidate in candidates) {
        try {
          val msg = pairingExecutor?.invoke(candidate, effectivePairPort, sanitizedCode, PAIR_TIMEOUT_MS)
            ?: AdbPairingClient(keyManager).pair(candidate, effectivePairPort, sanitizedCode, PAIR_TIMEOUT_MS)
          repository.saveAdbConfig(
            host = candidate,
            pairPort = effectivePairPort,
            isPaired = true,
          )
          return@runCatching msg.ifBlank { "Successfully paired with $candidate:$effectivePairPort" }
        } catch (t: Throwable) {
          lastError = t
          if (!isTransportUnreachableError(t)) {
            throw t
          }
        }
      }
      throw lastError ?: IOException("Unable to pair with $cleanHost:$effectivePairPort")
    }
  }

  /**
   * Connects to `[host]:[port]` over ADB (`STLS` TLS 1.3 or legacy `AUTH`) and verifies shell
   * access via `id`.
   */
  suspend fun testConnection(
    host: String,
    port: Int,
  ): Result<String> = withContext(Dispatchers.IO) {
    transportMutex.withLock {
      runCatching {
        val (resolvedHost, resolvedPort) = parseHostPortInput(host, port)
        val transport = ensureConnectedLocked(resolvedHost, resolvedPort, forceReconnect = true)
        val idRes = transport.executeShell("id", VERIFY_TIMEOUT_MS)
        if (idRes.timedOut) {
          closeTransportLocked()
          throw IOException("Timed out verifying ADB shell on ${transport.host}:${transport.port}")
        }
        val combined = listOf(idRes.stdout.trim(), idRes.stderr.trim())
          .filter { it.isNotEmpty() }
          .joinToString("\n")
        val lower = combined.lowercase(Locale.US)
        if ((idRes.exitCode != null && idRes.exitCode != 0) || lower.contains("unauthorized") || lower.contains("offline")) {
          closeTransportLocked()
          val hint = if (lower.contains("unauthorized")) {
            "Device ${transport.host}:${transport.port} is unauthorized. Pair first under '2. Pair Code' or accept the debugging prompt."
          } else {
            combined.ifBlank { "ADB shell verification failed on ${transport.host}:${transport.port}" }
          }
          throw IllegalStateException(hint)
        }
        idRes.stdout.trim().ifEmpty { "uid=2000(shell)" }
      }
    }
  }

  /**
   * Runs [command] inside `adbd` over an ADB shell stream starting in [workingDirectory],
   * capturing stdout, stderr, exit code, and updated working directory.
   */
  suspend fun executeCommand(
    host: String,
    port: Int,
    command: String,
    workingDirectory: String,
    timeoutMs: Long = COMMAND_TIMEOUT_MS,
  ): Result<TerminalCommandResult> = withContext(Dispatchers.IO) {
    val startMs = System.currentTimeMillis()
    transportMutex.withLock {
      runCatching {
        val (resolvedHost, resolvedPort) = parseHostPortInput(host, port)
        val wrapped = buildString {
          append("cd ")
          append(shellEscapeSingleQuoted(workingDirectory))
          append(" 2>/dev/null || cd /; ")
          append(command)
          append("\n__tb_ec=$?; printf '\\n")
          append(EXIT_SENTINEL)
          append("%s\\n' \"\$__tb_ec\"; printf '")
          append(PWD_SENTINEL)
          append("%s\\n' \"\$(pwd)\"")
        }

        val execRes = try {
          val transport = ensureConnectedLocked(resolvedHost, resolvedPort, forceReconnect = false)
          transport.executeShell(wrapped, timeoutMs)
        } catch (firstErr: IOException) {
          // Transparently reconnect once if the persistent socket was dropped by adbd
          closeTransportLocked()
          val transport = ensureConnectedLocked(resolvedHost, resolvedPort, forceReconnect = true)
          transport.executeShell(wrapped, timeoutMs)
        }

        if (execRes.timedOut) {
          closeTransportLocked()
          val parsed = parseWrappedShellOutput(
            command = command,
            rawStdout = execRes.stdout,
            rawStderr = execRes.stderr,
            fallbackWorkingDir = workingDirectory,
            durationMs = System.currentTimeMillis() - startMs,
            backendMode = TerminalBackendMode.WIRELESS_ADB,
          )
          val timeoutMsg = "Command timed out after ${timeoutMs / 1000.0}s and was terminated."
          return@runCatching parsed.copy(
            stderr = if (parsed.stderr.isEmpty()) timeoutMsg else "${parsed.stderr}\n$timeoutMsg",
            exitCode = TerminalController.TIMEOUT_EXIT_CODE,
            updatedWorkingDirectory = workingDirectory,
          )
        }

        parseWrappedShellOutput(
          command = command,
          rawStdout = execRes.stdout,
          rawStderr = execRes.stderr,
          fallbackWorkingDir = workingDirectory,
          durationMs = System.currentTimeMillis() - startMs,
          backendMode = TerminalBackendMode.WIRELESS_ADB,
        )
      }
    }
  }

  /**
   * Interrupts any in-flight ADB shell command by closing the active socket immediately.
   */
  fun cancelActiveCommand() {
    activeTransport?.close()
    activeTransport = null
  }

  /**
   * Disconnects the active Wireless ADB session.
   */
  suspend fun disconnect(host: String, port: Int): Unit = withContext(Dispatchers.IO) {
    transportMutex.withLock {
      closeTransportLocked()
      lastConnectedSerial = null
    }
  }

  private fun candidateHosts(host: String): List<String> = buildList {
    add(host)
    if (host != DEFAULT_TERMINAL_ADB_HOST) {
      add(DEFAULT_TERMINAL_ADB_HOST)
    }
    val discoveredHost = fallbackHostProvider()?.trim()
    if (!discoveredHost.isNullOrEmpty() && discoveredHost !in this) {
      add(discoveredHost)
    }
  }

  private fun ensureConnectedLocked(
    host: String,
    port: Int,
    forceReconnect: Boolean,
  ): AdbTransport {
    val existing = activeTransport
    if (!forceReconnect && existing != null && existing.isOpen && existing.port == port) {
      return existing
    }
    closeTransportLocked()

    val candidates = candidateHosts(host)
    var lastError: Throwable? = null
    for (candidate in candidates) {
      try {
        val transport = transportConnector?.invoke(candidate, port, CONNECT_TIMEOUT_MS)
          ?: AdbTransport.connect(candidate, port, keyManager, CONNECT_TIMEOUT_MS)
        activeTransport = transport
        lastConnectedSerial = "$candidate:$port"
        return transport
      } catch (t: Throwable) {
        lastError = t
        if (!isTransportUnreachableError(t)) {
          throw t
        }
      }
    }
    throw lastError ?: IOException("Unable to connect to $host:$port")
  }

  private fun closeTransportLocked() {
    activeTransport?.close()
    activeTransport = null
  }
}

internal fun shellEscapeSingleQuoted(value: String): String {
  return "'" + value.replace("'", "'\\''") + "'"
}

internal fun parseWrappedShellOutput(
  command: String,
  rawStdout: String,
  rawStderr: String,
  fallbackWorkingDir: String,
  durationMs: Long,
  backendMode: TerminalBackendMode,
): TerminalCommandResult {
  var updatedDir = fallbackWorkingDir
  var exitCode = 0
  val cleanLines = mutableListOf<String>()

  for (line in rawStdout.replace("\r\n", "\n").lines()) {
    when {
      line.startsWith("__TOOLBOX_PWD_MARKER__") -> {
        val candidate = line.removePrefix("__TOOLBOX_PWD_MARKER__").trim()
        if (candidate.startsWith("/")) {
          updatedDir = candidate
        }
      }
      line.startsWith("__TOOLBOX_EXIT_MARKER__") -> {
        val codeStr = line.removePrefix("__TOOLBOX_EXIT_MARKER__").trim()
        exitCode = codeStr.toIntOrNull() ?: 0
      }
      else -> cleanLines.add(line)
    }
  }

  // Trim trailing synthetic blank line injected before sentinel markers
  while (cleanLines.isNotEmpty() && cleanLines.last().isEmpty()) {
    cleanLines.removeAt(cleanLines.lastIndex)
  }

  return TerminalCommandResult(
    command = command,
    stdout = cleanLines.joinToString("\n"),
    stderr = rawStderr.trimEnd(),
    exitCode = exitCode,
    updatedWorkingDirectory = updatedDir,
    durationMs = durationMs,
    backendMode = backendMode,
  )
}

/**
 * Interactive session controller managing Option 1 ([TerminalBackendMode.LOCAL_SHELL]) and
 * Option 3 ([TerminalBackendMode.WIRELESS_ADB]), working directory tracking, environment variables,
 * mDNS discovery of Wireless Debugging ports, scrollback buffer, and process cancellation.
 */
class TerminalController(
  private val context: Context? = null,
  val repository: TerminalPreferencesRepository = TerminalPreferencesRepository(context),
  /** Maximum wall-clock time a single local shell command may run before being killed (exit 124). */
  private val localCommandTimeoutMs: Long = DEFAULT_LOCAL_COMMAND_TIMEOUT_MS,
  private val wirelessAdbClientOverride: WirelessAdbClient? = null,
) {
  companion object {
    const val DEFAULT_LOCAL_COMMAND_TIMEOUT_MS: Long = 30_000L
    const val TIMEOUT_EXIT_CODE: Int = 124
    private val SHELL_OPERATOR_TOKENS = listOf("&&", "||", ";", "|", "\n", "`", "$(", "&", "<", ">")
    private val ENV_VAR_REFERENCE_REGEX = Regex("""\$\{([A-Za-z_][A-Za-z0-9_]*)\}|\$([A-Za-z_][A-Za-z0-9_]*)""")
    private val ENV_KEY_REGEX = Regex("[A-Za-z_][A-Za-z0-9_]*")
    private val ENV_ASSIGNMENT_REGEX = Regex("[A-Za-z_][A-Za-z0-9_]*=.*")
    private val COMMAND_PREFIX_BUILTINS = setOf("command", "exec", "time", "builtin", "type", "which", "nohup", "!")

    /** True when [command] contains shell control/redirection operators and must be run by the shell. */
    internal fun containsShellOperators(command: String): Boolean =
      SHELL_OPERATOR_TOKENS.any { command.contains(it) }

    /**
     * Returns true when [command] invokes `adb` in command position (including through prefix
     * builtins such as `which adb`, `type adb`, `command -v adb`, after env assignments, after
     * shell separators like `&&`/`|`/`;`, or inside `$(adb ...)` / `` `adb ...` ``), while
     * returning false when `adb` only appears as a literal argument (e.g. `echo adb`, `grep adb`).
     */
    internal fun invokesAdbCommand(command: String): Boolean {
      var i = 0
      val len = command.length
      var expectCommand = true
      var inPrefix = false
      var inDoubleQuotes = false

      while (i < len) {
        val c = command[i]
        if (expectCommand) {
          when {
            c == ' ' || c == '\t' || c == '\r' -> {
              i++
              continue
            }
            c == '\n' || c == ';' || c == '|' || c == '&' || c == '(' || c == ')' || c == '{' || c == '}' -> {
              inPrefix = false
              i++
              continue
            }
            c == '#' && !inDoubleQuotes -> {
              while (i < len && command[i] != '\n') i++
              inPrefix = false
              continue
            }
          }

          val token = StringBuilder()
          var hitSubshell = false
          var tokenInSingle = false
          var tokenInDouble = false
          while (i < len) {
            val ch = command[i]
            when {
              tokenInSingle -> {
                if (ch == '\'') {
                  tokenInSingle = false
                } else {
                  token.append(ch)
                }
                i++
              }
              tokenInDouble -> {
                if (ch == '\\' && i + 1 < len) {
                  token.append(command[i + 1])
                  i += 2
                } else if (ch == '"') {
                  tokenInDouble = false
                  i++
                } else if (ch == '$' && i + 1 < len && command[i + 1] == '(') {
                  inDoubleQuotes = true
                  hitSubshell = true
                  i += 2
                  break
                } else if (ch == '`') {
                  inDoubleQuotes = true
                  hitSubshell = true
                  i++
                  break
                } else {
                  token.append(ch)
                  i++
                }
              }
              ch == '\\' && i + 1 < len -> {
                token.append(command[i + 1])
                i += 2
              }
              ch == '\'' -> {
                tokenInSingle = true
                i++
              }
              ch == '"' -> {
                tokenInDouble = true
                i++
              }
              ch == '$' && i + 1 < len && command[i + 1] == '(' -> {
                hitSubshell = true
                i += 2
                break
              }
              ch == '`' -> {
                hitSubshell = true
                i++
                break
              }
              ch == ' ' || ch == '\t' || ch == '\r' || ch == '\n' ||
                ch == ';' || ch == '|' || ch == '&' || ch == '(' || ch == ')' || ch == '{' || ch == '}' -> {
                break
              }
              else -> {
                token.append(ch)
                i++
              }
            }
          }

          val word = token.toString()
          if (word == "adb") return true
          if (hitSubshell) {
            expectCommand = true
            inPrefix = false
          } else if (word.isNotEmpty() && ENV_ASSIGNMENT_REGEX.matches(word)) {
            expectCommand = true
          } else if (word in COMMAND_PREFIX_BUILTINS) {
            expectCommand = true
            inPrefix = true
          } else if (inPrefix && word.startsWith("-")) {
            expectCommand = true
          } else if (word.isNotEmpty()) {
            expectCommand = false
            inPrefix = false
          }
        } else {
          when {
            inDoubleQuotes -> {
              if (c == '\\' && i + 1 < len) {
                i += 2
              } else if (c == '"') {
                inDoubleQuotes = false
                i++
              } else if (c == '$' && i + 1 < len && command[i + 1] == '(') {
                expectCommand = true
                inPrefix = false
                i += 2
              } else if (c == '`') {
                expectCommand = true
                inPrefix = false
                i++
              } else {
                i++
              }
            }
            c == '\'' -> {
              i++
              while (i < len && command[i] != '\'') i++
              if (i < len) i++
            }
            c == '"' -> {
              inDoubleQuotes = true
              i++
            }
            c == '\\' && i + 1 < len -> {
              i += 2
            }
            c == '#' && (i == 0 || command[i - 1].isWhitespace()) -> {
              while (i < len && command[i] != '\n') i++
            }
            c == '$' && i + 1 < len && command[i + 1] == '(' -> {
              expectCommand = true
              inPrefix = false
              i += 2
            }
            c == '`' || c == ';' || c == '|' || c == '&' || c == '\n' ||
              c == '(' || c == ')' || c == '{' || c == '}' -> {
              expectCommand = true
              inPrefix = false
              i++
            }
            else -> i++
          }
        }
      }
      return false
    }

    /** Expands `$VAR` / `${VAR}` references in [value] against [env] (unknown vars → empty). */
    internal fun expandEnvReferences(value: String, env: Map<String, String>): String =
      ENV_VAR_REFERENCE_REGEX.replace(value) { match ->
        val name = match.groupValues[1].ifEmpty { match.groupValues[2] }
        env[name].orEmpty()
      }
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val executionMutex = Mutex()
  private val nsdResolveMutex = Mutex()
  private val wirelessAdbClient = wirelessAdbClientOverride ?: WirelessAdbClient(
    context = context,
    repository = repository,
    fallbackHostProvider = {
      _discoveredEndpoints.value.firstOrNull { it.host != DEFAULT_TERMINAL_ADB_HOST }?.host
    },
  )

  @Volatile
  private var isNotificationPairingSessionActive: Boolean = false

  @Volatile
  private var activeProcess: Process? = null

  /** Most recently started local shell process (exposed for tests verifying timeout kills). */
  @Volatile
  internal var lastLocalProcess: Process? = null
    private set
  private var activeCommandJob: Job? = null
  private var nsdConnectDiscoveryListener: NsdManager.DiscoveryListener? = null
  private var nsdPairingDiscoveryListener: NsdManager.DiscoveryListener? = null

  private val defaultHomeDirectory: String = run {
    val externalRoot = runCatching {
      val storageAllowed = dev.knoir.toolbox.ui.main.NavigationPreferencesBridge.isPermissionGranted(
        dev.knoir.toolbox.ui.main.AppPermission.STORAGE,
      )
      if (storageAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()) {
        Environment.getExternalStorageDirectory()?.absolutePath
      } else {
        null
      }
    }.getOrNull()
    externalRoot
      ?: context?.filesDir?.absolutePath
      ?: System.getProperty("user.dir")
      ?: "/"
  }

  private val _backendMode = MutableStateFlow(repository.loadBackendMode())
  val backendMode: StateFlow<TerminalBackendMode> = _backendMode.asStateFlow()

  private val _workingDirectory = MutableStateFlow(defaultHomeDirectory)
  val workingDirectory: StateFlow<String> = _workingDirectory.asStateFlow()

  private val _isRunning = MutableStateFlow(false)
  val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

  private val _activeCommandText = MutableStateFlow<String?>(null)
  val activeCommandText: StateFlow<String?> = _activeCommandText.asStateFlow()

  private val _adbConnectionState = MutableStateFlow(AdbConnectionState.DISCONNECTED)
  val adbConnectionState: StateFlow<AdbConnectionState> = _adbConnectionState.asStateFlow()

  private val _adbStatusMessage = MutableStateFlow("Connect to local Wireless Debugging (uid=2000)")
  val adbStatusMessage: StateFlow<String> = _adbStatusMessage.asStateFlow()

  private val _adbHost = MutableStateFlow(repository.loadAdbHost())
  val adbHost: StateFlow<String> = _adbHost.asStateFlow()

  private val _adbConnectPort = MutableStateFlow(repository.loadAdbConnectPort())
  val adbConnectPort: StateFlow<Int> = _adbConnectPort.asStateFlow()

  private val _adbPairPort = MutableStateFlow(repository.loadAdbPairPort())
  val adbPairPort: StateFlow<Int> = _adbPairPort.asStateFlow()

  private val _discoveredEndpoints = MutableStateFlow<List<AdbDiscoveredEndpoint>>(emptyList())
  val discoveredEndpoints: StateFlow<List<AdbDiscoveredEndpoint>> = _discoveredEndpoints.asStateFlow()

  private val _favoriteCommandIds = MutableStateFlow(repository.loadFavoriteCommandIds())
  val favoriteCommandIds: StateFlow<Set<String>> = _favoriteCommandIds.asStateFlow()

  private val _customCommands = MutableStateFlow(repository.loadCustomCommands())
  val customCommands: StateFlow<List<TerminalCommandPreset>> = _customCommands.asStateFlow()

  private val _commandHistory = MutableStateFlow(repository.loadCommandHistory())
  val commandHistory: StateFlow<List<String>> = _commandHistory.asStateFlow()

  private val _fontSizeSp = MutableStateFlow(repository.loadFontSizeSp())
  val fontSizeSp: StateFlow<Float> = _fontSizeSp.asStateFlow()

  private val _customEnvVars = MutableStateFlow<Map<String, String>>(emptyMap())
  val customEnvVars: StateFlow<Map<String, String>> = _customEnvVars.asStateFlow()

  private val _outputEntries = MutableStateFlow<List<TerminalOutputEntry>>(
    listOf(createWelcomeBannerEntry(_backendMode.value, defaultHomeDirectory)),
  )
  val outputEntries: StateFlow<List<TerminalOutputEntry>> = _outputEntries.asStateFlow()

  private fun createWelcomeBannerEntry(
    mode: TerminalBackendMode,
    cwd: String,
  ): TerminalOutputEntry {
    val deviceModel = runCatching { "${Build.MANUFACTURER} ${Build.MODEL}".trim() }
      .getOrDefault("Android Device")
      .ifBlank { "Android Device" }
    val sdkInt = runCatching { Build.VERSION.SDK_INT }.getOrDefault(36)
    val modeBanner = when (mode) {
      TerminalBackendMode.LOCAL_SHELL ->
        "\u001B[1;32mToolbox Terminal\u001B[0m • \u001B[1;36mLocal Shell (/system/bin/sh)\u001B[0m\n" +
          "Device: $deviceModel (API $sdkInt) • Dir: $cwd\n" +
          "Type \u001B[1mhelp\u001B[0m for built-in commands or switch to \u001B[1;33mWireless ADB\u001B[0m for UID 2000 privileges."
      TerminalBackendMode.WIRELESS_ADB ->
        "\u001B[1;33mToolbox Terminal\u001B[0m • \u001B[1;35mWireless ADB Loopback (UID 2000 shell)\u001B[0m\n" +
          "Target: ${_adbHost.value}:${_adbConnectPort.value} • Status: ${_adbConnectionState.value.label}\n" +
          "Supports privileged commands: dumpsys, logcat, pm, wm, cmd, settings, appops."
    }
    return TerminalOutputEntry(
      kind = TerminalLineKind.BANNER,
      rawText = modeBanner,
      workingDirectory = cwd,
      backendMode = mode,
    )
  }

  /**
   * Switches between Option 1 ([TerminalBackendMode.LOCAL_SHELL]) and Option 3 ([TerminalBackendMode.WIRELESS_ADB]).
   */
  fun selectBackendMode(mode: TerminalBackendMode) {
    if (_backendMode.value == mode) return
    _backendMode.value = mode
    repository.saveBackendMode(mode)
    appendOutput(
      TerminalOutputEntry(
        kind = TerminalLineKind.STATUS,
        rawText = when (mode) {
          TerminalBackendMode.LOCAL_SHELL ->
            "\u001B[1;32mSwitched to Local Shell (/system/bin/sh)\u001B[0m — zero-setup local sandbox shell."
          TerminalBackendMode.WIRELESS_ADB ->
            "\u001B[1;33mSwitched to Wireless ADB (UID 2000 shell)\u001B[0m — connect to local Wireless Debugging for elevated privileges."
        },
        workingDirectory = _workingDirectory.value,
        backendMode = mode,
      ),
    )
  }

  fun setFontSizeSp(sizeSp: Float) {
    _fontSizeSp.value = repository.saveFontSizeSp(sizeSp)
  }

  fun toggleFavoriteCommand(id: String) {
    _favoriteCommandIds.value = repository.toggleFavoriteCommand(id)
  }

  fun saveCustomCommand(
    title: String,
    command: String,
    description: String,
    requiresAdbPrivilege: Boolean = false,
    existingId: String? = null,
  ) {
    val preset = TerminalCommandPreset(
      id = existingId ?: "custom_${UUID.randomUUID()}",
      title = title.trim(),
      command = command.trim(),
      description = description.trim().ifEmpty { command.trim() },
      category = TerminalCommandCategory.CUSTOM,
      requiresAdbPrivilege = requiresAdbPrivilege,
      isCustom = true,
    )
    _customCommands.value = repository.saveCustomCommand(preset)
  }

  fun deleteCustomCommand(id: String) {
    _customCommands.value = repository.deleteCustomCommand(id)
  }

  fun clearScrollback() {
    _outputEntries.value = listOf(
      createWelcomeBannerEntry(_backendMode.value, _workingDirectory.value),
    )
  }

  fun updateAdbEndpoint(host: String, connectPort: Int, pairPort: Int = _adbPairPort.value) {
    val (parsedHost, _) = parseHostPortInput(host, connectPort)
    val cleanHost = parsedHost.trim().ifEmpty { DEFAULT_TERMINAL_ADB_HOST }
    val cleanConnectPort = connectPort.coerceIn(1, 65535)
    val cleanPairPort = pairPort.coerceIn(1, 65535)
    _adbHost.value = cleanHost
    _adbConnectPort.value = cleanConnectPort
    _adbPairPort.value = cleanPairPort
    repository.saveAdbConfig(
      host = cleanHost,
      connectPort = cleanConnectPort,
      pairPort = cleanPairPort,
    )
  }

  /**
   * Starts a background-friendly notification pairing session so the user can open Android Settings
   * → Wireless Debugging → "Pair device with pairing code" and submit the 6-digit code directly
   * from the system notification shade without split-screen.
   */
  fun startNotificationPairingSession(): Boolean {
    val ctx = context ?: return false
    WirelessAdbPairingNotificationHelper.activeController = this
    isNotificationPairingSessionActive = true
    if (nsdConnectDiscoveryListener == null && nsdPairingDiscoveryListener == null) {
      startAdbMdnsDiscovery()
    }
    val hasDetectedPairing = _discoveredEndpoints.value.any { it.isPairingService }
    val shown = WirelessAdbPairingNotificationHelper.showPairingReadyNotification(
      context = ctx,
      host = _adbHost.value,
      pairPort = _adbPairPort.value,
      hasDetectedPairingService = hasDetectedPairing,
    )
    if (!shown) {
      isNotificationPairingSessionActive = false
    } else {
      _adbStatusMessage.value = "Notification pairing active — open Wireless Debugging and enter the 6-digit code in the notification shade."
    }
    return shown
  }

  fun stopNotificationPairingSession() {
    isNotificationPairingSessionActive = false
    if (WirelessAdbPairingNotificationHelper.activeController === this) {
      WirelessAdbPairingNotificationHelper.activeController = null
    }
    context?.let { WirelessAdbPairingNotificationHelper.cancelNotification(it) }
  }

  internal fun submitNotificationPairingCode(rawCode: String) {
    val ctx = context
    val pairEndpoint = _discoveredEndpoints.value.firstOrNull { it.isPairingService }
    val targetPairPort = pairEndpoint?.port ?: _adbPairPort.value
    val targetHost = _adbHost.value
    if (ctx != null) {
      WirelessAdbPairingNotificationHelper.showPairingProgressNotification(
        context = ctx,
        host = targetHost,
        pairPort = targetPairPort,
      )
    }
    pairWirelessAdb(
      host = targetHost,
      pairPort = targetPairPort,
      pairingCode = rawCode,
    )
  }

  /**
   * Pairs with Wireless Debugging on `[host]:[pairPort]` using the 6-digit pairing code via
   * built-in SPAKE2 + TLS 1.3, then automatically connects to the Wireless Debugging port if
   * available.
   */
  fun pairWirelessAdb(
    host: String = _adbHost.value,
    pairPort: Int = _adbPairPort.value,
    pairingCode: String,
    onResult: ((Boolean, String) -> Unit)? = null,
  ) {
    val (cleanHost, effectivePairPort) = parseHostPortInput(host, pairPort)
    updateAdbEndpoint(host = cleanHost, connectPort = _adbConnectPort.value, pairPort = effectivePairPort)
    _adbConnectionState.value = AdbConnectionState.PAIRING
    _adbStatusMessage.value = "Pairing with $cleanHost:$effectivePairPort..."
    scope.launch {
      val result = wirelessAdbClient.pairWithCode(cleanHost, effectivePairPort, pairingCode)
      result.fold(
        onSuccess = { msg ->
          appendOutput(
            TerminalOutputEntry(
              kind = TerminalLineKind.STATUS,
              rawText = "\u001B[1;32m[Wireless ADB]\u001B[0m $msg",
              workingDirectory = _workingDirectory.value,
              backendMode = TerminalBackendMode.WIRELESS_ADB,
            ),
          )

          // Automatically attempt shell connection right after pairing succeeds
          val discoveredConnectPort = _discoveredEndpoints.value.firstOrNull { !it.isPairingService }?.port
          val targetConnectPort = discoveredConnectPort ?: _adbConnectPort.value
          _adbConnectionState.value = AdbConnectionState.CONNECTING
          _adbStatusMessage.value = "Paired! Connecting to $cleanHost:$targetConnectPort..."

          val autoConnectRes = wirelessAdbClient.testConnection(cleanHost, targetConnectPort)
          autoConnectRes.fold(
            onSuccess = { idOutput ->
              updateAdbEndpoint(host = cleanHost, connectPort = targetConnectPort, pairPort = effectivePairPort)
              _adbConnectionState.value = AdbConnectionState.CONNECTED
              val connectedMsg = "Paired & connected to $cleanHost:$targetConnectPort • $idOutput"
              _adbStatusMessage.value = connectedMsg
              _backendMode.value = TerminalBackendMode.WIRELESS_ADB
              repository.saveBackendMode(TerminalBackendMode.WIRELESS_ADB)
              appendOutput(
                TerminalOutputEntry(
                  kind = TerminalLineKind.STATUS,
                  rawText = "\u001B[1;32m[Wireless ADB Connected]\u001B[0m $cleanHost:$targetConnectPort ($idOutput)",
                  workingDirectory = _workingDirectory.value,
                  backendMode = TerminalBackendMode.WIRELESS_ADB,
                ),
              )
              if (isNotificationPairingSessionActive) {
                isNotificationPairingSessionActive = false
                context?.let { ctx ->
                  WirelessAdbPairingNotificationHelper.showPairingResultNotification(
                    context = ctx,
                    success = true,
                    title = "Wireless ADB Connected (uid=2000)",
                    message = "Paired & connected on $cleanHost:$targetConnectPort ($idOutput). Tap to open Terminal.",
                    host = cleanHost,
                    pairPort = effectivePairPort,
                  )
                }
              }
              onResult?.invoke(true, connectedMsg)
            },
            onFailure = {
              _adbConnectionState.value = AdbConnectionState.DISCONNECTED
              val readyMsg = "$msg — confirm the Wireless Debugging port and tap Connect Shell."
              _adbStatusMessage.value = readyMsg
              if (isNotificationPairingSessionActive) {
                isNotificationPairingSessionActive = false
                context?.let { ctx ->
                  WirelessAdbPairingNotificationHelper.showPairingResultNotification(
                    context = ctx,
                    success = true,
                    title = "Wireless ADB Paired",
                    message = "$msg. Tap to return to Terminal and connect.",
                    host = cleanHost,
                    pairPort = effectivePairPort,
                  )
                }
              }
              onResult?.invoke(true, readyMsg)
            },
          )
        },
        onFailure = { err ->
          val msg = err.message ?: "Pairing failed on $cleanHost:$effectivePairPort"
          _adbConnectionState.value = AdbConnectionState.ERROR
          _adbStatusMessage.value = msg
          appendOutput(
            TerminalOutputEntry(
              kind = TerminalLineKind.STDERR,
              rawText = "[Wireless ADB Pairing Error] $msg",
              workingDirectory = _workingDirectory.value,
              backendMode = TerminalBackendMode.WIRELESS_ADB,
            ),
          )
          if (isNotificationPairingSessionActive) {
            context?.let { ctx ->
              WirelessAdbPairingNotificationHelper.showPairingResultNotification(
                context = ctx,
                success = false,
                title = "Wireless ADB Pairing Failed",
                message = msg,
                host = cleanHost,
                pairPort = effectivePairPort,
              )
            }
          }
          onResult?.invoke(false, msg)
        },
      )
    }
  }

  /**
   * Connects to the local `adbd` daemon on `[host]:[connectPort]` and verifies `uid=2000(shell)`.
   */
  fun connectWirelessAdb(
    host: String = _adbHost.value,
    connectPort: Int = _adbConnectPort.value,
    onResult: ((Boolean, String) -> Unit)? = null,
  ) {
    val (cleanHost, effectiveConnectPort) = parseHostPortInput(host, connectPort)
    updateAdbEndpoint(host = cleanHost, connectPort = effectiveConnectPort)
    _adbConnectionState.value = AdbConnectionState.CONNECTING
    _adbStatusMessage.value = "Connecting to $cleanHost:$effectiveConnectPort..."
    scope.launch {
      val result = wirelessAdbClient.testConnection(cleanHost, effectiveConnectPort)
      result.fold(
        onSuccess = { idOutput ->
          _adbConnectionState.value = AdbConnectionState.CONNECTED
          _adbStatusMessage.value = "Connected to $cleanHost:$effectiveConnectPort • $idOutput"
          _backendMode.value = TerminalBackendMode.WIRELESS_ADB
          repository.saveBackendMode(TerminalBackendMode.WIRELESS_ADB)
          stopNotificationPairingSession()
          appendOutput(
            TerminalOutputEntry(
              kind = TerminalLineKind.STATUS,
              rawText = "\u001B[1;32m[Wireless ADB Connected]\u001B[0m $cleanHost:$effectiveConnectPort ($idOutput)",
              workingDirectory = _workingDirectory.value,
              backendMode = TerminalBackendMode.WIRELESS_ADB,
            ),
          )
          onResult?.invoke(true, idOutput)
        },
        onFailure = { err ->
          val msg = "Could not connect to $cleanHost:$effectiveConnectPort (${err.message ?: "Connection refused"}). " +
            "Ensure Wireless Debugging is enabled in Developer Options and the port matches."
          _adbConnectionState.value = AdbConnectionState.ERROR
          _adbStatusMessage.value = msg
          appendOutput(
            TerminalOutputEntry(
              kind = TerminalLineKind.STDERR,
              rawText = "[Wireless ADB] $msg",
              workingDirectory = _workingDirectory.value,
              backendMode = TerminalBackendMode.WIRELESS_ADB,
            ),
          )
          onResult?.invoke(false, msg)
        },
      )
    }
  }

  fun disconnectWirelessAdb() {
    val host = _adbHost.value
    val port = _adbConnectPort.value
    _adbConnectionState.value = AdbConnectionState.DISCONNECTED
    _adbStatusMessage.value = "Disconnected from Wireless ADB"
    scope.launch {
      wirelessAdbClient.disconnect(host, port)
    }
    appendOutput(
      TerminalOutputEntry(
        kind = TerminalLineKind.STATUS,
        rawText = "[Wireless ADB] Disconnected.",
        workingDirectory = _workingDirectory.value,
        backendMode = _backendMode.value,
      ),
    )
  }

  /**
   * Starts mDNS (`NsdManager`) discovery for `_adb-tls-connect._tcp` and `_adb-tls-pairing._tcp`
   * so Android 11+ Wireless Debugging ports on the local device are automatically detected.
   * Serializes `resolveService` calls so simultaneous pairing + connect discoveries never fail
   * with `NsdManager.FAILURE_ALREADY_ACTIVE`.
   */
  fun startAdbMdnsDiscovery() {
    val ctx = context ?: return
    val nsdManager = ctx.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
    stopAdbMdnsDiscovery()
    _discoveredEndpoints.value = emptyList()

    suspend fun resolveServiceSerial(info: NsdServiceInfo): NsdServiceInfo? =
      nsdResolveMutex.withLock {
        suspendCancellableCoroutine { cont ->
          try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
              val callback = object : NsdManager.ServiceInfoCallback {
                override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                  if (cont.isActive) cont.resume(null)
                }

                override fun onServiceUpdated(updatedInfo: NsdServiceInfo) {
                  runCatching { nsdManager.unregisterServiceInfoCallback(this) }
                  if (cont.isActive) cont.resume(updatedInfo)
                }

                override fun onServiceLost() {
                  runCatching { nsdManager.unregisterServiceInfoCallback(this) }
                  if (cont.isActive) cont.resume(null)
                }

                override fun onServiceInfoCallbackUnregistered() = Unit
              }
              cont.invokeOnCancellation {
                runCatching { nsdManager.unregisterServiceInfoCallback(callback) }
              }
              nsdManager.registerServiceInfoCallback(info, { it.run() }, callback)
            } else {
              @Suppress("DEPRECATION")
              nsdManager.resolveService(
                info,
                object : NsdManager.ResolveListener {
                  override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {
                    if (cont.isActive) cont.resume(null)
                  }

                  override fun onServiceResolved(resolvedInfo: NsdServiceInfo?) {
                    if (cont.isActive) cont.resume(resolvedInfo)
                  }
                },
              )
            }
          } catch (_: Throwable) {
            if (cont.isActive) cont.resume(null)
          }
        }
      }

    fun extractResolvedHost(resolved: NsdServiceInfo): String {
      val addr = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
          resolved.hostAddresses.firstOrNull { !it.isLoopbackAddress && it is Inet4Address }?.hostAddress
            ?: resolved.hostAddresses.firstOrNull { it is Inet4Address }?.hostAddress
        } else {
          @Suppress("DEPRECATION")
          resolved.host?.hostAddress
        }
      }.getOrNull()?.substringBefore('%')?.trim()
      return if (!addr.isNullOrEmpty() && addr != "0.0.0.0") addr else DEFAULT_TERMINAL_ADB_HOST
    }

    fun createListener(isPairing: Boolean): NsdManager.DiscoveryListener {
      return object : NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(regType: String?) = Unit
        override fun onServiceFound(service: NsdServiceInfo?) {
          val info = service ?: return
          scope.launch {
            val resolved = resolveServiceSerial(info) ?: return@launch
            val port = resolved.port
            if (port <= 0) return@launch
            val resolvedHost = extractResolvedHost(resolved)
            val endpoint = AdbDiscoveredEndpoint(
              serviceName = resolved.serviceName ?: if (isPairing) "ADB Pairing" else "ADB Connect",
              host = resolvedHost,
              port = port,
              isPairingService = isPairing,
            )
            _discoveredEndpoints.update { list ->
              (list.filterNot { it.port == endpoint.port && it.isPairingService == endpoint.isPairingService } + endpoint)
                .sortedBy { it.isPairingService }
            }
            if (isPairing) {
              _adbPairPort.value = port
              repository.saveAdbConfig(pairPort = port)
              if (isNotificationPairingSessionActive) {
                WirelessAdbPairingNotificationHelper.showPairingReadyNotification(
                  context = ctx,
                  host = _adbHost.value,
                  pairPort = port,
                  hasDetectedPairingService = true,
                )
              }
            } else {
              _adbConnectPort.value = port
              repository.saveAdbConfig(connectPort = port)
            }
          }
        }
        override fun onServiceLost(service: NsdServiceInfo?) = Unit
        override fun onDiscoveryStopped(serviceType: String?) = Unit
        override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
        override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
      }
    }

    val connectListener = createListener(isPairing = false)
    val pairingListener = createListener(isPairing = true)
    nsdConnectDiscoveryListener = connectListener
    nsdPairingDiscoveryListener = pairingListener

    runCatching {
      nsdManager.discoverServices("_adb-tls-connect._tcp.", NsdManager.PROTOCOL_DNS_SD, connectListener)
    }
    runCatching {
      nsdManager.discoverServices("_adb-tls-pairing._tcp.", NsdManager.PROTOCOL_DNS_SD, pairingListener)
    }
  }

  fun stopAdbMdnsDiscovery() {
    val ctx = context ?: return
    val nsdManager = ctx.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
    nsdConnectDiscoveryListener?.let { listener ->
      runCatching { nsdManager.stopServiceDiscovery(listener) }
    }
    nsdPairingDiscoveryListener?.let { listener ->
      runCatching { nsdManager.stopServiceDiscovery(listener) }
    }
    nsdConnectDiscoveryListener = null
    nsdPairingDiscoveryListener = null
  }

  /**
   * Interrupts any currently executing shell command (`SIGINT` / `destroyForcibly`).
   */
  fun cancelRunningCommand() {
    activeProcess?.let { proc ->
      runCatching { proc.destroyForcibly() }
    }
    activeProcess = null
    wirelessAdbClient.cancelActiveCommand()
    activeCommandJob?.cancel()
    activeCommandJob = null
    if (_isRunning.value) {
      _isRunning.value = false
      _activeCommandText.value = null
      appendOutput(
        TerminalOutputEntry(
          kind = TerminalLineKind.STDERR,
          rawText = "^C (Process interrupted)",
          workingDirectory = _workingDirectory.value,
          backendMode = _backendMode.value,
          exitCode = 130,
        ),
      )
    }
  }

  /**
   * Releases all resources: kills any running shell process, cancels in-flight commands and the
   * controller's coroutine scope, and stops mDNS discovery. Call from the owning screen's
   * `DisposableEffect.onDispose`.
   */
  fun dispose() {
    activeProcess?.let { proc -> runCatching { proc.destroyForcibly() } }
    activeProcess = null
    wirelessAdbClient.cancelActiveCommand()
    activeCommandJob?.cancel()
    activeCommandJob = null
    stopNotificationPairingSession()
    runCatching { stopAdbMdnsDiscovery() }
    scope.cancel()
  }

  /**
   * Autocompletes the trailing file path or command token in [currentInput] relative to
   * [workingDirectory]. Spaces in completed names are backslash-escaped.
   */
  fun autocompleteInput(currentInput: String): String {
    val trimmedEnd = currentInput
    // Find the last *unescaped* space so tokens like `My\ Folder/` stay intact.
    var lastSpaceIdx = -1
    for (i in trimmedEnd.indices.reversed()) {
      if (trimmedEnd[i] == ' ') {
        var backslashes = 0
        var j = i - 1
        while (j >= 0 && trimmedEnd[j] == '\\') {
          backslashes++
          j--
        }
        if (backslashes % 2 == 0) {
          lastSpaceIdx = i
          break
        }
      }
    }
    val prefix = if (lastSpaceIdx >= 0) trimmedEnd.substring(0, lastSpaceIdx + 1) else ""
    val rawToken = if (lastSpaceIdx >= 0) trimmedEnd.substring(lastSpaceIdx + 1) else trimmedEnd
    if (rawToken.isEmpty()) return currentInput
    val token = rawToken.replace("\\ ", " ")

    val cwdFile = File(_workingDirectory.value)
    val targetFile = when {
      token.startsWith("~/") -> File(defaultHomeDirectory, token.removePrefix("~/"))
      token.startsWith("/") -> File(token)
      else -> File(cwdFile, token)
    }

    val searchDir: File
    val namePrefix: String
    if (token.endsWith("/")) {
      searchDir = targetFile
      namePrefix = ""
    } else {
      searchDir = targetFile.parentFile ?: cwdFile
      namePrefix = targetFile.name
    }

    val children = runCatching { searchDir.listFiles()?.toList().orEmpty() }.getOrDefault(emptyList())
    val matches = children.filter { it.name.startsWith(namePrefix) }.sortedBy { it.name }
    if (matches.isEmpty()) return currentInput

    val chosen = matches.first()
    val escapedName = chosen.name.replace(" ", "\\ ")
    val replacementName = if (chosen.isDirectory) "$escapedName/" else escapedName
    val completedToken = when {
      rawToken.endsWith("/") -> "$rawToken$replacementName"
      rawToken.contains("/") -> "${rawToken.substringBeforeLast('/')}/$replacementName"
      else -> replacementName
    }
    return "$prefix$completedToken"
  }

  /**
   * Executes [rawCommand] asynchronously on the active [TerminalBackendMode] (`LOCAL_SHELL` or `WIRELESS_ADB`).
   */
  fun executeCommand(rawCommand: String) {
    val command = rawCommand.trim()
    if (command.isEmpty()) return

    _commandHistory.value = repository.recordCommandInHistory(command)
    val activeMode = _backendMode.value
    val startDir = _workingDirectory.value

    appendOutput(
      TerminalOutputEntry(
        kind = TerminalLineKind.COMMAND,
        rawText = command,
        workingDirectory = startDir,
        backendMode = activeMode,
      ),
    )

    // Built-in client-side meta-commands
    if (handleBuiltInMetaCommand(command, activeMode, startDir)) {
      return
    }

    activeCommandJob?.cancel()
    activeCommandJob = scope.launch {
      executionMutex.withLock {
        _isRunning.value = true
        _activeCommandText.value = command
        try {
          val result = if (isDirectAdbCliInvocation(command)) {
            executeBuiltInAdbCliCommand(
              command = command,
              workingDirectory = _workingDirectory.value,
              reportedBackendMode = activeMode,
            )
          } else {
            when (activeMode) {
              TerminalBackendMode.LOCAL_SHELL -> executeLocalShellCommand(
                command = command,
                workingDirectory = _workingDirectory.value,
                customEnv = _customEnvVars.value,
              )
              TerminalBackendMode.WIRELESS_ADB -> executeWirelessAdbOrFallback(
                command = command,
                workingDirectory = _workingDirectory.value,
              )
            }
          }

          _workingDirectory.value = result.updatedWorkingDirectory

          if (result.stdout.isNotEmpty()) {
            appendOutput(
              TerminalOutputEntry(
                kind = TerminalLineKind.STDOUT,
                rawText = result.stdout,
                workingDirectory = result.updatedWorkingDirectory,
                backendMode = result.backendMode,
                exitCode = result.exitCode,
              ),
            )
          }
          if (result.stderr.isNotEmpty()) {
            appendOutput(
              TerminalOutputEntry(
                kind = TerminalLineKind.STDERR,
                rawText = result.stderr,
                workingDirectory = result.updatedWorkingDirectory,
                backendMode = result.backendMode,
                exitCode = result.exitCode,
              ),
            )
          }
          if (result.stdout.isEmpty() && result.stderr.isEmpty() && result.exitCode != 0) {
            appendOutput(
              TerminalOutputEntry(
                kind = TerminalLineKind.STDERR,
                rawText = "Command exited with code ${result.exitCode}",
                workingDirectory = result.updatedWorkingDirectory,
                backendMode = result.backendMode,
                exitCode = result.exitCode,
              ),
            )
          }
        } catch (e: Throwable) {
          if (e !is kotlinx.coroutines.CancellationException) {
            appendOutput(
              TerminalOutputEntry(
                kind = TerminalLineKind.STDERR,
                rawText = e.message ?: "Failed to execute command",
                workingDirectory = _workingDirectory.value,
                backendMode = activeMode,
                exitCode = 1,
              ),
            )
          }
        } finally {
          activeProcess = null
          _isRunning.value = false
          _activeCommandText.value = null
        }
      }
    }
  }

  /**
   * Synchronous helper for testing or immediate execution of a local shell command.
   */
  fun executeLocalShellCommandBlocking(
    command: String,
    workingDirectory: String = _workingDirectory.value,
    customEnv: Map<String, String> = _customEnvVars.value,
  ): TerminalCommandResult = executeLocalShellCommand(command, workingDirectory, customEnv)

  /**
   * Synchronous helper with an explicit [timeoutMs] (tests use a short timeout to verify the
   * process is killed and exit code [TIMEOUT_EXIT_CODE] is reported).
   */
  fun executeLocalShellCommandBlocking(
    command: String,
    workingDirectory: String,
    customEnv: Map<String, String>,
    timeoutMs: Long,
  ): TerminalCommandResult = executeLocalShellCommand(command, workingDirectory, customEnv, timeoutMs)

  /** Base environment seen by local shell commands (process env + HOME/TERM/PATH + session vars). */
  private fun currentShellEnvironment(
    customEnv: Map<String, String> = _customEnvVars.value,
  ): Map<String, String> {
    val env = LinkedHashMap<String, String>(System.getenv())
    applyBaseShellEnvironment(env)
    env.putAll(customEnv)
    return env
  }

  private fun applyBaseShellEnvironment(env: MutableMap<String, String>) {
    env["HOME"] = defaultHomeDirectory
    env["TERM"] = "xterm-256color"
    val nativeLibDir = context?.applicationInfo?.nativeLibraryDir
    if (!nativeLibDir.isNullOrBlank()) {
      val currentPath = env["PATH"] ?: "/system/bin:/system/xbin"
      env["PATH"] = "$nativeLibDir:$currentPath:/sbin:/vendor/bin"
    }
  }

  private fun handleBuiltInMetaCommand(
    command: String,
    activeMode: TerminalBackendMode,
    startDir: String,
  ): Boolean {
    when {
      command.equals("clear", ignoreCase = true) || command.equals("cls", ignoreCase = true) -> {
        clearScrollback()
        return true
      }
      command.equals("help", ignoreCase = true) -> {
        val helpText = buildString {
          appendLine("\u001B[1;36mToolbox Terminal Commands & Backends\u001B[0m")
          appendLine("• \u001B[1mLocal Shell (Option 1)\u001B[0m: Runs directly in /system/bin/sh (mksh + Toybox).")
          appendLine("• \u001B[1mWireless ADB (Option 3)\u001B[0m: Connects to local adbd (127.0.0.1) as uid=2000(shell).")
          appendLine("• \u001B[1madb <args>\u001B[0m: Built-in pure-Kotlin ADB client (pair, connect, disconnect, devices, shell, version).")
          appendLine("• \u001B[1mclear\u001B[0m / \u001B[1mcls\u001B[0m: Clear terminal scrollback buffer")
          appendLine("• \u001B[1mexport KEY=VAL\u001B[0m: Set session environment variable")
          appendLine("• \u001B[1munset KEY\u001B[0m: Remove session environment variable")
          appendLine("• \u001B[1mhistory\u001B[0m: Print recent command history")
          append("• Tap the \u001B[1mSearch\u001B[0m icon in the top bar to browse 24+ Android command presets.")
        }
        appendOutput(
          TerminalOutputEntry(
            kind = TerminalLineKind.STDOUT,
            rawText = helpText,
            workingDirectory = startDir,
            backendMode = activeMode,
            exitCode = 0,
          ),
        )
        return true
      }
      command.equals("history", ignoreCase = true) -> {
        val hist = _commandHistory.value
        val formatted = hist.mapIndexed { idx, cmd ->
          String.format(Locale.US, "%3d  %s", idx + 1, cmd)
        }.joinToString("\n")
        appendOutput(
          TerminalOutputEntry(
            kind = TerminalLineKind.STDOUT,
            rawText = formatted.ifEmpty { "No commands in history." },
            workingDirectory = startDir,
            backendMode = activeMode,
            exitCode = 0,
          ),
        )
        return true
      }
      command.startsWith("export ") && !containsShellOperators(command) -> {
        val assignment = command.removePrefix("export ").trim()
        val eqIdx = assignment.indexOf('=')
        if (eqIdx > 0) {
          val key = assignment.substring(0, eqIdx).trim()
          if (!ENV_KEY_REGEX.matches(key)) return false
          val rawValueToken = assignment.substring(eqIdx + 1).trim()
          val isSingleQuoted = rawValueToken.length >= 2 &&
            rawValueToken.startsWith("'") && rawValueToken.endsWith("'")
          val unquoted = rawValueToken.removeSurrounding("\"").removeSurrounding("'")
          // Single-quoted values are literal in POSIX sh; otherwise expand $VAR / ${VAR}.
          val rawVal = if (isSingleQuoted) unquoted else expandEnvReferences(unquoted, currentShellEnvironment())
          _customEnvVars.update { it + (key to rawVal) }
          appendOutput(
            TerminalOutputEntry(
              kind = TerminalLineKind.STATUS,
              rawText = "Exported $key=$rawVal",
              workingDirectory = startDir,
              backendMode = activeMode,
              exitCode = 0,
            ),
          )
          return true
        }
      }
      command.startsWith("unset ") && !containsShellOperators(command) -> {
        val key = command.removePrefix("unset ").trim()
        if (ENV_KEY_REGEX.matches(key)) {
          _customEnvVars.update { it - key }
          appendOutput(
            TerminalOutputEntry(
              kind = TerminalLineKind.STATUS,
              rawText = "Unset $key",
              workingDirectory = startDir,
              backendMode = activeMode,
              exitCode = 0,
            ),
          )
          return true
        }
      }
      else -> {
        val easterEggResult = TerminalEasterEggs.tryHandleEasterEggCommand(
          rawCommand = command,
          workingDirectory = startDir,
          backendMode = activeMode,
        )
        if (easterEggResult != null) {
          appendOutput(
            TerminalOutputEntry(
              kind = TerminalLineKind.STDOUT,
              rawText = easterEggResult.stdout,
              workingDirectory = easterEggResult.updatedWorkingDirectory,
              backendMode = easterEggResult.backendMode,
              exitCode = easterEggResult.exitCode,
            ),
          )
          return true
        }
      }
    }
    return false
  }

  private fun executeLocalShellCommand(
    command: String,
    workingDirectory: String,
    customEnv: Map<String, String>,
    timeoutMs: Long = localCommandTimeoutMs,
    reportedBackendMode: TerminalBackendMode = TerminalBackendMode.LOCAL_SHELL,
    preserveWorkingDirectoryIfUnreachable: Boolean = false,
  ): TerminalCommandResult {
    TerminalEasterEggs.tryHandleEasterEggCommand(
      rawCommand = command,
      workingDirectory = workingDirectory,
      backendMode = reportedBackendMode,
    )?.let { return it }

    val startMs = System.currentTimeMillis()
    val shellBinary = listOf("/system/bin/sh", "/bin/sh")
      .firstOrNull { File(it).exists() } ?: "sh"

    val canEnterWorkingDir = File(workingDirectory).let { it.exists() && it.isDirectory && it.canExecute() }

    // `cd`, `cd ~` and `cd ~/x` are resolved natively by the shell through $HOME (set below),
    // so the user's command is passed through verbatim (compound commands stay intact).
    // Sentinel markers use only shell builtins (printf/pwd) so a user-modified PATH can't break them.
    val wrappedScript = buildString {
      append("cd ")
      append(shellEscapeSingleQuoted(workingDirectory))
      append(" 2>/dev/null || cd /; ")
      append(command)
      append("\n__tb_ec=$?; printf '\\n__TOOLBOX_EXIT_MARKER__%s\\n' \"\$__tb_ec\"; ")
      append("printf '__TOOLBOX_PWD_MARKER__%s\\n' \"\$(pwd)\"")
    }

    val pb = ProcessBuilder(shellBinary, "-c", wrappedScript)
    val startDirFile = File(workingDirectory).takeIf { it.exists() && it.isDirectory }
      ?: File(defaultHomeDirectory).takeIf { it.exists() && it.isDirectory }
    if (startDirFile != null) {
      pb.directory(startDirFile)
    }

    val env = pb.environment()
    applyBaseShellEnvironment(env)
    customEnv.forEach { (k, v) -> env[k] = v }

    val process = pb.start()
    activeProcess = process
    lastLocalProcess = process
    runCatching { process.outputStream.close() }

    // Reader threads append concurrently with the caller's final read, so guard both buffers.
    val stdoutBuilder = StringBuffer()
    val stderrBuilder = StringBuffer()

    fun startReader(stream: java.io.InputStream, sink: StringBuffer, name: String): Thread =
      Thread({
        runCatching {
          BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
              synchronized(sink) {
                if (sink.isNotEmpty()) sink.append('\n')
                sink.append(line)
              }
            }
          }
        }
      }, name).apply {
        isDaemon = true
        start()
      }

    val stdoutThread = startReader(process.inputStream, stdoutBuilder, "toolbox-sh-stdout")
    val stderrThread = startReader(process.errorStream, stderrBuilder, "toolbox-sh-stderr")

    val finished = try {
      process.waitFor(timeoutMs.coerceAtLeast(1L), TimeUnit.MILLISECONDS)
    } catch (e: InterruptedException) {
      runCatching { process.destroyForcibly() }
      Thread.currentThread().interrupt()
      false
    }

    if (!finished) {
      runCatching { process.destroyForcibly() }
      runCatching { process.waitFor(2, TimeUnit.SECONDS) }
      // Orphaned grandchildren may keep the pipes open; never block indefinitely on them.
      runCatching { stdoutThread.join(500) }
      runCatching { stderrThread.join(500) }
      if (activeProcess === process) activeProcess = null

      val partialStdout = synchronized(stdoutBuilder) { stdoutBuilder.toString() }
      val partialStderr = synchronized(stderrBuilder) { stderrBuilder.toString() }
      val parsed = parseWrappedShellOutput(
        command = command,
        rawStdout = partialStdout,
        rawStderr = partialStderr,
        fallbackWorkingDir = workingDirectory,
        durationMs = System.currentTimeMillis() - startMs,
        backendMode = reportedBackendMode,
      )
      val timeoutMessage = "Command timed out after ${timeoutMs / 1000.0}s and was terminated."
      return parsed.copy(
        stderr = if (parsed.stderr.isEmpty()) timeoutMessage else "${parsed.stderr}\n$timeoutMessage",
        exitCode = TIMEOUT_EXIT_CODE,
        updatedWorkingDirectory = workingDirectory,
      )
    }

    runCatching { stdoutThread.join(2000) }
    runCatching { stderrThread.join(2000) }
    if (activeProcess === process) activeProcess = null

    val parsed = parseWrappedShellOutput(
      command = command,
      rawStdout = synchronized(stdoutBuilder) { stdoutBuilder.toString() },
      rawStderr = synchronized(stderrBuilder) { stderrBuilder.toString() },
      fallbackWorkingDir = workingDirectory,
      durationMs = System.currentTimeMillis() - startMs,
      backendMode = reportedBackendMode,
    )
    return if (preserveWorkingDirectoryIfUnreachable && !canEnterWorkingDir) {
      parsed.copy(updatedWorkingDirectory = workingDirectory)
    } else {
      parsed
    }
  }

  private fun isDirectAdbCliInvocation(command: String): Boolean {
    val trimmed = command.trim()
    return trimmed == "adb" ||
      trimmed.startsWith("adb ") ||
      trimmed.startsWith("adb\t")
  }

  /**
   * Built-in pure-Kotlin `adb` CLI dispatcher supporting `pair`, `connect`, `disconnect`,
   * `devices`, `get-state`, `shell`, `version`, and `help` in both Local Shell and Wireless ADB modes.
   */
  internal suspend fun executeBuiltInAdbCliCommand(
    command: String,
    workingDirectory: String,
    reportedBackendMode: TerminalBackendMode,
  ): TerminalCommandResult {
    val startMs = System.currentTimeMillis()
    val tokens = tokenizeAdbCliArgs(command)
    fun result(stdout: String = "", stderr: String = "", exitCode: Int = 0): TerminalCommandResult =
      TerminalCommandResult(
        command = command,
        stdout = stdout,
        stderr = stderr,
        exitCode = exitCode,
        updatedWorkingDirectory = workingDirectory,
        durationMs = System.currentTimeMillis() - startMs,
        backendMode = reportedBackendMode,
      )

    // Parse optional `-s <host:port>` prefix
    var idx = 1
    var targetOverride: Pair<String, Int>? = null
    if (idx + 1 < tokens.size && tokens[idx] == "-s") {
      targetOverride = parseHostPortInput(tokens[idx + 1], _adbConnectPort.value)
      idx += 2
    }

    val subcommand = tokens.getOrNull(idx)?.lowercase(Locale.US)
    val args = if (idx + 1 < tokens.size) tokens.subList(idx + 1, tokens.size) else emptyList()

    return when (subcommand) {
      null, "help", "--help", "-h" -> result(
        stdout = buildString {
          appendLine("Toolbox Built-in ADB (Pure Kotlin)")
          appendLine("Usage: adb [-s HOST:PORT] <command>")
          appendLine("  adb pair HOST:PORT CODE      Pair with Android 12+ Wireless Debugging")
          appendLine("  adb connect HOST:PORT        Connect to Wireless Debugging / adbd")
          appendLine("  adb disconnect [HOST:PORT]   Disconnect active ADB session")
          appendLine("  adb devices                  List active Wireless ADB connection")
          appendLine("  adb get-state                Print current connection state")
          appendLine("  adb shell <command...>       Run a shell command on the connected target")
          append("  adb version                  Show built-in ADB version info")
        },
      )

      "version", "--version" -> result(
        stdout = "Toolbox Built-in ADB (Pure Kotlin, TLS 1.3 + SPAKE2, shell_v2)",
      )

      "devices" -> {
        val active = wirelessAdbClient.connectedEndpoint()
        val body = buildString {
          appendLine("List of devices attached")
          if (active != null) {
            append("$active\tdevice")
          }
        }.trimEnd()
        result(stdout = body)
      }

      "get-state" -> {
        val active = wirelessAdbClient.connectedEndpoint()
        if (active != null) {
          result(stdout = "device")
        } else {
          result(stderr = "error: no devices/emulators found", exitCode = 1)
        }
      }

      "pair" -> {
        val hostArg = args.getOrNull(0)
        val codeArg = args.getOrNull(1)
        if (hostArg.isNullOrBlank() || codeArg.isNullOrBlank()) {
          result(stderr = "usage: adb pair HOST:PORT PAIRING_CODE", exitCode = 1)
        } else {
          val (host, pairPort) = parseHostPortInput(hostArg, _adbPairPort.value)
          updateAdbEndpoint(host = host, connectPort = _adbConnectPort.value, pairPort = pairPort)
          _adbConnectionState.value = AdbConnectionState.PAIRING
          val pairRes = wirelessAdbClient.pairWithCode(host, pairPort, codeArg)
          pairRes.fold(
            onSuccess = { msg ->
              _adbConnectionState.value = AdbConnectionState.DISCONNECTED
              _adbStatusMessage.value = msg
              result(stdout = msg)
            },
            onFailure = { err ->
              val msg = err.message ?: "Pairing failed"
              _adbConnectionState.value = AdbConnectionState.ERROR
              _adbStatusMessage.value = msg
              result(stderr = "Failed: $msg", exitCode = 1)
            },
          )
        }
      }

      "connect" -> {
        val hostArg = args.getOrNull(0)
        if (hostArg.isNullOrBlank()) {
          result(stderr = "usage: adb connect HOST[:PORT]", exitCode = 1)
        } else {
          val (host, connectPort) = parseHostPortInput(hostArg, _adbConnectPort.value)
          updateAdbEndpoint(host = host, connectPort = connectPort)
          _adbConnectionState.value = AdbConnectionState.CONNECTING
          val connRes = wirelessAdbClient.testConnection(host, connectPort)
          connRes.fold(
            onSuccess = { idOut ->
              _adbConnectionState.value = AdbConnectionState.CONNECTED
              _adbStatusMessage.value = "Connected to $host:$connectPort • $idOut"
              result(stdout = "connected to $host:$connectPort ($idOut)")
            },
            onFailure = { err ->
              val msg = err.message ?: "Connection refused"
              _adbConnectionState.value = AdbConnectionState.ERROR
              _adbStatusMessage.value = msg
              result(stderr = "failed to connect to $host:$connectPort: $msg", exitCode = 1)
            },
          )
        }
      }

      "disconnect" -> {
        val targetArg = args.getOrNull(0)
        val (host, port) = if (!targetArg.isNullOrBlank()) {
          parseHostPortInput(targetArg, _adbConnectPort.value)
        } else {
          _adbHost.value to _adbConnectPort.value
        }
        wirelessAdbClient.disconnect(host, port)
        _adbConnectionState.value = AdbConnectionState.DISCONNECTED
        _adbStatusMessage.value = "Disconnected from Wireless ADB"
        result(stdout = "disconnected $host:$port")
      }

      "shell" -> {
        val shellCmd = extractShellSubcommand(command, idx)
        if (shellCmd.isBlank()) {
          result(stderr = "usage: adb [-s HOST:PORT] shell <command>", exitCode = 1)
        } else {
          val (host, port) = targetOverride ?: (_adbHost.value to _adbConnectPort.value)
          val execRes = wirelessAdbClient.executeCommand(
            host = host,
            port = port,
            command = shellCmd,
            workingDirectory = workingDirectory,
            timeoutMs = localCommandTimeoutMs,
          )
          execRes.fold(
            onSuccess = { res ->
              _adbConnectionState.value = AdbConnectionState.CONNECTED
              _adbStatusMessage.value = "Connected to $host:$port (uid=2000 shell)"
              res.copy(command = command, backendMode = reportedBackendMode)
            },
            onFailure = { err ->
              result(stderr = "adb shell error: ${err.message ?: "not connected"}", exitCode = 1)
            },
          )
        }
      }

      else -> result(
        stderr = "adb: unsupported command '$subcommand'. Run 'adb help' for supported commands.",
        exitCode = 1,
      )
    }
  }

  private fun tokenizeAdbCliArgs(command: String): List<String> {
    val tokens = mutableListOf<String>()
    val current = StringBuilder()
    var inSingle = false
    var inDouble = false
    var i = 0
    while (i < command.length) {
      val c = command[i]
      when {
        inSingle -> {
          if (c == '\'') inSingle = false else current.append(c)
          i++
        }
        inDouble -> {
          if (c == '\\' && i + 1 < command.length) {
            current.append(command[i + 1])
            i += 2
          } else if (c == '"') {
            inDouble = false
            i++
          } else {
            current.append(c)
            i++
          }
        }
        c == '\'' -> {
          inSingle = true
          i++
        }
        c == '"' -> {
          inDouble = true
          i++
        }
        c.isWhitespace() -> {
          if (current.isNotEmpty()) {
            tokens.add(current.toString())
            current.setLength(0)
          }
          i++
        }
        else -> {
          current.append(c)
          i++
        }
      }
    }
    if (current.isNotEmpty()) tokens.add(current.toString())
    return tokens
  }

  private fun extractShellSubcommand(rawCommand: String, shellTokenIndex: Int): String {
    // Find the `shell` keyword after `adb` (and optional `-s <target>`) and preserve everything after it verbatim
    val regex = if (shellTokenIndex == 3) {
      Regex("""^\s*adb\s+-s\s+\S+\s+shell(?:\s+(.*))?$""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    } else {
      Regex("""^\s*adb\s+shell(?:\s+(.*))?$""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    }
    return regex.matchEntire(rawCommand.trim())?.groupValues?.getOrNull(1)?.trim().orEmpty()
  }

  private suspend fun executeWirelessAdbOrFallback(
    command: String,
    workingDirectory: String,
  ): TerminalCommandResult {
    val host = _adbHost.value
    val port = _adbConnectPort.value
    val adbResult = wirelessAdbClient.executeCommand(
      host = host,
      port = port,
      command = command,
      workingDirectory = workingDirectory,
      timeoutMs = localCommandTimeoutMs,
    )
    return adbResult.fold(
      onSuccess = { res ->
        _adbConnectionState.value = AdbConnectionState.CONNECTED
        _adbStatusMessage.value = "Connected to $host:$port (uid=2000 shell)"
        res
      },
      onFailure = { err ->
        _adbConnectionState.value = AdbConnectionState.ERROR
        val errMsg = "Wireless ADB ($host:$port) unreachable: ${err.message ?: "Connection refused"}.\n" +
          "Tip: Tap the Wireless ADB connection pill to configure or pair Wireless Debugging, " +
          "or switch back to Local Shell (sh)."
        _adbStatusMessage.value = "Not connected to $host:$port"
        TerminalCommandResult(
          command = command,
          stdout = "",
          stderr = errMsg,
          exitCode = 1,
          updatedWorkingDirectory = workingDirectory,
          durationMs = 0L,
          backendMode = TerminalBackendMode.WIRELESS_ADB,
        )
      },
    )
  }

  private fun appendOutput(entry: TerminalOutputEntry) {
    _outputEntries.update { current ->
      (current + entry).takeLast(MAX_TERMINAL_OUTPUT_LINES)
    }
  }
}
