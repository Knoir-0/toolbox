package dev.knoir.toolbox.ui.tools

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import dev.knoir.toolbox.ui.main.SyncToolScreenOrientation
import dev.knoir.toolbox.ui.main.Tool
import java.io.File

/**
 * Active full-screen cross-tool handoff destination hosted inside [CrossToolFileHostState].
 */
sealed interface CrossToolSubScreen {
  data class Converter(val file: File) : CrossToolSubScreen
  data class Image(val file: File) : CrossToolSubScreen
  data class ImageEditor(val file: File) : CrossToolSubScreen
  data class VideoEditor(val file: File) : CrossToolSubScreen
  data class AudioEditor(val file: File) : CrossToolSubScreen
  data class Archive(val file: File) : CrossToolSubScreen
  data class ArchiveCompress(val files: List<File>) : CrossToolSubScreen
  data class PdfViewer(val file: File) : CrossToolSubScreen
  data class MusicPlayer(val file: File) : CrossToolSubScreen
  data class Gallery(val file: File) : CrossToolSubScreen
  data class ColorPicker(val hex: String) : CrossToolSubScreen
  data class Files(val directory: File) : CrossToolSubScreen
  data class TextEdit(val file: File) : CrossToolSubScreen
}

/**
 * Active modal file dialog hosted inside [CrossToolFileHostState].
 */
sealed interface CrossToolFileDialog {
  data class Rename(val file: File) : CrossToolFileDialog
  data class Delete(val file: File) : CrossToolFileDialog
  data class Details(val file: File) : CrossToolFileDialog
}

/**
 * Holds mutually exclusive cross-tool sub-screen and file-dialog state, exposing backwards-compatible
 * property accessors for all tool screens.
 */
@Stable
class CrossToolFileHostState {
  var activeSubScreen by mutableStateOf<CrossToolSubScreen?>(null)
  var activeDialog by mutableStateOf<CrossToolFileDialog?>(null)

  var fileForConverter: File?
    get() = (activeSubScreen as? CrossToolSubScreen.Converter)?.file
    set(value) {
      activeSubScreen = value?.let(CrossToolSubScreen::Converter)
        ?: activeSubScreen.takeUnless { it is CrossToolSubScreen.Converter }
    }

  var fileForImage: File?
    get() = (activeSubScreen as? CrossToolSubScreen.Image)?.file
    set(value) {
      activeSubScreen = value?.let(CrossToolSubScreen::Image)
        ?: activeSubScreen.takeUnless { it is CrossToolSubScreen.Image }
    }

  var fileForImageEditor: File?
    get() = (activeSubScreen as? CrossToolSubScreen.ImageEditor)?.file
    set(value) {
      activeSubScreen = value?.let(CrossToolSubScreen::ImageEditor)
        ?: activeSubScreen.takeUnless { it is CrossToolSubScreen.ImageEditor }
    }

  var fileForVideoEditor: File?
    get() = (activeSubScreen as? CrossToolSubScreen.VideoEditor)?.file
    set(value) {
      activeSubScreen = value?.let(CrossToolSubScreen::VideoEditor)
        ?: activeSubScreen.takeUnless { it is CrossToolSubScreen.VideoEditor }
    }

  var fileForAudioEditor: File?
    get() = (activeSubScreen as? CrossToolSubScreen.AudioEditor)?.file
    set(value) {
      activeSubScreen = value?.let(CrossToolSubScreen::AudioEditor)
        ?: activeSubScreen.takeUnless { it is CrossToolSubScreen.AudioEditor }
    }

  var fileForArchive: File?
    get() = (activeSubScreen as? CrossToolSubScreen.Archive)?.file
    set(value) {
      activeSubScreen = value?.let(CrossToolSubScreen::Archive)
        ?: activeSubScreen.takeUnless { it is CrossToolSubScreen.Archive }
    }

