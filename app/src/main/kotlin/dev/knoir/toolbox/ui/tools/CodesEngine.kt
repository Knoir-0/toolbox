package dev.knoir.toolbox.ui.tools

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

/**
 * Top-level tabs in the standalone Codes tool.
 */
enum class CodesTab(
  val displayName: String,
) {
  CREATE("Create"),
  SAVED("Saved"),
}

/**
 * Structured payload templates available when generating a QR code.
 */
enum class QrPayloadTemplate(
  val displayName: String,
) {
  TEXT_URL("Text / URL"),
  WIFI("Wi-Fi"),
  CONTACT("Contact"),
  EMAIL("Email"),
  PHONE("Phone"),
  SMS("SMS"),
}

/**
 * Wi-Fi security type for QR code Wi-Fi templates.
 */
enum class QrWifiSecurity(
  val displayName: String,
  val qrToken: String,
) {
  WPA("WPA / WPA2", "WPA"),
  WEP("WEP", "WEP"),
  NONE("Open", "nopass"),
}

/**
 * Filter chips for browsing saved QR codes and barcodes.
 */
enum class SavedCodesFilter(
  val displayName: String,
) {
  ALL("All"),
  FAVORITES("Favorites"),
  TWO_D("2D Codes"),
  ONE_D("Barcodes"),
}

/**
 * A user-saved QR code or barcode entry persisted by [CodesEngine].
 */
data class SavedCodeItem(
  val id: String = UUID.randomUUID().toString(),
  val label: String,
  val content: String,
  val format: CameraBarcodeFormat,
  val createdAtMs: Long = System.currentTimeMillis(),
  val isFavorite: Boolean = false,
)

/**
 * Pure-logic engine and SharedPreferences persistence repository for the standalone **Codes** tool.
 */
object CodesEngine {
  private const val PREFS_NAME = "toolbox_codes_prefs"
  private const val KEY_SAVED_CODES_JSON = "saved_codes_json"

  /**
   * Escapes special delimiter characters in ZXing `WIFI:` fields (`\`, `;`, `,`, `:`, `"`).
   */
  fun escapeWifiField(value: String): String {
    if (value.isEmpty()) return ""
    val sb = StringBuilder(value.length + 4)
    for (ch in value) {
      if (ch == '\\' || ch == ';' || ch == ',' || ch == ':' || ch == '"') {
        sb.append('\\')
      }
      sb.append(ch)
    }
    return sb.toString()
  }

  /**
   * Builds a standard `WIFI:` QR payload string.
   */
  fun buildWifiQrPayload(
    ssid: String,
    password: String,
    security: QrWifiSecurity = QrWifiSecurity.WPA,
    hidden: Boolean = false,
  ): String {
    val cleanSsid = ssid.trim()
    if (cleanSsid.isEmpty()) return ""
    val escSsid = escapeWifiField(cleanSsid)
    val escPass = if (security == QrWifiSecurity.NONE) "" else escapeWifiField(password)
    val hiddenPart = if (hidden) "H:true;" else ""
    return "WIFI:T:${security.qrToken};S:$escSsid;P:$escPass;$hiddenPart;"
  }

  /**
   * Builds a vCard 3.0 QR payload string.
   */
  fun buildContactQrPayload(
    fullName: String,
    phone: String = "",
    email: String = "",
    organization: String = "",
  ): String {
    val cleanName = fullName.trim()
    if (cleanName.isEmpty() && phone.isBlank() && email.isBlank() && organization.isBlank()) {
      return ""
    }
    val lines = mutableListOf(
      "BEGIN:VCARD",
      "VERSION:3.0",
    )
    if (cleanName.isNotEmpty()) lines.add("FN:$cleanName")
    if (organization.isNotBlank()) lines.add("ORG:${organization.trim()}")
    if (phone.isNotBlank()) lines.add("TEL:${phone.trim()}")
    if (email.isNotBlank()) lines.add("EMAIL:${email.trim()}")
    lines.add("END:VCARD")
    return lines.joinToString("\n")
  }

  /**
   * Builds a `mailto:` QR payload string.
   */
  fun buildEmailQrPayload(
    address: String,
    subject: String = "",
    body: String = "",
  ): String {
    val cleanAddr = address.trim()
    if (cleanAddr.isEmpty()) return ""
    val queryParts = mutableListOf<String>()
    if (subject.isNotBlank()) {
      queryParts.add("subject=${Uri.encode(subject.trim())}")
    }
    if (body.isNotBlank()) {
      queryParts.add("body=${Uri.encode(body.trim())}")
    }
    return if (queryParts.isEmpty()) {
      "mailto:$cleanAddr"
    } else {
      "mailto:$cleanAddr?${queryParts.joinToString("&")}"
    }
  }

  /**
   * Builds a `tel:` QR payload string.
   */
  fun buildPhoneQrPayload(number: String): String {
    val clean = number.trim()
    return if (clean.isEmpty()) "" else "tel:$clean"
  }

