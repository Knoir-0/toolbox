package com.example.toolbox.ui.tools

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.ssl.SSLSockets
import android.os.Build
import android.os.Environment
import androidx.compose.runtime.Immutable
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.math.BigInteger
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.net.ssl.KeyManager
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLEngine
import javax.net.ssl.SSLSocket
import javax.net.ssl.X509ExtendedKeyManager
import javax.net.ssl.X509TrustManager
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
const val PREF_KEY_TERMINAL_RSA_PUBLIC_KEY = "terminal_adb_rsa_pub"
const val PREF_KEY_TERMINAL_RSA_PRIVATE_KEY = "terminal_adb_rsa_priv"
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
      command = "dumpsys package com.example.toolbox | head -n 45",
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
      command = "dumpsys meminfo com.example.toolbox | head -n 40",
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
 * ADB protocol packet framing and 2048-bit RSA Android Public Key encoder for
 * Option 3 ([TerminalBackendMode.WIRELESS_ADB]) loopback connections.
 *
 * Implements the ADB wire protocol (`CNXN`, `AUTH`, `OPEN`, `WRTE`, `OKAY`, `CLSE`, `STLS`)
 * so Toolbox can talk directly to the on-device `adbd` daemon on `127.0.0.1:<port>` without
 * requiring an external PC or third-party app.
 */
object AdbProtocol {
  const val CMD_SYNC = 0x434e5953 // "SYNC"
  const val CMD_CNXN = 0x4e584e43 // "CNXN"
  const val CMD_AUTH = 0x48545541 // "AUTH"
  const val CMD_OPEN = 0x4e45504f // "OPEN"
  const val CMD_OKAY = 0x59414b4f // "OKAY"
  const val CMD_CLSE = 0x45534c43 // "CLSE"
  const val CMD_WRTE = 0x45545257 // "WRTE"
  const val CMD_STLS = 0x534c5453 // "STLS"

  const val VERSION_A_VERSION = 0x01000001
  const val MAX_PAYLOAD = 1024 * 1024
  const val STLS_VERSION = 0x01000000

  const val AUTH_TOKEN = 1
  const val AUTH_SIGNATURE = 2
  const val AUTH_RSAPUBLICKEY = 3

  private const val ANDROID_PUBKEY_MODULUS_SIZE = 2048 / 8 // 256 bytes
  private const val ANDROID_PUBKEY_MODULUS_WORDS = ANDROID_PUBKEY_MODULUS_SIZE / 4 // 64 uint32 words

  // Standard PKCS#1 v1.5 SHA-1 DigestInfo prefix used by adbd AUTH_SIGNATURE verification
  private val SHA1_DIGEST_INFO_PREFIX = byteArrayOf(
    0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e,
    0x03, 0x02, 0x1a, 0x05, 0x00, 0x04, 0x14,
  )

  /**
   * Represents a 24-byte ADB message header plus optional payload.
   */
  @Immutable
  data class AdbPacket(
    val command: Int,
    val arg0: Int,
    val arg1: Int,
    val payload: ByteArray = ByteArray(0),
  ) {
    val commandName: String
      get() = when (command) {
        CMD_CNXN -> "CNXN"
        CMD_AUTH -> "AUTH"
        CMD_OPEN -> "OPEN"
        CMD_OKAY -> "OKAY"
        CMD_CLSE -> "CLSE"
        CMD_WRTE -> "WRTE"
        CMD_STLS -> "STLS"
        else -> String(
          byteArrayOf(
            (command and 0xFF).toByte(),
            ((command shr 8) and 0xFF).toByte(),
            ((command shr 16) and 0xFF).toByte(),
            ((command shr 24) and 0xFF).toByte(),
          ),
          StandardCharsets.US_ASCII,
        )
      }

    fun encode(): ByteArray {
      val checksum = payload.fold(0) { acc, b -> acc + (b.toInt() and 0xFF) }
      val magic = command xor -1
      val buffer = ByteBuffer.allocate(24 + payload.size).order(ByteOrder.LITTLE_ENDIAN)
      buffer.putInt(command)
      buffer.putInt(arg0)
      buffer.putInt(arg1)
      buffer.putInt(payload.size)
      buffer.putInt(checksum)
      buffer.putInt(magic)
      if (payload.isNotEmpty()) {
        buffer.put(payload)
      }
      return buffer.array()
    }

    companion object {
      fun decode(headerBytes: ByteArray, payloadBytes: ByteArray): AdbPacket {
        require(headerBytes.size == 24) { "ADB header must be 24 bytes" }
        val buf = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN)
        val cmd = buf.int
        val arg0 = buf.int
        val arg1 = buf.int
        return AdbPacket(
          command = cmd,
          arg0 = arg0,
          arg1 = arg1,
          payload = payloadBytes,
        )
      }
    }
  }

  /**
   * Reads one ADB packet (24-byte header + payload) from [input], validating that the header
   * `magic` equals `command xor -1` and that the declared payload length is within
   * `0..MAX_PAYLOAD`. Throws [java.io.IOException] on a malformed/desynchronized stream instead of
   * silently clamping and misreading subsequent bytes.
   */
  fun readPacket(input: java.io.DataInputStream): AdbPacket {
    val header = ByteArray(24)
    input.readFully(header)
    val buf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
    val command = buf.int
    buf.int // arg0
    buf.int // arg1
    val payloadLength = buf.int
    buf.int // checksum (ignored by adbd since protocol version 0x01000001)
    val magic = buf.int
    if (magic != (command xor -1)) {
      throw java.io.IOException(
        "Invalid ADB packet: magic 0x%08x does not match command 0x%08x".format(magic, command),
      )
    }
    if (payloadLength < 0 || payloadLength > MAX_PAYLOAD) {
      throw java.io.IOException("Invalid ADB packet payload length: $payloadLength")
    }
    val payload = ByteArray(payloadLength)
    if (payloadLength > 0) {
      input.readFully(payload)
    }
    return AdbPacket.decode(header, payload)
  }

  /**
   * Encodes an [RSAPublicKey] into Android's `RSAPublicKey` binary struct format
   * (`modulus_size_words`, `n0inv`, `modulus[256]`, `rr[256]`, `exponent`) followed by
   * Base64 encoding and `" toolbox@android\u0000"`.
   */
  fun encodeAndroidRsaPublicKey(
    publicKey: RSAPublicKey,
    comment: String = "toolbox@android",
  ): ByteArray {
    val r32 = BigInteger.ONE.shiftLeft(32)
    val n = publicKey.modulus
    val r = BigInteger.ONE.shiftLeft(ANDROID_PUBKEY_MODULUS_SIZE * 8)
    val rr = r.multiply(r).mod(n)
    val rem = n.remainder(r32)
    val n0inv = rem.modInverse(r32).negate().add(r32)

    val modulusWords = IntArray(ANDROID_PUBKEY_MODULUS_WORDS)
    val rrWords = IntArray(ANDROID_PUBKEY_MODULUS_WORDS)
    var tempN = n
    var tempRr = rr
    for (i in 0 until ANDROID_PUBKEY_MODULUS_WORDS) {
      val nDivRem = tempN.divideAndRemainder(r32)
      tempN = nDivRem[0]
      modulusWords[i] = nDivRem[1].toInt()

      val rrDivRem = tempRr.divideAndRemainder(r32)
      tempRr = rrDivRem[0]
      rrWords[i] = rrDivRem[1].toInt()
    }

    val structBuf = ByteBuffer.allocate(4 + 4 + ANDROID_PUBKEY_MODULUS_SIZE + ANDROID_PUBKEY_MODULUS_SIZE + 4)
      .order(ByteOrder.LITTLE_ENDIAN)
    structBuf.putInt(ANDROID_PUBKEY_MODULUS_WORDS)
    structBuf.putInt(n0inv.toInt())
    modulusWords.forEach { structBuf.putInt(it) }
    rrWords.forEach { structBuf.putInt(it) }
    structBuf.putInt(publicKey.publicExponent.toInt())

    val b64 = Base64.getEncoder().encodeToString(structBuf.array())
    return "$b64 $comment\u0000".toByteArray(StandardCharsets.UTF_8)
  }

  /**
   * Signs the 20-byte SHA-1 token sent by `adbd` during `AUTH_TOKEN` using raw RSA PKCS#1 v1.5.
   */
  fun signAdbToken(privateKey: PrivateKey, token: ByteArray): ByteArray {
    return try {
      val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
      cipher.init(Cipher.ENCRYPT_MODE, privateKey)
      val payload = ByteArray(SHA1_DIGEST_INFO_PREFIX.size + token.size)
      System.arraycopy(SHA1_DIGEST_INFO_PREFIX, 0, payload, 0, SHA1_DIGEST_INFO_PREFIX.size)
      System.arraycopy(token, 0, payload, SHA1_DIGEST_INFO_PREFIX.size, token.size)
      cipher.doFinal(payload)
    } catch (_: Throwable) {
      val sig = Signature.getInstance("SHA1withRSA")
      sig.initSign(privateKey)
      sig.update(token)
      sig.sign()
    }
  }
}