  var filesForArchiveCompression: List<File>?
    get() = (activeSubScreen as? CrossToolSubScreen.ArchiveCompress)?.files
    set(value) {
      activeSubScreen = value?.takeIf { it.isNotEmpty() }?.let(CrossToolSubScreen::ArchiveCompress)
        ?: activeSubScreen.takeUnless { it is CrossToolSubScreen.ArchiveCompress }
    }

  var fileForPdfViewer: File?
    get() = (activeSubScreen as? CrossToolSubScreen.PdfViewer)?.file
    set(value) {
      activeSubScreen = value?.let(CrossToolSubScreen::PdfViewer)
        ?: activeSubScreen.takeUnless { it is CrossToolSubScreen.PdfViewer }
    }

  var fileForMusicPlayer: File?
    get() = (activeSubScreen as? CrossToolSubScreen.MusicPlayer)?.file
    set(value) {
      activeSubScreen = value?.let(CrossToolSubScreen::MusicPlayer)
        ?: activeSubScreen.takeUnless { it is CrossToolSubScreen.MusicPlayer }
    }

  var fileForGallery: File?
    get() = (activeSubScreen as? CrossToolSubScreen.Gallery)?.file
    set(value) {
      activeSubScreen = value?.let(CrossToolSubScreen::Gallery)
        ?: activeSubScreen.takeUnless { it is CrossToolSubScreen.Gallery }
    }

  var colorHexForColorPicker: String?
    get() = (activeSubScreen as? CrossToolSubScreen.ColorPicker)?.hex
    set(value) {
      activeSubScreen = value?.let(CrossToolSubScreen::ColorPicker)
        ?: activeSubScreen.takeUnless { it is CrossToolSubScreen.ColorPicker }
    }

  var directoryForFiles: File?
    get() = (activeSubScreen as? CrossToolSubScreen.Files)?.directory
    set(value) {
      activeSubScreen = value?.let(CrossToolSubScreen::Files)
        ?: activeSubScreen.takeUnless { it is CrossToolSubScreen.Files }
    }

  var fileForTextEdit: File?
    get() = (activeSubScreen as? CrossToolSubScreen.TextEdit)?.file
    set(value) {
      activeSubScreen = value?.let(CrossToolSubScreen::TextEdit)
        ?: activeSubScreen.takeUnless { it is CrossToolSubScreen.TextEdit }
    }

  var fileToRename: File?
    get() = (activeDialog as? CrossToolFileDialog.Rename)?.file
    set(value) {
      activeDialog = value?.let(CrossToolFileDialog::Rename)
        ?: activeDialog.takeUnless { it is CrossToolFileDialog.Rename }
    }

  var fileToDelete: File?
    get() = (activeDialog as? CrossToolFileDialog.Delete)?.file
    set(value) {
      activeDialog = value?.let(CrossToolFileDialog::Delete)
        ?: activeDialog.takeUnless { it is CrossToolFileDialog.Delete }
    }

  var fileForDetails: File?
    get() = (activeDialog as? CrossToolFileDialog.Details)?.file
    set(value) {
      activeDialog = value?.let(CrossToolFileDialog::Details)
        ?: activeDialog.takeUnless { it is CrossToolFileDialog.Details }
    }

  var fileForColorPicker: File?
    get() = null
    set(value) {
      if (value != null) {
        inspectImageColor(value)
      } else {
        colorHexForColorPicker = null
      }
    }

  val hasActiveSubScreen: Boolean
    get() = activeSubScreen != null

  fun inspectImageColor(file: File) {
    val hex = FileManagerEngine.extractDominantColorHex(file) ?: "#10B981"
    activeSubScreen = CrossToolSubScreen.ColorPicker(hex)
  }

  fun openInFiles(fileOrDir: File) {
    val dir = if (fileOrDir.isDirectory) fileOrDir else (fileOrDir.parentFile ?: fileOrDir)
    activeSubScreen = CrossToolSubScreen.Files(dir)
  }
}