  /**
   * Builds an `SMSTO:` QR payload string.
   */
  fun buildSmsQrPayload(
    number: String,
    message: String = "",
  ): String {
    val cleanNumber = number.trim()
    if (cleanNumber.isEmpty()) return ""
    return if (message.isBlank()) {
      "SMSTO:$cleanNumber"
    } else {
      "SMSTO:$cleanNumber:${message.trim()}"
    }
  }

  /**
   * Derives a concise default display label for a code payload when the user didn't enter one.
   */
  fun suggestDefaultLabel(
    content: String,
    format: CameraBarcodeFormat,
  ): String {
    val analyzed = CameraEngine.analyzeScannedPayload(
      rawValue = content,
      format = format,
    )
    return analyzed.title.ifBlank { format.displayName }.take(48)
  }

  /**
   * Filters and sorts [items] by [filter] and optional [query], pinning favorites first.
   */
  fun filterSavedCodes(
    items: List<SavedCodeItem>,
    filter: SavedCodesFilter = SavedCodesFilter.ALL,
    query: String = "",
  ): List<SavedCodeItem> {
    val trimmedQuery = query.trim().lowercase()
    return items
      .filter { item ->
        when (filter) {
          SavedCodesFilter.ALL -> true
          SavedCodesFilter.FAVORITES -> item.isFavorite
          SavedCodesFilter.TWO_D -> item.format.is2D
          SavedCodesFilter.ONE_D -> !item.format.is2D
        }
      }
      .filter { item ->
        if (trimmedQuery.isEmpty()) {
          true
        } else {
          item.label.lowercase().contains(trimmedQuery) ||
            item.content.lowercase().contains(trimmedQuery) ||
            item.format.displayName.lowercase().contains(trimmedQuery) ||
            item.format.shortBadge.lowercase().contains(trimmedQuery)
        }
      }
      .sortedWith(
        compareByDescending<SavedCodeItem> { it.isFavorite }
          .thenByDescending { it.createdAtMs }
      )
  }

  fun serializeSavedCodes(items: List<SavedCodeItem>): String {
    val array = JSONArray()
    for (item in items) {
      val obj = JSONObject().apply {
        put("id", item.id)
        put("label", item.label)
        put("content", item.content)
        put("format", item.format.name)
        put("createdAtMs", item.createdAtMs)
        put("isFavorite", item.isFavorite)
      }
      array.put(obj)
    }
    return array.toString()
  }

  fun deserializeSavedCodes(rawJson: String?): List<SavedCodeItem> {
    if (rawJson.isNullOrBlank()) return emptyList()
    return try {
      val array = JSONArray(rawJson)
      val out = mutableListOf<SavedCodeItem>()
      for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        val content = obj.optString("content", "")
        if (content.isBlank()) continue
        val format = CameraBarcodeFormat.fromNameOrDefault(obj.optString("format"))
        val label = obj.optString("label", "").ifBlank { suggestDefaultLabel(content, format) }
        out.add(
          SavedCodeItem(
            id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() },
            label = label,
            content = content,
            format = format,
            createdAtMs = obj.optLong("createdAtMs", 0L),
            isFavorite = obj.optBoolean("isFavorite", false),
          )
        )
      }
      out
    } catch (_: Throwable) {
      emptyList()
    }
  }

  fun loadSavedCodes(context: Context): List<SavedCodeItem> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return deserializeSavedCodes(prefs.getString(KEY_SAVED_CODES_JSON, null))
  }

  private fun persistSavedCodes(context: Context, items: List<SavedCodeItem>) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(KEY_SAVED_CODES_JSON, serializeSavedCodes(items)).apply()
  }

  fun saveCode(
    context: Context,
    label: String,
    content: String,
    format: CameraBarcodeFormat,
  ): List<SavedCodeItem> {
    val existing = loadSavedCodes(context).toMutableList()
    val cleanLabel = label.trim().ifBlank { suggestDefaultLabel(content, format) }
    val existingIdx = existing.indexOfFirst { it.content == content && it.format == format }
    if (existingIdx >= 0) {
      val prev = existing[existingIdx]
      existing[existingIdx] = prev.copy(
        label = cleanLabel,
        createdAtMs = System.currentTimeMillis(),
      )
    } else {
      existing.add(
        0,
        SavedCodeItem(
          label = cleanLabel,
          content = content,
          format = format,
          createdAtMs = System.currentTimeMillis(),
          isFavorite = false,
        ),
      )
    }
    persistSavedCodes(context, existing)
    return existing
  }

  fun toggleFavorite(context: Context, id: String): List<SavedCodeItem> {
    val updated = loadSavedCodes(context).map { item ->
      if (item.id == id) item.copy(isFavorite = !item.isFavorite) else item
    }
    persistSavedCodes(context, updated)
    return updated
  }

  fun deleteCode(context: Context, id: String): List<SavedCodeItem> {
    val updated = loadSavedCodes(context).filterNot { it.id == id }
    persistSavedCodes(context, updated)
    return updated
  }

  fun defaultCodesOutputDirectory(context: Context): File {
    return CameraEngine.getDefaultCameraDirectory(context)
  }
}