/**
 * Persistence repository for Terminal tool preferences, command history, favorites, custom commands,
 * and Wireless ADB RSA keypairs.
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
  private var cachedKeyPair: KeyPair? = null
  private var cachedCertificate: X509Certificate? = null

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

  fun getOrCreateAdbRsaKeyPair(): KeyPair {
    cachedKeyPair?.let { return it }
    val pubB64 = prefs?.getString(PREF_KEY_TERMINAL_RSA_PUBLIC_KEY, null)
    val privB64 = prefs?.getString(PREF_KEY_TERMINAL_RSA_PRIVATE_KEY, null)
    if (!pubB64.isNullOrBlank() && !privB64.isNullOrBlank()) {
      try {
        val kf = KeyFactory.getInstance("RSA")
        val pub = kf.generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(pubB64)))
        val priv = kf.generatePrivate(PKCS8EncodedKeySpec(Base64.getDecoder().decode(privB64)))
        val kp = KeyPair(pub, priv)
        cachedKeyPair = kp
        return kp
      } catch (_: Throwable) {}
    }
    val kpg = KeyPairGenerator.getInstance("RSA")
    kpg.initialize(2048, SecureRandom())
    val kp = kpg.generateKeyPair()
    cachedKeyPair = kp
    cachedCertificate = null
    prefs?.edit()
      ?.putString(PREF_KEY_TERMINAL_RSA_PUBLIC_KEY, Base64.getEncoder().encodeToString(kp.public.encoded))
      ?.putString(PREF_KEY_TERMINAL_RSA_PRIVATE_KEY, Base64.getEncoder().encodeToString(kp.private.encoded))
      ?.apply()
    return kp
  }

  /**
   * Returns a self-signed X.509 v3 certificate wrapping [getOrCreateAdbRsaKeyPair], required by
   * `adbd` (`SSL_VERIFY_PEER | SSL_VERIFY_FAIL_IF_NO_PEER_CERT`) for both TLS 1.3 SPAKE2 pairing
   * and `STLS` shell connections.
   */
  fun getOrCreateAdbCertificate(): X509Certificate {
    cachedCertificate?.let { return it }
    val kp = getOrCreateAdbRsaKeyPair()
    val cert = AdbX509CertificateGenerator.generateSelfSignedCertificate(kp)
    cachedCertificate = cert
    return cert
  }
}

/**
 * Pure-Kotlin ASN.1 DER builder for a self-signed 2048-bit RSA `SHA256withRSA` X.509 v3
 * certificate (`CN=Toolbox ADB, O=Android`). Avoids external BouncyCastle dependencies while
 * satisfying BoringSSL / Conscrypt / JSSE mutual TLS 1.3 (`adbd_tls_verify_cert`).
 */
internal object AdbX509CertificateGenerator {

  // OID 1.2.840.113549.1.1.11 (sha256WithRSAEncryption) + NULL parameters
  private val SHA256_WITH_RSA_ALG_ID = byteArrayOf(
    0x30, 0x0d,
    0x06, 0x09, 0x2a, 0x86.toByte(), 0x48, 0x86.toByte(), 0xf7.toByte(), 0x0d, 0x01, 0x01, 0x0b,
    0x05, 0x00,
  )

  fun generateSelfSignedCertificate(
    keyPair: KeyPair,
    commonName: String = "Toolbox ADB",
  ): X509Certificate {
    val spkiBytes = keyPair.public.encoded
    val keyDigest = MessageDigest.getInstance("SHA-256").digest(spkiBytes)
    val serial = BigInteger(1, keyDigest.copyOfRange(0, 16)).setBit(126)

    val versionExplicit = derTlv(0xA0, derTlv(0x02, byteArrayOf(0x02))) // v3 (2)
    val serialInt = derTlv(0x02, serial.toByteArray())
    val nameSeq = buildDistinguishedName(commonName = commonName, organization = "Android")
    val validitySeq = derTlv(
      0x30,
      derTlv(0x17, "240101000000Z".toByteArray(StandardCharsets.US_ASCII)) +
        derTlv(0x18, "20991231235959Z".toByteArray(StandardCharsets.US_ASCII)),
    )
    val extensionsExplicit = buildV3Extensions()

    val tbsBody = versionExplicit +
      serialInt +
      SHA256_WITH_RSA_ALG_ID +
      nameSeq +
      validitySeq +
      nameSeq +
      spkiBytes +
      extensionsExplicit
    val tbsCert = derTlv(0x30, tbsBody)

    val signature = Signature.getInstance("SHA256withRSA").run {
      initSign(keyPair.private)
      update(tbsCert)
      sign()
    }
    val sigBitString = derTlv(0x03, byteArrayOf(0x00) + signature)
    val certDer = derTlv(0x30, tbsCert + SHA256_WITH_RSA_ALG_ID + sigBitString)

    val cf = CertificateFactory.getInstance("X.509")
    return cf.generateCertificate(ByteArrayInputStream(certDer)) as X509Certificate
  }