internal val NullableFileStateSaver: Saver<File?, String> = Saver(
  save = { it?.absolutePath.orEmpty() },
  restore = { it.takeIf(String::isNotEmpty)?.let(::File) },
)

private val CrossToolFileHostStateSaver: Saver<CrossToolFileHostState, Any> = listSaver(
  save = { state ->
    when (val sub = state.activeSubScreen) {
      null -> emptyList()
      is CrossToolSubScreen.Converter -> listOf("converter", sub.file.absolutePath)
      is CrossToolSubScreen.Image -> listOf("image", sub.file.absolutePath)
      is CrossToolSubScreen.ImageEditor -> listOf("image_editor", sub.file.absolutePath)
      is CrossToolSubScreen.VideoEditor -> listOf("video_editor", sub.file.absolutePath)
      is CrossToolSubScreen.AudioEditor -> listOf("audio_editor", sub.file.absolutePath)
      is CrossToolSubScreen.Archive -> listOf("archive", sub.file.absolutePath)
      is CrossToolSubScreen.ArchiveCompress -> listOf("archive_compress") + sub.files.map { it.absolutePath }
      is CrossToolSubScreen.PdfViewer -> listOf("pdf_viewer", sub.file.absolutePath)
      is CrossToolSubScreen.MusicPlayer -> listOf("music_player", sub.file.absolutePath)
      is CrossToolSubScreen.Gallery -> listOf("gallery", sub.file.absolutePath)
      is CrossToolSubScreen.ColorPicker -> listOf("color_picker", sub.hex)
      is CrossToolSubScreen.Files -> listOf("files", sub.directory.absolutePath)
      is CrossToolSubScreen.TextEdit -> listOf("text_edit", sub.file.absolutePath)
    }
  },
  restore = { saved ->
    CrossToolFileHostState().apply {
      val type = saved.firstOrNull()
      val arg = saved.getOrNull(1)
      activeSubScreen = when (type) {
        "converter" -> arg?.let { CrossToolSubScreen.Converter(File(it)) }
        "image" -> arg?.let { CrossToolSubScreen.Image(File(it)) }
        "image_editor" -> arg?.let { CrossToolSubScreen.ImageEditor(File(it)) }
        "video_editor" -> arg?.let { CrossToolSubScreen.VideoEditor(File(it)) }
        "audio_editor" -> arg?.let { CrossToolSubScreen.AudioEditor(File(it)) }
        "archive" -> arg?.let { CrossToolSubScreen.Archive(File(it)) }
        "archive_compress" -> saved.drop(1).map(::File).takeIf { it.isNotEmpty() }?.let(CrossToolSubScreen::ArchiveCompress)
        "pdf_viewer" -> arg?.let { CrossToolSubScreen.PdfViewer(File(it)) }
        "music_player" -> arg?.let { CrossToolSubScreen.MusicPlayer(File(it)) }
        "gallery" -> arg?.let { CrossToolSubScreen.Gallery(File(it)) }
        "color_picker" -> arg?.let(CrossToolSubScreen::ColorPicker)
        "files" -> arg?.let { CrossToolSubScreen.Files(File(it)) }
        "text_edit" -> arg?.let { CrossToolSubScreen.TextEdit(File(it)) }
        else -> null
      }
    }
  },
)

@Composable
fun rememberCrossToolFileHostState(): CrossToolFileHostState {
  return rememberSaveable(saver = CrossToolFileHostStateSaver) { CrossToolFileHostState() }
}

