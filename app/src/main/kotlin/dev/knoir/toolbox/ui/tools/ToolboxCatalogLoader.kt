package dev.knoir.toolbox.ui.tools

import kotlinx.serialization.json.Json

/**
 * Shared `kotlinx.serialization` JSON configuration and classpath resource loader for Toolbox
 * static catalogs (`src/main/resources/catalogs/`).
 *
 * Loading from JVM classpath resources works identically on Android (packaged into the APK) and
 * in local JVM unit tests without requiring an Android `Context`.
 */
object ToolboxCatalogLoader {
  val json: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
  }

  inline fun <reified T> loadJsonResource(resourcePath: String): T {
    val stream = ToolboxCatalogLoader::class.java.classLoader?.getResourceAsStream(resourcePath)
      ?: error("Missing bundled catalog resource: $resourcePath")
    val raw = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    return json.decodeFromString(raw)
  }
}