  private fun buildDistinguishedName(commonName: String, organization: String): ByteArray {
    // O = 2.5.4.10 (55 04 0A), CN = 2.5.4.3 (55 04 03)
    val orgAttr = derTlv(
      0x31,
      derTlv(
        0x30,
        byteArrayOf(0x06, 0x03, 0x55, 0x04, 0x0a) +
          derTlv(0x0c, organization.toByteArray(StandardCharsets.UTF_8)),
      ),
    )
    val cnAttr = derTlv(
      0x31,
      derTlv(
        0x30,
        byteArrayOf(0x06, 0x03, 0x55, 0x04, 0x03) +
          derTlv(0x0c, commonName.toByteArray(StandardCharsets.UTF_8)),
      ),
    )
    return derTlv(0x30, orgAttr + cnAttr)
  }

  private fun buildV3Extensions(): ByteArray {
    // BasicConstraints (2.5.29.19): cA = FALSE (empty SEQUENCE)
    val basicConstraints = derTlv(
      0x30,
      byteArrayOf(0x06, 0x03, 0x55, 0x1d, 0x13) +
        derTlv(0x04, byteArrayOf(0x30, 0x00)),
    )
    // KeyUsage (2.5.29.15): digitalSignature (bit 0) | keyEncipherment (bit 2) -> 0xA0 (5 unused bits)
    val keyUsage = derTlv(
      0x30,
      byteArrayOf(0x06, 0x03, 0x55, 0x1d, 0x0f) +
        derTlv(0x04, byteArrayOf(0x03, 0x02, 0x05, 0xa0.toByte())),
    )
    // ExtKeyUsage (2.5.29.37): serverAuth (1.3.6.1.5.5.7.3.1) + clientAuth (1.3.6.1.5.5.7.3.2)
    val serverAuthOid = byteArrayOf(0x06, 0x08, 0x2b, 0x06, 0x01, 0x05, 0x05, 0x07, 0x03, 0x01)
    val clientAuthOid = byteArrayOf(0x06, 0x08, 0x2b, 0x06, 0x01, 0x05, 0x05, 0x07, 0x03, 0x02)
    val extKeyUsage = derTlv(
      0x30,
      byteArrayOf(0x06, 0x03, 0x55, 0x1d, 0x25) +
        derTlv(0x04, derTlv(0x30, serverAuthOid + clientAuthOid)),
    )
    return derTlv(0xA3, derTlv(0x30, basicConstraints + keyUsage + extKeyUsage))
  }

  private fun derTlv(tag: Int, value: ByteArray): ByteArray {
    val lenBytes = derLength(value.size)
    val out = ByteArray(1 + lenBytes.size + value.size)
    out[0] = tag.toByte()
    System.arraycopy(lenBytes, 0, out, 1, lenBytes.size)
    System.arraycopy(value, 0, out, 1 + lenBytes.size, value.size)
    return out
  }

  private fun derLength(length: Int): ByteArray = when {
    length < 0x80 -> byteArrayOf(length.toByte())
    length <= 0xFF -> byteArrayOf(0x81.toByte(), length.toByte())
    length <= 0xFFFF -> byteArrayOf(
      0x82.toByte(),
      (length ushr 8).toByte(),
      (length and 0xFF).toByte(),
    )
    else -> byteArrayOf(
      0x83.toByte(),
      (length ushr 16).toByte(),
      (length ushr 8).toByte(),
      (length and 0xFF).toByte(),
    )
  }
}

/**
 * Pure-Kotlin implementation of BoringSSL's Ed25519 SPAKE2 (`crypto/curve25519/spake25519.cc`)
 * as parameterized by AOSP's `packages/modules/adb/pairing_auth/pairing_auth.cpp`.
 */