@Composable
fun CrossToolFileHostState.RenderSubScreen(
  modifier: Modifier = Modifier,
  defaultDirectory: File? = null,
  onReturnedFromSubScreen: () -> Unit = {},
  onRefreshNeeded: () -> Unit = {},
): Boolean {
  val subScreen = activeSubScreen ?: return false
  val dismissSubScreen = {
    activeSubScreen = null
    onReturnedFromSubScreen()
    onRefreshNeeded()
  }

  when (subScreen) {
    is CrossToolSubScreen.Converter -> {
      SyncToolScreenOrientation(tool = Tool.FILE_CONVERTER, restorePreviousOnDispose = true)
      FileConverterScreen(
        modifier = modifier,
        initialFile = subScreen.file,
        initialDirectory = subScreen.file.parentFile ?: defaultDirectory,
        onNavigateBack = dismissSubScreen,
      )
    }
    is CrossToolSubScreen.Image -> {
      SyncToolScreenOrientation(tool = Tool.IMAGE, restorePreviousOnDispose = true)
      ImageScreen(
        modifier = modifier,
        initialFile = subScreen.file,
        initialDirectory = subScreen.file.parentFile ?: defaultDirectory,
        onNavigateBack = dismissSubScreen,
      )
    }
    is CrossToolSubScreen.ImageEditor -> {
      SyncToolScreenOrientation(tool = Tool.IMAGE_EDITOR, restorePreviousOnDispose = true)
      ImageEditorScreen(
        modifier = modifier,
        initialFile = subScreen.file,
        onNavigateBack = dismissSubScreen,
      )
    }
    is CrossToolSubScreen.VideoEditor -> {
      SyncToolScreenOrientation(tool = Tool.VIDEO_EDITOR, restorePreviousOnDispose = true)
      VideoEditorScreen(
        initialFile = subScreen.file,
        initialDirectory = subScreen.file.parentFile ?: defaultDirectory,
        modifier = modifier,
        onNavigateBack = dismissSubScreen,
      )
    }
    is CrossToolSubScreen.AudioEditor -> {
      SyncToolScreenOrientation(tool = Tool.AUDIO_EDITOR, restorePreviousOnDispose = true)
      AudioEditorScreen(
        modifier = modifier,
        initialFile = subScreen.file,
        initialDirectory = subScreen.file.parentFile ?: defaultDirectory,
        onNavigateBack = dismissSubScreen,
      )
    }
    is CrossToolSubScreen.Archive -> {
      SyncToolScreenOrientation(tool = Tool.ARCHIVE, restorePreviousOnDispose = true)
      ArchiveScreen(
        modifier = modifier,
        initialFile = subScreen.file,
        initialDirectory = subScreen.file.parentFile ?: defaultDirectory,
        onNavigateBack = dismissSubScreen,
      )
    }
    is CrossToolSubScreen.ArchiveCompress -> {
      SyncToolScreenOrientation(tool = Tool.ARCHIVE, restorePreviousOnDispose = true)
      ArchiveScreen(
        modifier = modifier,
        initialFilesToCompress = subScreen.files,
        initialDirectory = subScreen.files.first().parentFile ?: defaultDirectory,
        onNavigateBack = dismissSubScreen,
      )
    }
    is CrossToolSubScreen.PdfViewer -> {
      SyncToolScreenOrientation(tool = Tool.PDF_VIEWER, restorePreviousOnDispose = true)
      DocumentViewerScreen(
        modifier = modifier,
        initialFile = subScreen.file,
        initialDirectory = subScreen.file.parentFile ?: defaultDirectory,
        onNavigateBack = dismissSubScreen,
      )
    }
    is CrossToolSubScreen.MusicPlayer -> {
      val isDir = subScreen.file.isDirectory
      SyncToolScreenOrientation(tool = Tool.MUSIC, restorePreviousOnDispose = true)
      MusicPlayerScreen(
        modifier = modifier,
        initialFile = if (isDir) null else subScreen.file,
        initialDirectory = if (isDir) subScreen.file else (subScreen.file.parentFile ?: defaultDirectory),
        initialTab = MusicLibraryTab.SONGS,
        onNavigateBack = dismissSubScreen,
      )
    }
    is CrossToolSubScreen.Gallery -> {
      val isDir = subScreen.file.isDirectory
      val targetAlbumDir = if (isDir) subScreen.file else (subScreen.file.parentFile ?: defaultDirectory ?: subScreen.file)
      SyncToolScreenOrientation(tool = Tool.GALLERY, restorePreviousOnDispose = true)
      GalleryScreen(
        modifier = modifier,
        rootDirectory = targetAlbumDir,
        initialAlbumDirectory = targetAlbumDir,
        initialPhotoFile = if (isDir) null else subScreen.file,
        onNavigateBack = dismissSubScreen,
      )
    }
    is CrossToolSubScreen.ColorPicker -> {
      SyncToolScreenOrientation(tool = Tool.COLOR_PICKER, restorePreviousOnDispose = true)
      ColorPickerScreen(
        modifier = modifier,
        initialHexColor = subScreen.hex,
        onNavigateBack = dismissSubScreen,
      )
    }
    is CrossToolSubScreen.Files -> {
      SyncToolScreenOrientation(tool = Tool.FILES, restorePreviousOnDispose = true)
      FilesScreen(
        modifier = modifier,
        initialDirectory = subScreen.directory,
        onNavigateBack = dismissSubScreen,
      )
    }
    is CrossToolSubScreen.TextEdit -> {
      SyncToolScreenOrientation(tool = Tool.TEXT_EDITOR, restorePreviousOnDispose = true)
      TextEditorScreen(
        initialFile = subScreen.file,
        initialDirectory = subScreen.file.parentFile ?: defaultDirectory,
        onNavigateBack = dismissSubScreen,
        onSaved = onRefreshNeeded,
        modifier = modifier,
      )
    }
  }
  return true
}

