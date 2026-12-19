package dev.knoir.toolbox.ui.main

import android.content.Context
import android.content.Intent
import android.os.Build
import java.io.File

/**
 * Extracts an incoming external `content://` or `file://` [android.net.Uri] from an `ACTION_VIEW`,
 * `ACTION_EDIT`, or `ACTION_SEND` [Intent], or `null` if the intent does not carry an external file URI.
 */
fun parseIncomingExternalUri(intent: Intent?): android.net.Uri? {
  if (intent == null) return null
  val data = intent.data
  if (data != null && (
      data.scheme.equals("content", ignoreCase = true) ||
        data.scheme.equals("file", ignoreCase = true)
      )
  ) {
    return data
  }
  @Suppress("DEPRECATION")
  val streamUri = intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM)
  if (streamUri != null && (
      streamUri.scheme.equals("content", ignoreCase = true) ||
        streamUri.scheme.equals("file", ignoreCase = true)
      )
  ) {
    return streamUri
  }
  val clipUri = intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
  if (clipUri != null && (
      clipUri.scheme.equals("content", ignoreCase = true) ||
        clipUri.scheme.equals("file", ignoreCase = true)
      )
  ) {
    return clipUri
  }
  return null
}

internal fun isProtectedAppPrivateFile(
  file: File,
  appDataDirs: List<File>,
): Boolean {
  if (appDataDirs.isEmpty()) return false
  val protectedSubdirs = listOf("shared_prefs", "databases")
  val candidatePaths = buildSet {
    add(file.absoluteFile.normalize().path)
    try {
      add(file.canonicalFile.path)
    } catch (_: Throwable) {}
  }
  for (dataDir in appDataDirs) {
    for (sub in protectedSubdirs) {
      val blockedDir = File(dataDir, sub)
      val blockedPaths = buildSet {
        add(blockedDir.absoluteFile.normalize().path)
        try {
          add(blockedDir.canonicalFile.path)
        } catch (_: Throwable) {}
      }
      for (cPath in candidatePaths) {
        for (bPath in blockedPaths) {
          if (cPath == bPath || cPath.startsWith(if (bPath == "/") "/" else bPath + File.separator)) {
            return true
          }
        }
      }
    }
  }
  return false
}

private fun resolveAppPrivateDataDirs(context: Context): List<File> {
  val dirs = LinkedHashSet<File>()
  try {
    context.applicationInfo?.dataDir?.takeIf { it.isNotBlank() }?.let { dirs.add(File(it)) }
  } catch (_: Throwable) {}
  try {
    context.filesDir?.parentFile?.let { dirs.add(it) }
  } catch (_: Throwable) {}
  try {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      context.dataDir?.let { dirs.add(it) }
    }
  } catch (_: Throwable) {}
  return dirs.toList()
}

/**
 * Resolves an incoming [File] (or directory) from an Android system "Open with..." / edit / share
 * [Intent] (or [EXTRA_INITIAL_FILE_PATH]), copying `content://` streams to a temporary cache file
 * when the underlying real storage path cannot be accessed directly.
 */
fun resolveIncomingIntentFile(
  context: Context,
  intent: Intent?,
): File? {
  if (intent == null) return null
  val appDataDirs = resolveAppPrivateDataDirs(context)
  val rawExtra = intent.getStringExtra(EXTRA_INITIAL_FILE_PATH)
    ?.trim()
    ?.takeIf { it.isNotEmpty() }
  if (rawExtra != null) {
    val extraFile = File(rawExtra)
    if (isProtectedAppPrivateFile(extraFile, appDataDirs)) return null
    if (extraFile.exists() && extraFile.canRead()) return extraFile
  }

  val uri = parseIncomingExternalUri(intent) ?: return null
  try {
    if ("file".equals(uri.scheme, ignoreCase = true)) {
      val path = uri.path
      if (!path.isNullOrBlank()) {
        val f = File(path)
        if (isProtectedAppPrivateFile(f, appDataDirs)) return null
        if (f.exists() && f.canRead()) return f
      }
    }
    val expectedProviderAuthority = try {
      "${context.packageName}.fileprovider"
    } catch (_: Throwable) {
      null
    }
    if (!expectedProviderAuthority.isNullOrBlank() && uri.authority == expectedProviderAuthority) {
      val providerFile = dev.knoir.toolbox.ui.tools.ToolboxFileProvider.resolveFileFromUri(context, uri)
        ?: return null
      if (isProtectedAppPrivateFile(providerFile, appDataDirs)) return null
      if (providerFile.exists() && providerFile.canRead()) return providerFile
    } else {
      dev.knoir.toolbox.ui.tools.ToolboxFileProvider.resolveFileFromUri(context, uri)?.let { providerFile ->
        if (isProtectedAppPrivateFile(providerFile, appDataDirs)) return null
        if (providerFile.exists() && providerFile.canRead()) return providerFile
      }
    }
    if (android.provider.DocumentsContract.isDocumentUri(context, uri) &&
      uri.authority == "com.android.externalstorage.documents"
    ) {
      val docId = android.provider.DocumentsContract.getDocumentId(uri)
      val split = docId.split(":", limit = 2)
      val type = split.getOrNull(0).orEmpty()
      val rel = split.getOrNull(1).orEmpty()
      val rootDir = dev.knoir.toolbox.ui.tools.FileManagerEngine.getUserRootDirectory()
      val candidate = if ("primary".equals(type, ignoreCase = true)) {
        File(rootDir, rel)
      } else if (type.isNotEmpty()) {
        File("/storage/$type", rel)
      } else {
        null
      }
      if (candidate != null) {
        if (isProtectedAppPrivateFile(candidate, appDataDirs)) return null
        if (candidate.exists() && candidate.canRead()) return candidate
      }
    }
  } catch (_: Throwable) {}

  return dev.knoir.toolbox.ui.tools.copyUriToTempSourceFile(
    context = context,
    uri = uri,
    fallbackMimeType = intent.type,
  )?.takeUnless { isProtectedAppPrivateFile(it, appDataDirs) }
}