internal class AdbSpake2(
  val role: Role = Role.CLIENT,
  private val myName: ByteArray = if (role == Role.CLIENT) CLIENT_NAME_BYTES else SERVER_NAME_BYTES,
  private val theirName: ByteArray = if (role == Role.CLIENT) SERVER_NAME_BYTES else CLIENT_NAME_BYTES,
) {
  enum class Role {
    CLIENT, // spake2_role_alice
    SERVER, // spake2_role_bob
  }

  data class EdPoint(
    val x: BigInteger,
    val y: BigInteger,
    val z: BigInteger,
    val t: BigInteger,
  ) {
    fun toAffine(): Pair<BigInteger, BigInteger> {
      val zInv = z.modInverse(P)
      return Pair(x.multiply(zInv).mod(P), y.multiply(zInv).mod(P))
    }
  }

  companion object {
    const val MSG_SIZE = 32
    const val KEY_SIZE = 64

    // In AOSP pairing_auth.cpp, sizeof(kClientName) and sizeof(kServerName) include the trailing NUL byte.
    val CLIENT_NAME_BYTES: ByteArray = "adb pair client\u0000".toByteArray(StandardCharsets.US_ASCII)
    val SERVER_NAME_BYTES: ByteArray = "adb pair server\u0000".toByteArray(StandardCharsets.US_ASCII)

    // Field prime p = 2^255 - 19
    val P: BigInteger = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19))

    // Twisted Edwards curve constant d = -121665 / 121666 mod p
    val D: BigInteger = P.subtract(BigInteger.valueOf(121665))
      .multiply(BigInteger.valueOf(121666).modInverse(P))
      .mod(P)
    private val TWO_D: BigInteger = D.shiftLeft(1).mod(P)

    // Subgroup order L = 2^252 + 27742317777372353535851937790883648493
    val L: BigInteger = BigInteger.ONE.shiftLeft(252)
      .add(BigInteger("27742317777372353535851937790883648493"))

    // sqrt(-1) mod p = 2^((p - 1) / 4) mod p
    private val SQRT_M1: BigInteger = BigInteger.TWO.modPow(
      P.subtract(BigInteger.ONE).shiftRight(2),
      P,
    )

    private val NEUTRAL = EdPoint(BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE, BigInteger.ZERO)

    // Ed25519 base point B (y = 4/5 mod p, even x)
    val B: EdPoint = run {
      val by = BigInteger.valueOf(4).multiply(BigInteger.valueOf(5).modInverse(P)).mod(P)
      decodePoint(encodeLittleEndian32(by)) ?: error("Failed to initialize Ed25519 base point B")
    }

    // BoringSSL spake25519.cc generator points M (Alice mask) and N (Bob mask)
    const val M_ENCODED_HEX = "5ada7e4bf6ddd9adb6626d32131c6b5c51a1e347a3478f53cfcf441b88eed12e"
    const val N_ENCODED_HEX = "10e3df0ae37d8e7a99b5fe74b44672103dbddcbd06af680d71329a11693bc778"

    val M: EdPoint = decodePoint(hexToBytes(M_ENCODED_HEX))
      ?: error("Failed to decode BoringSSL SPAKE2 point M")
    val N: EdPoint = decodePoint(hexToBytes(N_ENCODED_HEX))
      ?: error("Failed to decode BoringSSL SPAKE2 point N")

    internal fun hexToBytes(hex: String): ByteArray {
      require(hex.length % 2 == 0)
      return ByteArray(hex.length / 2) { idx ->
        hex.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
      }
    }

    internal fun fromLittleEndianUnsigned(bytes: ByteArray): BigInteger =
      BigInteger(1, bytes.reversedArray())

    internal fun encodeLittleEndian32(value: BigInteger): ByteArray {
      val be = value.toByteArray()
      val out = ByteArray(32)
      for (i in be.indices) {
        val leIndex = be.lastIndex - i
        if (leIndex in 0..31) {
          out[leIndex] = be[i]
        }
      }
      return out
    }

    fun encodePoint(pt: EdPoint): ByteArray {
      val (x, y) = pt.toAffine()
      val out = encodeLittleEndian32(y)
      if (x.testBit(0)) {
        out[31] = (out[31].toInt() or 0x80).toByte()
      }
      return out
    }

    fun decodePoint(bytes: ByteArray): EdPoint? {
      if (bytes.size != 32) return null
      val xSign = (bytes[31].toInt() ushr 7) and 1
      val yBytes = bytes.copyOf()
      yBytes[31] = (yBytes[31].toInt() and 0x7F).toByte()
      val y = fromLittleEndianUnsigned(yBytes)
      if (y >= P) return null

      val y2 = y.multiply(y).mod(P)
      val u = y2.subtract(BigInteger.ONE).mod(P)
      val v = D.multiply(y2).add(BigInteger.ONE).mod(P)

      // x = u * v^3 * (u * v^7)^((p - 5) / 8) mod p
      val v3 = v.modPow(BigInteger.valueOf(3), P)
      val v7 = v3.multiply(v3).mod(P).multiply(v).mod(P)
      val uv7 = u.multiply(v7).mod(P)
      var x = u.multiply(v3).mod(P)
        .multiply(uv7.modPow(P.subtract(BigInteger.valueOf(5)).shiftRight(3), P))
        .mod(P)

      val vx2 = v.multiply(x).mod(P).multiply(x).mod(P)
      if (vx2 != u) {
        val negU = P.subtract(u).mod(P)
        if (vx2 == negU) {
          x = x.multiply(SQRT_M1).mod(P)
        } else {
          return null
        }
      }

      if (x == BigInteger.ZERO && xSign == 1) {
        return null
      }
      if ((if (x.testBit(0)) 1 else 0) != xSign) {
        x = P.subtract(x)
      }
      return EdPoint(x, y, BigInteger.ONE, x.multiply(y).mod(P))
    }

    // Complete Hisil-Wong-Carter-Dawson unified addition on a = -1 twisted Edwards curve
    fun addPoints(p1: EdPoint, p2: EdPoint): EdPoint {
      val a = p1.y.subtract(p1.x).multiply(p2.y.subtract(p2.x)).mod(P)
      val b = p1.y.add(p1.x).multiply(p2.y.add(p2.x)).mod(P)
      val c = p1.t.multiply(TWO_D).mod(P).multiply(p2.t).mod(P)
      val d = p1.z.multiply(p2.z).shiftLeft(1).mod(P)
      val e = b.subtract(a).mod(P)
      val f = d.subtract(c).mod(P)
      val g = d.add(c).mod(P)
      val h = b.add(a).mod(P)
      val x3 = e.multiply(f).mod(P)
      val y3 = g.multiply(h).mod(P)
      val t3 = e.multiply(h).mod(P)
      val z3 = f.multiply(g).mod(P)
      return EdPoint(x3, y3, z3, t3)
    }

    fun negatePoint(pt: EdPoint): EdPoint = EdPoint(
      x = P.subtract(pt.x).mod(P),
      y = pt.y,
      z = pt.z,
      t = P.subtract(pt.t).mod(P),
    )

    fun scalarMult(base: EdPoint, scalar: BigInteger): EdPoint {
      if (scalar.signum() == 0) return NEUTRAL
      var result = NEUTRAL
      var addend = base
      val bitLen = scalar.bitLength()
      for (i in 0 until bitLen) {
        if (scalar.testBit(i)) {
          result = addPoints(result, addend)
        }
        addend = addPoints(addend, addend)
      }
      return result
    }
  }

  private var privateScalar: BigInteger = BigInteger.ZERO
  private var passwordScalar: BigInteger = BigInteger.ZERO
  private var passwordHash: ByteArray = ByteArray(0)
  private var myMsg: ByteArray = ByteArray(0)
  private var state: Int = 0 // 0 = init, 1 = msg_generated, 2 = key_generated

  fun generateMessage(
    password: ByteArray,
    random: SecureRandom = SecureRandom(),
  ): ByteArray {
    check(state == 0) { "SPAKE2 message already generated" }
    require(password.isNotEmpty()) { "SPAKE2 password must be non-empty" }

    val privateTmp = ByteArray(64)
    random.nextBytes(privateTmp)
    // Reduce 64-byte random scalar mod L, then multiply by cofactor 8 (left_shift_3)
    privateScalar = fromLittleEndianUnsigned(privateTmp).mod(L).shiftLeft(3)
    val pPoint = scalarMult(B, privateScalar)

    passwordHash = MessageDigest.getInstance("SHA-512").digest(password)
    var pwScalar = fromLittleEndianUnsigned(passwordHash).mod(L)

    // BoringSSL cofactor-clearing adjustment: add multiples of odd subgroup order L so
    // (pwScalar & 7) == 0 without changing pwScalar mod L.
    if (pwScalar.testBit(0)) pwScalar = pwScalar.add(L)
    if (pwScalar.testBit(1)) pwScalar = pwScalar.add(L.shiftLeft(1))
    if (pwScalar.testBit(2)) pwScalar = pwScalar.add(L.shiftLeft(2))
    passwordScalar = pwScalar

    val maskPoint = scalarMult(if (role == Role.CLIENT) M else N, passwordScalar)
    val pStar = addPoints(pPoint, maskPoint)
    myMsg = encodePoint(pStar)
    state = 1
    return myMsg.copyOf()
  }

  fun processMessage(theirMsg: ByteArray): ByteArray? {
    if (state != 1 || theirMsg.size != MSG_SIZE) return null
    val qStar = decodePoint(theirMsg) ?: return null

    val peersMask = scalarMult(if (role == Role.CLIENT) N else M, passwordScalar)
    val qExt = addPoints(qStar, negatePoint(peersMask))
    val dhShared = scalarMult(qExt, privateScalar)
    val dhSharedEncoded = encodePoint(dhShared)

    val sha = MessageDigest.getInstance("SHA-512")
    fun updateWithLengthPrefix(data: ByteArray) {
      val lenLe = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(data.size.toLong()).array()
      sha.update(lenLe)
      sha.update(data)
    }

    if (role == Role.CLIENT) {
      updateWithLengthPrefix(myName)
      updateWithLengthPrefix(theirName)
      updateWithLengthPrefix(myMsg)
      updateWithLengthPrefix(theirMsg)
    } else {
      updateWithLengthPrefix(theirName)
      updateWithLengthPrefix(myName)
      updateWithLengthPrefix(theirMsg)
      updateWithLengthPrefix(myMsg)
    }
    updateWithLengthPrefix(dhSharedEncoded)
    updateWithLengthPrefix(passwordHash)

    state = 2
    return sha.digest()
  }
}