@Composable
fun CrossToolFileHostState.RenderFileDialogs(
  onFileMutated: () -> Unit = {},
  onRefreshNeeded: () -> Unit = {},
  onFileRenamed: (oldFile: File, newFile: File) -> Unit = { _, _ -> },
  onFileDeleted: (deletedFile: File) -> Unit = {},
) {
  val dialog = activeDialog ?: return
  val context = LocalContext.current
  val notifyMutated = {
    onFileMutated()
    onRefreshNeeded()
  }

  when (dialog) {
    is CrossToolFileDialog.Rename -> {
      val targetFile = dialog.file
      val item = remember(targetFile) { FileManagerEngine.toFileItem(targetFile) }
      RenameFileDialog(
        item = item,
        onDismiss = { activeDialog = null },
        onConfirm = { newName ->
          val result = FileManagerEngine.renameFile(targetFile, newName)
          if (result.isSuccess) {
            val renamed = result.getOrNull() ?: File(targetFile.parentFile, newName)
            activeDialog = null
            onFileRenamed(targetFile, renamed)
            notifyMutated()
          } else {
            Toast.makeText(context, result.exceptionOrNull()?.message ?: "Rename failed", Toast.LENGTH_SHORT).show()
          }
        },
      )
    }
    is CrossToolFileDialog.Delete -> {
      val targetFile = dialog.file
      val item = remember(targetFile) { FileManagerEngine.toFileItem(targetFile) }
      DeleteConfirmDialog(
        item = item,
        onDismiss = { activeDialog = null },
        onConfirm = {
          FileManagerEngine.deleteFileOrDirectory(targetFile)
          activeDialog = null
          onFileDeleted(targetFile)
          notifyMutated()
        },
      )
    }
    is CrossToolFileDialog.Details -> {
      val targetFile = dialog.file
      val item = remember(targetFile) { FileManagerEngine.toFileItem(targetFile) }
      FileDetailsDialog(
        item = item,
        onDismiss = { activeDialog = null },
        onOpen = { FileManagerEngine.openFile(context, targetFile, chooseApp = false) },
        onOpenWith = { FileManagerEngine.openFile(context, targetFile, chooseApp = true) },
        onShare = { CrossToolActions.shareFile(context, targetFile) },
      )
    }
  }
}
