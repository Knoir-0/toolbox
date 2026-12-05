package dev.knoir.toolbox.ui.main

import android.app.Activity
import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import dev.knoir.toolbox.MainActivity
import java.io.File

/**
 * Returns `true` if two `(tool, folderPath)` pairs refer to the same standalone app instance target.
 */
fun isSameStandaloneTarget(
  firstTool: Tool?,
  firstFolder: String?,
  secondTool: Tool?,
  secondFolder: String?,
): Boolean {
  val normFirstFolder = normalizeShortcutFolderPath(firstFolder)
  val normSecondFolder = normalizeShortcutFolderPath(secondFolder)
  val effectiveFirstTool = if (normFirstFolder != null) (firstTool ?: Tool.FILES) else firstTool
  val effectiveSecondTool = if (normSecondFolder != null) (secondTool ?: Tool.FILES) else secondTool
  return effectiveFirstTool == effectiveSecondTool && normFirstFolder == normSecondFolder
}

/**
 * Searches [ActivityManager.getAppTasks] for an already-open standalone task matching
 * ([targetTool], [targetFolder]) that is distinct from [excludeTaskId].
 */
fun findExistingStandaloneAppTask(
  context: Context,
  targetTool: Tool?,
  targetFolder: String?,
  excludeTaskId: Int? = null,
): ActivityManager.AppTask? {
  val normalizedTargetFolder = normalizeShortcutFolderPath(targetFolder)
  val effectiveTargetTool = if (normalizedTargetFolder != null) (targetTool ?: Tool.FILES) else targetTool
  if (effectiveTargetTool == null && normalizedTargetFolder == null) return null
  return try {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      ?: return null
    activityManager.appTasks.firstOrNull { appTask ->
      val taskInfo = try {
        appTask.taskInfo
      } catch (_: Exception) {
        null
      } ?: return@firstOrNull false
      @Suppress("DEPRECATION")
      val taskId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) taskInfo.taskId else taskInfo.id
      if (taskId == -1 || (excludeTaskId != null && taskId == excludeTaskId)) {
        return@firstOrNull false
      }
      @Suppress("DEPRECATION")
      val isAlive = taskInfo.numActivities > 0 || taskInfo.topActivity != null
      if (!isAlive) {
        return@firstOrNull false
      }
      val baseIntent = taskInfo.baseIntent
      val taskFolder = parseFolderShortcut(baseIntent)
      val taskTool = parseStandaloneTool(baseIntent) ?: if (taskFolder != null) Tool.FILES else null
      isSameStandaloneTarget(taskTool, taskFolder, effectiveTargetTool, normalizedTargetFolder)
    }
  } catch (_: Exception) {
    null
  }
}

/**
 * Resolves the label to display in the Recent Apps switcher for a standalone tool or folder shortcut,
 * or `null` when running the main Toolbox application.
 */
fun resolveStandaloneTaskLabel(
  standaloneTool: Tool?,
  initialFolder: String? = null,
): String? {
  if (initialFolder != null) {
    val folderName = File(initialFolder).name
    return folderName.ifBlank { standaloneTool?.title ?: Tool.FILES.title }
  }
  return standaloneTool?.title
}

/**
 * Resolves the [ImageVector] icon to display in the Recent Apps switcher for a standalone tool or
 * folder shortcut, or `null` when running the main Toolbox application.
 */
fun resolveStandaloneTaskIconVector(
  standaloneTool: Tool?,
  initialFolder: String? = null,
): ImageVector? {
  if (initialFolder != null) {
    return FOLDER_SHORTCUT_ICON
  }
  return standaloneTool?.icon
}

/**
 * Updates [activity]'s [ActivityManager.TaskDescription] so the Recent Apps switcher displays the
 * matching tool (or folder) icon, title, and system preset background color when opened from a shortcut.
 */
fun syncStandaloneTaskDescription(
  activity: Activity,
  standaloneTool: Tool?,
  initialFolder: String? = null,
) {
  val label = resolveStandaloneTaskLabel(standaloneTool, initialFolder) ?: return
  val iconVector = resolveStandaloneTaskIconVector(standaloneTool, initialFolder) ?: return
  try {
    val backgroundColor = resolveShortcutBackgroundColor(context = activity)
    val foregroundColor = resolveShortcutForegroundColor(backgroundColor)
    val iconBitmap = createToolShortcutBitmap(
      imageVector = iconVector,
      backgroundColor = backgroundColor,
      foregroundColor = foregroundColor,
    )
    @Suppress("DEPRECATION")
    val taskDescription = ActivityManager.TaskDescription(
      label,
      iconBitmap,
      backgroundColor.toArgb(),
    )
    activity.setTaskDescription(taskDescription)
  } catch (_: Exception) {
    // Ignore when Bitmap/TaskDescription is unavailable in unit tests
  }
}

/**
 * Creates the [Intent] used to launch [tool] in a standalone instance without navigation, reusing
 * an existing standalone task for [tool] if one is already open.
 */
fun createStandaloneToolIntent(context: Context, tool: Tool): Intent {
  return Intent(context, MainActivity::class.java).apply {
    component = ComponentName(context, resolveToolShortcutAliasClassName(tool))
    action = Intent.ACTION_VIEW
    data = resolveStandaloneDocumentUri(tool)
    putExtra(EXTRA_STANDALONE_TOOL, tool.name)
    addFlags(STANDALONE_SHORTCUT_INTENT_FLAGS)
  }
}

/**
 * Creates the [Intent] used to launch [Tool.FILES] at [folder] from a home screen shortcut, reusing
 * an existing standalone task for [folder] if one is already open.
 */
fun createFolderShortcutIntent(context: Context, folder: File): Intent {
  val normalizedPath = normalizeShortcutFolderPath(folder.path) ?: folder.absolutePath
  return Intent(context, MainActivity::class.java).apply {
    component = ComponentName(context, resolveToolShortcutAliasClassName(Tool.FILES))
    action = Intent.ACTION_VIEW
    data = resolveStandaloneDocumentUri(Tool.FILES, normalizedPath)
    putExtra(EXTRA_STANDALONE_TOOL, Tool.FILES.name)
    putExtra(EXTRA_FOLDER_PATH, normalizedPath)
    addFlags(STANDALONE_SHORTCUT_INTENT_FLAGS)
  }
}