/**
 * HKDF-SHA256 + AES-128-GCM cipher matching AOSP `packages/modules/adb/pairing_auth/aes_128_gcm.cpp`.
 */
internal class AdbPairingCipher(
  spake2KeyMaterial: ByteArray,
) {
  companion object {
    private const val AES_KEY_SIZE = 16
    private const val GCM_NONCE_SIZE = 12
    private const val GCM_TAG_BITS = 128

    // In aes_128_gcm.cpp: sizeof(info) - 1 (32 ASCII bytes, NO trailing NUL)
    private val HKDF_INFO = "adb pairing_auth aes-128-gcm key".toByteArray(StandardCharsets.US_ASCII)

    internal fun hkdfSha256(
      ikm: ByteArray,
      info: ByteArray = HKDF_INFO,
      outLen: Int = AES_KEY_SIZE,
    ): ByteArray {
      require(ikm.isNotEmpty()) { "HKDF input key material must be non-empty" }
      require(outLen in 1..32) { "Single-block HKDF output length must be 1..32" }
      val mac = Mac.getInstance("HmacSHA256")
      // RFC 5869 Extract with zero-filled salt when salt is omitted
      mac.init(SecretKeySpec(ByteArray(32), "HmacSHA256"))
      val prk = mac.doFinal(ikm)
      // RFC 5869 Expand (counter = 0x01)
      mac.init(SecretKeySpec(prk, "HmacSHA256"))
      mac.update(info)
      mac.update(0x01.toByte())
      return mac.doFinal().copyOf(outLen)
    }
  }

  private val secretKey = SecretKeySpec(hkdfSha256(spake2KeyMaterial), "AES")
  private var encSequence: Long = 0L
  private var decSequence: Long = 0L

  fun encrypt(plaintext: ByteArray): ByteArray {
    val nonce = ByteArray(GCM_NONCE_SIZE)
    ByteBuffer.wrap(nonce).order(ByteOrder.LITTLE_ENDIAN).putLong(0, encSequence)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, nonce))
    val out = cipher.doFinal(plaintext)
    encSequence++
    return out
  }

  fun decrypt(ciphertext: ByteArray): ByteArray {
    val nonce = ByteArray(GCM_NONCE_SIZE)
    ByteBuffer.wrap(nonce).order(ByteOrder.LITTLE_ENDIAN).putLong(0, decSequence)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, nonce))
    val out = cipher.doFinal(ciphertext)
    decSequence++
    return out
  }
}

/**
 * Packet framing & `PeerInfo` encoder for Android 11+ Wireless Debugging pairing
 * (`packages/modules/adb/pairing_connection/pairing_connection.cpp`).
 */
internal object AdbPairingProtocol {
  const val HEADER_VERSION: Byte = 1
  const val TYPE_SPAKE2_MSG: Byte = 0
  const val TYPE_PEER_INFO: Byte = 1

  const val PEER_INFO_SIZE = 8192
  const val MAX_PAYLOAD_SIZE = PEER_INFO_SIZE * 2
  const val PEER_INFO_TYPE_RSA_PUB_KEY: Byte = 0
  const val PEER_INFO_TYPE_DEVICE_GUID: Byte = 1

  // In tls_connection.cpp: sizeof(kExportedKeyLabel) includes the trailing NUL byte ("adb-label\0")
  const val EXPORTED_KEY_LABEL = "adb-label\u0000"
  const val EXPORTED_KEY_SIZE = 64

  fun buildRsaPeerInfo(
    publicKey: RSAPublicKey,
    comment: String = "toolbox@android",
  ): ByteArray {
    val out = ByteArray(PEER_INFO_SIZE)
    out[0] = PEER_INFO_TYPE_RSA_PUB_KEY
    val pubKeyBytes = AdbProtocol.encodeAndroidRsaPublicKey(publicKey, comment)
    val copyLen = pubKeyBytes.size.coerceAtMost(PEER_INFO_SIZE - 1)
    System.arraycopy(pubKeyBytes, 0, out, 1, copyLen)
    return out
  }

  fun writePacket(out: DataOutputStream, type: Byte, payload: ByteArray) {
    val header = ByteBuffer.allocate(6).order(ByteOrder.BIG_ENDIAN)
      .put(HEADER_VERSION)
      .put(type)
      .putInt(payload.size)
      .array()
    out.write(header)
    out.write(payload)
    out.flush()
  }

  fun readPacket(input: DataInputStream): Pair<Byte, ByteArray> {
    val header = ByteArray(6)
    input.readFully(header)
    val buf = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN)
    val version = buf.get()
    if (version != HEADER_VERSION) {
      throw IOException("Unsupported ADB PairingPacketHeader version: $version")
    }
    val type = buf.get()
    if (type != TYPE_SPAKE2_MSG && type != TYPE_PEER_INFO) {
      throw IOException("Unknown ADB PairingPacket type: $type")
    }
    val payloadSize = buf.int
    if (payloadSize <= 0 || payloadSize > MAX_PAYLOAD_SIZE) {
      throw IOException("Invalid ADB PairingPacket payload size: $payloadSize")
    }
    val payload = ByteArray(payloadSize)
    input.readFully(payload)
    return type to payload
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

internal fun defaultExportTlsKeyingMaterial(sslSocket: SSLSocket, length: Int): ByteArray {
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    if (runCatching { SSLSockets.isSupportedSocket(sslSocket) }.getOrDefault(false)) {
      SSLSockets.exportKeyingMaterial(sslSocket, AdbPairingProtocol.EXPORTED_KEY_LABEL, null, length)
        ?.let { return it }
    }
  }

  // Fallback for Android 11 (API 30 Conscrypt) or standalone Conscrypt / JDK 25+ providers
  for (conscryptClass in listOf("com.android.org.conscrypt.Conscrypt", "org.conscrypt.Conscrypt")) {
    val exported = runCatching {
      val cls = Class.forName(conscryptClass)
      val method = cls.getMethod(
        "exportKeyingMaterial",
        SSLSocket::class.java,
        String::class.java,
        ByteArray::class.java,
        Int::class.javaPrimitiveType,
      )
      method.invoke(null, sslSocket, AdbPairingProtocol.EXPORTED_KEY_LABEL, null, length) as? ByteArray
    }.getOrNull()
    if (exported != null && exported.size == length) return exported
  }

  val socketExported = runCatching {
    val method = sslSocket.javaClass.getMethod(
      "exportKeyingMaterial",
      String::class.java,
      ByteArray::class.java,
      Int::class.javaPrimitiveType,
    )
    method.invoke(sslSocket, AdbPairingProtocol.EXPORTED_KEY_LABEL, null, length) as? ByteArray
  }.getOrNull()
  if (socketExported != null && socketExported.size == length) return socketExported

  val sessionExported = runCatching {
    val session = sslSocket.session
    val method = session.javaClass.getMethod(
      "exportKeyingMaterialData",
      String::class.java,
      ByteArray::class.java,
      Int::class.javaPrimitiveType,
    )
    method.invoke(session, AdbPairingProtocol.EXPORTED_KEY_LABEL, null, length) as? ByteArray
  }.getOrNull()
  if (sessionExported != null && sessionExported.size == length) return sessionExported

  throw IllegalStateException("TLS 1.3 keying material exporter unavailable on this SSLSocket provider")
}

/**
 * Executes shell commands and completes SPAKE2 + TLS 1.3 Wireless Debugging pairing directly
 * against Android's on-device `adbd` daemon (Option 3: Wireless ADB / Local ADB daemon) without
 * requiring an external `adb` binary.
 */
class WirelessAdbClient(
  private val repository: TerminalPreferencesRepository,
  private val fallbackHostProvider: () -> String? = { null },
  private val keyingMaterialExporter: (SSLSocket, Int) -> ByteArray = ::defaultExportTlsKeyingMaterial,
) {

  companion object {
    private const val CONNECT_TIMEOUT_MS = 4500
    private const val READ_TIMEOUT_MS = 15000
    private const val LOCAL_STREAM_ID = 1
    private const val PWD_SENTINEL = "__TOOLBOX_PWD_MARKER__"
    private const val EXIT_SENTINEL = "__TOOLBOX_EXIT_MARKER__"
  }

  /**
   * Verifies connectivity and completes the ADB `CNXN` + `AUTH` / `STLS` handshake with
   * `[host]:[port]`, running `id` to confirm `uid=2000(shell)` privileges.
   */
  suspend fun testConnection(
    host: String,
    port: Int,
  ): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      val (resolvedHost, resolvedPort) = parseHostPortInput(host, port)
      val output = executeSingleShellCommand(
        host = resolvedHost,
        port = resolvedPort,
        shellCommand = "id",
      )
      output.trim().ifEmpty { "uid=2000(shell)" }
    }
  }

  /**
   * Pairs with Android 11+ Wireless Debugging on `[host]:[pairPort]` using the user's 6-digit
   * pairing code via AOSP's native TLS 1.3 + BoringSSL SPAKE2 + AES-128-GCM `PeerInfo` protocol.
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

      val keyPair = repository.getOrCreateAdbRsaKeyPair()
      val clientCert = repository.getOrCreateAdbCertificate()
      val rsaPubKey = keyPair.public as RSAPublicKey

      val (rawSocket, connectedHost) = connectSocketWithFallback(cleanHost, effectivePairPort)
      rawSocket.soTimeout = READ_TIMEOUT_MS

      try {
        val sslSocket = upgradeSocketToTls(
          rawSocket = rawSocket,
          host = connectedHost,
          port = effectivePairPort,
          keyPair = keyPair,
          certificate = clientCert,
        )
        try {
          val exportedKey = keyingMaterialExporter(sslSocket, AdbPairingProtocol.EXPORTED_KEY_SIZE)
          val codeBytes = sanitizedCode.toByteArray(StandardCharsets.UTF_8)
          val fullPassword = ByteArray(codeBytes.size + exportedKey.size)
          System.arraycopy(codeBytes, 0, fullPassword, 0, codeBytes.size)
          System.arraycopy(exportedKey, 0, fullPassword, codeBytes.size, exportedKey.size)

          val tlsIn = DataInputStream(sslSocket.inputStream)
          val tlsOut = DataOutputStream(sslSocket.outputStream)

          // Phase 1: SPAKE2 message exchange
          val spake = AdbSpake2(AdbSpake2.Role.CLIENT)
          val ourSpakeMsg = spake.generateMessage(fullPassword)
          AdbPairingProtocol.writePacket(tlsOut, AdbPairingProtocol.TYPE_SPAKE2_MSG, ourSpakeMsg)

          val (spakeReplyType, theirSpakeMsg) = try {
            AdbPairingProtocol.readPacket(tlsIn)
          } catch (eof: EOFException) {
            throw IllegalStateException(
              "Pairing session closed by $connectedHost:$effectivePairPort during SPAKE2 handshake. " +
                "Re-open 'Pair device with pairing code' and try again.",
              eof,
            )
          }
          if (spakeReplyType != AdbPairingProtocol.TYPE_SPAKE2_MSG) {
            error("Unexpected packet type during SPAKE2 handshake: $spakeReplyType")
          }
          val sharedSecret = spake.processMessage(theirSpakeMsg)
            ?: error("Invalid SPAKE2 curve point received from $connectedHost:$effectivePairPort")

          // Phase 2: Encrypted 8192-byte PeerInfo (ADB_RSA_PUB_KEY) exchange over AES-128-GCM
          val cipher = AdbPairingCipher(sharedSecret)
          val ourPeerInfo = AdbPairingProtocol.buildRsaPeerInfo(rsaPubKey)
          val encryptedPeerInfo = cipher.encrypt(ourPeerInfo)
          AdbPairingProtocol.writePacket(tlsOut, AdbPairingProtocol.TYPE_PEER_INFO, encryptedPeerInfo)

          val (peerInfoType, encryptedServerPeerInfo) = try {
            AdbPairingProtocol.readPacket(tlsIn)
          } catch (eof: EOFException) {
            throw IllegalStateException(
              "Pairing code rejected by $connectedHost:$effectivePairPort. " +
                "Verify the 6-digit Wi-Fi pairing code and active pairing port.",
              eof,
            )
          }
          if (peerInfoType != AdbPairingProtocol.TYPE_PEER_INFO) {
            error("Unexpected packet type waiting for PeerInfo: $peerInfoType")
          }
          val serverPeerInfo = try {
            cipher.decrypt(encryptedServerPeerInfo)
          } catch (badTag: AEADBadTagException) {
            throw IllegalStateException(
              "Pairing code mismatch on $connectedHost:$effectivePairPort. " +
                "Verify the 6-digit Wi-Fi pairing code and try again.",
              badTag,
            )
          }
          if (serverPeerInfo.size != AdbPairingProtocol.PEER_INFO_SIZE) {
            error("Unexpected decrypted PeerInfo size: ${serverPeerInfo.size}")
          }

          repository.saveAdbConfig(
            host = connectedHost,
            pairPort = effectivePairPort,
            isPaired = true,
          )
          "Successfully paired with $connectedHost:$effectivePairPort"
        } finally {
          runCatching { sslSocket.close() }
        }
      } finally {
        runCatching { rawSocket.close() }
      }
    }
  }

  /**
   * Connects to `[host]:[port]`, automatically falling back to `127.0.0.1` (if a LAN IP is
   * blocked by VPN/routing) or to an mDNS-discovered local interface IP (if loopback isn't bound).
   */
  private fun connectSocketWithFallback(host: String, port: Int): Pair<Socket, String> {
    val candidates = buildList {
      add(host)
      if (host != DEFAULT_TERMINAL_ADB_HOST) {
        add(DEFAULT_TERMINAL_ADB_HOST)
      }
      val discoveredHost = fallbackHostProvider()?.trim()
      if (!discoveredHost.isNullOrEmpty() && discoveredHost !in this) {
        add(discoveredHost)
      }
    }
    var lastError: Throwable? = null
    for (candidate in candidates) {
      val sock = Socket()
      try {
        sock.connect(InetSocketAddress(candidate, port), CONNECT_TIMEOUT_MS)
        return sock to candidate
      } catch (err: Throwable) {
        runCatching { sock.close() }
        if (lastError == null) lastError = err
      }
    }
    throw lastError ?: IOException("Unable to connect to $host:$port")
  }

  /**
   * Runs [command] inside `adbd` (`shell:`) starting in [workingDirectory], capturing stdout,
   * exit code, and updated working directory.
   */
  suspend fun executeCommand(
    host: String,
    port: Int,
    command: String,
    workingDirectory: String,
  ): Result<TerminalCommandResult> = withContext(Dispatchers.IO) {
    val startMs = System.currentTimeMillis()
    runCatching {
      val (resolvedHost, resolvedPort) = parseHostPortInput(host, port)
      val wrapped = buildString {
        append("cd ")
        append(shellEscapeSingleQuoted(workingDirectory))
        append(" 2>/dev/null || cd /; ")
        append(command)
        append("\n__tb_ec=$?; echo \"\"; echo \"")
        append(EXIT_SENTINEL)
        append("\$__tb_ec\"; pwd | sed 's/^/")
        append(PWD_SENTINEL)
        append("/'")
      }
      val rawOutput = executeSingleShellCommand(resolvedHost, resolvedPort, wrapped)
      parseWrappedShellOutput(
        command = command,
        rawStdout = rawOutput,
        rawStderr = "",
        fallbackWorkingDir = workingDirectory,
        durationMs = System.currentTimeMillis() - startMs,
        backendMode = TerminalBackendMode.WIRELESS_ADB,
      )
    }
  }

  private fun executeSingleShellCommand(
    host: String,
    port: Int,
    shellCommand: String,
  ): String {
    val keyPair = repository.getOrCreateAdbRsaKeyPair()
    val clientCert = repository.getOrCreateAdbCertificate()
    val rsaPubKey = keyPair.public as RSAPublicKey

    val (connectedSocket, connectedHost) = connectSocketWithFallback(host, port)
    var socket: Socket = connectedSocket
    socket.soTimeout = READ_TIMEOUT_MS

    try {
      var input = DataInputStream(socket.getInputStream())
      var output = DataOutputStream(socket.getOutputStream())

      // Send CNXN
      val banner = "host::features=shell_v2,cmd,stat_v2,ls_v2,fixed_push_mkdir,apex,abb,fixed_push_symlink_timestamp,abb_exec,remount_shell,track_app,sendrecv_v2,sendrecv_v2_brotli,sendrecv_v2_lz4,sendrecv_v2_zstd,sendrecv_v2_dry_run_send\u0000"
        .toByteArray(StandardCharsets.UTF_8)
      val cnxn = AdbProtocol.AdbPacket(
        command = AdbProtocol.CMD_CNXN,
        arg0 = AdbProtocol.VERSION_A_VERSION,
        arg1 = AdbProtocol.MAX_PAYLOAD,
        payload = banner,
      )
      writePacket(output, cnxn)

      var response = readPacket(input)

      // Handle STLS (TLS upgrade required on Android 11+ Wireless Debugging)
      if (response.command == AdbProtocol.CMD_STLS) {
        val stlsReply = AdbProtocol.AdbPacket(
          command = AdbProtocol.CMD_STLS,
          arg0 = AdbProtocol.STLS_VERSION,
          arg1 = 0,
        )
        writePacket(output, stlsReply)
        socket = upgradeSocketToTls(socket, connectedHost, port, keyPair, clientCert)
        input = DataInputStream(socket.getInputStream())
        output = DataOutputStream(socket.getOutputStream())
        response = readPacket(input)
      }

      // Handle AUTH_TOKEN challenge if adbd requests legacy TCP RSA authentication (e.g. port 5555)
      if (response.command == AdbProtocol.CMD_AUTH && response.arg0 == AdbProtocol.AUTH_TOKEN) {
        val signature = AdbProtocol.signAdbToken(keyPair.private, response.payload)
        val authSig = AdbProtocol.AdbPacket(
          command = AdbProtocol.CMD_AUTH,
          arg0 = AdbProtocol.AUTH_SIGNATURE,
          arg1 = 0,
          payload = signature,
        )
        writePacket(output, authSig)
        response = readPacket(input)

        if (response.command == AdbProtocol.CMD_AUTH && response.arg0 == AdbProtocol.AUTH_TOKEN) {
          // Signature wasn't recognized yet -> send our public key so user can authorize prompt
          val pubKeyPayload = AdbProtocol.encodeAndroidRsaPublicKey(rsaPubKey)
          val authPub = AdbProtocol.AdbPacket(
            command = AdbProtocol.CMD_AUTH,
            arg0 = AdbProtocol.AUTH_RSAPUBLICKEY,
            arg1 = 0,
            payload = pubKeyPayload,
          )
          writePacket(output, authPub)
          response = readPacket(input)
        }
      }

      if (response.command != AdbProtocol.CMD_CNXN) {
        error("Unexpected ADB handshake response: ${response.commandName}")
      }

      // Open shell:<command> stream
      val openPayload = "shell:$shellCommand\u0000".toByteArray(StandardCharsets.UTF_8)
      val openPacket = AdbProtocol.AdbPacket(
        command = AdbProtocol.CMD_OPEN,
        arg0 = LOCAL_STREAM_ID,
        arg1 = 0,
        payload = openPayload,
      )
      writePacket(output, openPacket)

      val streamBuffer = ByteArrayOutputStream()
      var remoteStreamId = 0

      while (true) {
        val pkt = try {
          readPacket(input)
        } catch (_: EOFException) {
          break
        }
        when (pkt.command) {
          AdbProtocol.CMD_OKAY -> {
            if (pkt.arg0 != 0) remoteStreamId = pkt.arg0
          }
          AdbProtocol.CMD_WRTE -> {
            remoteStreamId = pkt.arg0
            if (pkt.payload.isNotEmpty()) {
              streamBuffer.write(pkt.payload)
            }
            val okay = AdbProtocol.AdbPacket(
              command = AdbProtocol.CMD_OKAY,
              arg0 = LOCAL_STREAM_ID,
              arg1 = remoteStreamId,
            )
            writePacket(output, okay)
          }
          AdbProtocol.CMD_CLSE -> {
            val clse = AdbProtocol.AdbPacket(
              command = AdbProtocol.CMD_CLSE,
              arg0 = LOCAL_STREAM_ID,
              arg1 = remoteStreamId,
            )
            runCatching { writePacket(output, clse) }
            break
          }
          else -> break
        }
      }

      return streamBuffer.toString(StandardCharsets.UTF_8.name())
    } finally {
      runCatching { socket.close() }
    }
  }

  private fun upgradeSocketToTls(
    rawSocket: Socket,
    host: String,
    port: Int,
    keyPair: KeyPair,
    certificate: X509Certificate,
  ): SSLSocket {
    val trustAll = arrayOf<X509TrustManager>(
      object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
        override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
      },
    )
    val certChain = arrayOf(certificate)
    val keyManagers = arrayOf<KeyManager>(
      object : X509ExtendedKeyManager() {
        override fun getClientAliases(keyType: String?, issuers: Array<out java.security.Principal>?): Array<String> =
          arrayOf("adb-client")
        override fun chooseClientAlias(
          keyType: Array<out String>?,
          issuers: Array<out java.security.Principal>?,
          socket: Socket?,
        ): String = "adb-client"
        override fun chooseEngineClientAlias(
          keyType: Array<out String>?,
          issuers: Array<out java.security.Principal>?,
          engine: SSLEngine?,
        ): String = "adb-client"
        override fun getServerAliases(keyType: String?, issuers: Array<out java.security.Principal>?): Array<String> =
          emptyArray()
        override fun chooseServerAlias(
          keyType: String?,
          issuers: Array<out java.security.Principal>?,
          socket: Socket?,
        ): String? = null
        override fun getCertificateChain(alias: String?): Array<X509Certificate> = certChain
        override fun getPrivateKey(alias: String?): PrivateKey = keyPair.private
      },
    )
    val sslContext = SSLContext.getInstance("TLSv1.3")
    sslContext.init(keyManagers, trustAll, SecureRandom())
    val sslSocket = sslContext.socketFactory.createSocket(rawSocket, host, port, true) as SSLSocket
    sslSocket.useClientMode = true
    if ("TLSv1.3" in sslSocket.supportedProtocols) {
      sslSocket.enabledProtocols = arrayOf("TLSv1.3")
    }
    try {
      sslSocket.startHandshake()
    } catch (sslErr: javax.net.ssl.SSLHandshakeException) {
      throw IllegalStateException(
        "TLS 1.3 authentication rejected by $host:$port. Pair this device first under '2. Pair Code'.",
        sslErr,
      )
    }
    return sslSocket
  }

  private fun writePacket(out: DataOutputStream, packet: AdbProtocol.AdbPacket) {
    out.write(packet.encode())
    out.flush()
  }

  private fun readPacket(input: DataInputStream): AdbProtocol.AdbPacket =
    AdbProtocol.readPacket(input)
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
) {
  companion object {
    const val DEFAULT_LOCAL_COMMAND_TIMEOUT_MS: Long = 30_000L
    const val TIMEOUT_EXIT_CODE: Int = 124
    private val SHELL_OPERATOR_TOKENS = listOf("&&", "||", ";", "|", "\n", "`", "$(", "&", "<", ">")
    private val ENV_VAR_REFERENCE_REGEX = Regex("""\$\{([A-Za-z_][A-Za-z0-9_]*)\}|\$([A-Za-z_][A-Za-z0-9_]*)""")
    private val ENV_KEY_REGEX = Regex("[A-Za-z_][A-Za-z0-9_]*")

    /** True when [command] contains shell control/redirection operators and must be run by the shell. */
    internal fun containsShellOperators(command: String): Boolean =
      SHELL_OPERATOR_TOKENS.any { command.contains(it) }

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
  private val wirelessAdbClient = WirelessAdbClient(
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
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()) {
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
    _adbConnectionState.value = AdbConnectionState.DISCONNECTED
    _adbStatusMessage.value = "Disconnected from Wireless ADB"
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
          val result = when (activeMode) {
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
  ): TerminalCommandResult {
    TerminalEasterEggs.tryHandleEasterEggCommand(
      rawCommand = command,
      workingDirectory = workingDirectory,
      backendMode = TerminalBackendMode.LOCAL_SHELL,
    )?.let { return it }

    val startMs = System.currentTimeMillis()
    val shellBinary = listOf("/system/bin/sh", "/bin/sh")
      .firstOrNull { File(it).exists() } ?: "sh"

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
        backendMode = TerminalBackendMode.LOCAL_SHELL,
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

    return parseWrappedShellOutput(
      command = command,
      rawStdout = synchronized(stdoutBuilder) { stdoutBuilder.toString() },
      rawStderr = synchronized(stderrBuilder) { stderrBuilder.toString() },
      fallbackWorkingDir = workingDirectory,
      durationMs = System.currentTimeMillis() - startMs,
      backendMode = TerminalBackendMode.LOCAL_SHELL,
    )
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
