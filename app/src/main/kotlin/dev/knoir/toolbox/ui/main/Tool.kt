package dev.knoir.toolbox.ui.main

import android.content.pm.ActivityInfo
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ScreenShare
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.CropOriginal
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Yard
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Categories for grouping tools in the Toolbox navigation panel.
 *
 * Ordered so adjacent categories with default-visible tools pack cleanly into 3-column rows
 * (and [SYSTEM] is always pinned last).
 */
enum class ToolCategory(
  val title: String,
) {
  MATH(title = "Math"),
  FILES(title = "Files"),
  PRODUCTIVITY(title = "Productivity"),
  MEDIA(title = "Media"),
  DESIGN(title = "Design"),
  AUDIO(title = "Audio"),
  DEVICES(title = "Devices"),
  INSTRUMENTS(title = "Instruments"),
  LIFESTYLE(title = "Lifestyle"),
  GAMES(title = "Games"),
  MISCELLANEOUS(title = "Miscellaneous"),
  SYSTEM(title = "System"),
}

/**
 * Represents each tool available in the Toolbox pull-up navigation panel,
 * ordered by default from most to least frequently used (with [SETTINGS] always last).
 */
enum class Tool(
  val title: String,
  val icon: ImageVector,
  val category: ToolCategory,
  val screenOrientation: Int = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
) {
  CALCULATOR(
    title = "Calculate",
    icon = Icons.Default.Calculate,
    category = ToolCategory.MATH,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  NOTES(
    title = "Notes",
    icon = Icons.AutoMirrored.Filled.StickyNote2,
    category = ToolCategory.PRODUCTIVITY,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
  ),
  TODO_LIST(
    title = "To Do",
    icon = Icons.Default.Checklist,
    category = ToolCategory.PRODUCTIVITY,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  CALENDAR(
    title = "Calendar",
    icon = Icons.Default.CalendarMonth,
    category = ToolCategory.PRODUCTIVITY,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
  ),
  CAMERA(
    title = "Camera",
    icon = Icons.Default.Camera,
    category = ToolCategory.MEDIA,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  GALLERY(
    title = "Gallery",
    icon = Icons.Default.PhotoLibrary,
    category = ToolCategory.MEDIA,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
  ),
  FILES(
    title = "Files",
    icon = Icons.Default.Folder,
    category = ToolCategory.FILES,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  MUSIC(
    title = "Music",
    icon = Icons.Default.Headphones,
    category = ToolCategory.AUDIO,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  AUDIO_RECORDER(
    title = "Record",
    icon = Icons.Default.Mic,
    category = ToolCategory.AUDIO,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  RULER(
    title = "Ruler",
    icon = Icons.Default.SquareFoot,
    category = ToolCategory.MATH,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  RECIPES(
    title = "Recipes",
    icon = Icons.Default.RestaurantMenu,
    category = ToolCategory.LIFESTYLE,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  PLANT_SCHEDULE(
    title = "Plants",
    icon = Icons.Default.Yard,
    category = ToolCategory.LIFESTYLE,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  GUITAR_TUNER(
    title = "Tuner",
    icon = TuningForkIcon,
    category = ToolCategory.INSTRUMENTS,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  CHORD_BOOK(
    title = "Chords",
    icon = Icons.Default.LibraryMusic,
    category = ToolCategory.INSTRUMENTS,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
  ),
  BLUETOOTH_REMOTE(
    title = "Remote",
    icon = Icons.Default.SettingsRemote,
    category = ToolCategory.DEVICES,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  DICE_ROLLER(
    title = "Dice",
    icon = Icons.Default.Casino,
    category = ToolCategory.MISCELLANEOUS,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  GOOD(
    title = "Good",
    icon = Icons.Default.Mood,
    category = ToolCategory.MISCELLANEOUS,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  CODES(
    title = "Codes",
    icon = Icons.Default.QrCode2,
    category = ToolCategory.MISCELLANEOUS,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  CHESS(
    title = "Chess",
    icon = ChessIcon,
    category = ToolCategory.GAMES,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  CHECKERS(
    title = "Checkers",
    icon = CheckersIcon,
    category = ToolCategory.GAMES,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  TIC_TAC_TOE(
    title = "Tic-Tac-Toe",
    icon = TicTacToeIcon,
    category = ToolCategory.GAMES,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  SEARCH(
    title = "Search",
    icon = Icons.Default.Search,
    category = ToolCategory.SYSTEM,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
  ),
  UNIT_CONVERTER(
    title = "Units",
    icon = Icons.Default.Straighten,
    category = ToolCategory.MATH,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  DECIBEL_METER(
    title = "Decibels",
    icon = Icons.Default.Speed,
    category = ToolCategory.AUDIO,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  ELEMENTS(
    title = "Elements",
    icon = Icons.Default.Science,
    category = ToolCategory.MATH,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
  ),
  FILE_CONVERTER(
    title = "Convert",
    icon = Icons.Default.SwapHoriz,
    category = ToolCategory.FILES,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  PDF_VIEWER(
    title = "Document Viewer",
    icon = Icons.Default.Description,
    category = ToolCategory.FILES,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  TEXT_EDITOR(
    title = "Text Editor",
    icon = Icons.Default.EditNote,
    category = ToolCategory.FILES,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
  ),
  ARCHIVE(
    title = "Archive",
    icon = Icons.Default.FolderZip,
    category = ToolCategory.FILES,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  IMAGE(
    title = "Viewer",
    icon = Icons.Default.CropOriginal,
    category = ToolCategory.DESIGN,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
  ),
  IMAGE_EDITOR(
    title = "Image Editor",
    icon = Icons.Default.Image,
    category = ToolCategory.DESIGN,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  VIDEO_EDITOR(
    title = "Video Editor",
    icon = Icons.Default.Movie,
    category = ToolCategory.DESIGN,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  SCREEN_RECORDER(
    title = "Screen Recorder",
    icon = Icons.AutoMirrored.Filled.ScreenShare,
    category = ToolCategory.MEDIA,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  COLOR_PICKER(
    title = "Colors",
    icon = Icons.Default.Palette,
    category = ToolCategory.DESIGN,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  AUDIO_EDITOR(
    title = "Audio Editor",
    icon = Icons.Default.GraphicEq,
    category = ToolCategory.AUDIO,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  METRONOME(
    title = "Metronome",
    icon = MetronomeIcon,
    category = ToolCategory.INSTRUMENTS,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  BLUETOOTH_GAMEPAD(
    title = "Gamepad",
    icon = Icons.Default.SportsEsports,
    category = ToolCategory.DEVICES,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
  ),
  OBD2_SCANNER(
    title = "OBD2",
    icon = Icons.Default.DirectionsCar,
    category = ToolCategory.DEVICES,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  STARS(
    title = "Stars",
    icon = StarsMoonSparklesIcon,
    category = ToolCategory.LIFESTYLE,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  TERMINAL(
    title = "Terminal",
    icon = Icons.Default.Terminal,
    category = ToolCategory.SYSTEM,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
  ),
  SETTINGS(
    title = "Settings",
    icon = Icons.Default.Settings,
    category = ToolCategory.SYSTEM,
    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
  ),
  ;

  val allowsFreeRotation: Boolean
    get() = screenOrientation == ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

  val isPortraitLocked: Boolean
    get() = screenOrientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

  val isLandscapeLocked: Boolean
    get() = screenOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
}

/**
 * Custom vector icon representing a musical tuning fork (two parallel prongs, U-yoke, stem, and ball base).
 */
val TuningForkIcon: ImageVector by lazy {
  ImageVector.Builder(
    name = "TuningFork",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  ).apply {
    path(fill = SolidColor(Color.Black)) {
      moveTo(7f, 3f)
      curveTo(7f, 2.45f, 7.45f, 2f, 8f, 2f)
      reflectiveCurveTo(9f, 2.45f, 9f, 3f)
      verticalLineTo(9.5f)
      curveTo(9f, 11.16f, 10.34f, 12.5f, 12f, 12.5f)
      reflectiveCurveTo(15f, 11.16f, 15f, 9.5f)
      verticalLineTo(3f)
      curveTo(15f, 2.45f, 15.45f, 2f, 16f, 2f)
      reflectiveCurveTo(17f, 2.45f, 17f, 3f)
      verticalLineTo(9.5f)
      curveTo(17f, 12.01f, 15.14f, 14.09f, 12.73f, 14.44f)
      verticalLineTo(18.65f)
      curveTo(13.61f, 18.95f, 14.25f, 19.78f, 14.25f, 20.75f)
      curveTo(14.25f, 21.99f, 13.24f, 23f, 12f, 23f)
      reflectiveCurveTo(9.75f, 21.99f, 9.75f, 20.75f)
      curveTo(9.75f, 19.78f, 10.39f, 18.95f, 11.27f, 18.65f)
      verticalLineTo(14.44f)
      curveTo(8.86f, 14.09f, 7f, 12.01f, 7f, 9.5f)
      close()
    }
  }.build()
}

/**
 * Custom vector icon representing a classic mechanical metronome (A-frame body with angled pendulum rod and weight).
 */
val MetronomeIcon: ImageVector by lazy {
  ImageVector.Builder(
    name = "Metronome",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  ).apply {
    // A-frame body with inner window cutout
    path(
      fill = SolidColor(Color.Black),
      pathFillType = PathFillType.EvenOdd,
    ) {
      moveTo(8.85f, 3f)
      curveTo(8.02f, 3f, 7.31f, 3.58f, 7.13f, 4.39f)
      lineTo(4.04f, 18.39f)
      curveTo(3.79f, 19.52f, 4.65f, 20.6f, 5.81f, 20.6f)
      horizontalLineTo(6.5f)
      verticalLineTo(22f)
      horizontalLineTo(8.5f)
      verticalLineTo(20.6f)
      horizontalLineTo(15.5f)
      verticalLineTo(22f)
      horizontalLineTo(17.5f)
      verticalLineTo(20.6f)
      horizontalLineTo(18.19f)
      curveTo(19.35f, 20.6f, 20.21f, 19.52f, 19.96f, 18.39f)
      lineTo(16.87f, 4.39f)
      curveTo(16.69f, 3.58f, 15.98f, 3f, 15.15f, 3f)
      close()
      // Inner recessed window
      moveTo(9.28f, 5f)
      horizontalLineTo(14.72f)
      lineTo(17.15f, 16f)
      horizontalLineTo(6.85f)
      close()
      // Lower horizontal trim slot
      moveTo(6.4f, 17.5f)
      horizontalLineTo(17.6f)
      verticalLineTo(18.8f)
      horizontalLineTo(6.4f)
      close()
    }
    // Angled pendulum arm and sliding counterweight
    path(fill = SolidColor(Color.Black)) {
      moveTo(11.15f, 16.2f)
      lineTo(17.95f, 4.4f)
      lineTo(19.68f, 5.4f)
      lineTo(17.68f, 8.86f)
      lineTo(18.55f, 9.36f)
      lineTo(17.3f, 11.53f)
      lineTo(16.43f, 11.03f)
      lineTo(13.45f, 16.2f)
      close()
    }
  }.build()
}

/**
 * Custom vector icon representing a crescent moon with two 4-point sparkles.
 */
val StarsMoonSparklesIcon: ImageVector by lazy {
  ImageVector.Builder(
    name = "StarsMoonSparkles",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  ).apply {
    // Crescent moon
    path(fill = SolidColor(Color.Black)) {
      moveTo(9.4f, 4.15f)
      arcTo(
        horizontalEllipseRadius = 9f,
        verticalEllipseRadius = 9f,
        theta = 0f,
        isMoreThanHalf = true,
        isPositiveArc = false,
        x1 = 19.85f,
        y1 = 14.6f,
      )
      arcTo(
        horizontalEllipseRadius = 7.5f,
        verticalEllipseRadius = 7.5f,
        theta = 0f,
        isMoreThanHalf = false,
        isPositiveArc = true,
        x1 = 9.4f,
        y1 = 4.15f,
      )
      close()
    }
    // Primary 4-point sparkle
    path(fill = SolidColor(Color.Black)) {
      moveTo(18.5f, 2.5f)
      lineTo(19.6f, 4.9f)
      lineTo(22f, 6f)
      lineTo(19.6f, 7.1f)
      lineTo(18.5f, 9.5f)
      lineTo(17.4f, 7.1f)
      lineTo(15f, 6f)
      lineTo(17.4f, 4.9f)
      close()
    }
    // Secondary smaller 4-point sparkle
    path(fill = SolidColor(Color.Black)) {
      moveTo(13.5f, 1.5f)
      lineTo(14.15f, 2.85f)
      lineTo(15.5f, 3.5f)
      lineTo(14.15f, 4.15f)
      lineTo(13.5f, 5.5f)
      lineTo(12.85f, 4.15f)
      lineTo(11.5f, 3.5f)
      lineTo(12.85f, 2.85f)
      close()
    }
  }.build()
}

/**
 * Custom vector icon representing a classic chess knight on a pedestal base.
 */
val ChessIcon: ImageVector by lazy {
  ImageVector.Builder(
    name = "ChessKnight",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  ).apply {
    // Pedestal base
    path(fill = SolidColor(Color.Black)) {
      moveTo(5.5f, 19.2f)
      horizontalLineTo(18.5f)
      curveTo(19.05f, 19.2f, 19.5f, 19.65f, 19.5f, 20.2f)
      verticalLineTo(21.2f)
      horizontalLineTo(4.5f)
      verticalLineTo(20.2f)
      curveTo(4.5f, 19.65f, 4.95f, 19.2f, 5.5f, 19.2f)
      close()
    }
    // Knight head and neck silhouette
    path(fill = SolidColor(Color.Black)) {
      moveTo(6.8f, 18f)
      lineTo(7.4f, 15.4f)
      curveTo(7.7f, 14.1f, 8.8f, 13.1f, 10.1f, 12.7f)
      lineTo(11.2f, 12.3f)
      lineTo(8.2f, 12.8f)
      curveTo(7.4f, 12.95f, 6.65f, 12.55f, 6.3f, 11.85f)
      lineTo(5.85f, 10.95f)
      curveTo(5.55f, 10.35f, 5.7f, 9.6f, 6.2f, 9.15f)
      lineTo(9.2f, 6.4f)
      lineTo(9.7f, 4.2f)
      curveTo(9.85f, 3.55f, 10.6f, 3.25f, 11.15f, 3.6f)
      lineTo(12.6f, 4.55f)
      curveTo(15.8f, 5.15f, 18.2f, 8.0f, 18.2f, 11.45f)
      curveTo(18.2f, 13.85f, 17.7f, 16.1f, 17.2f, 18f)
      close()
    }
  }.build()
}

/**
 * Custom vector icon representing a ridged checkers king disc with an inner crown emblem.
 */
val CheckersIcon: ImageVector by lazy {
  ImageVector.Builder(
    name = "CheckersPiece",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  ).apply {
    path(
      fill = SolidColor(Color.Black),
      pathFillType = PathFillType.EvenOdd,
    ) {
      // Outer disc (r = 9.5)
      moveTo(12f, 2.5f)
      arcTo(9.5f, 9.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 21.5f)
      arcTo(9.5f, 9.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 2.5f)
      close()
      // Concentric groove outer cutout (r = 7.2)
      moveTo(12f, 4.8f)
      arcTo(7.2f, 7.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 19.2f)
      arcTo(7.2f, 7.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 4.8f)
      close()
      // Inner raised medallion (r = 5.8)
      moveTo(12f, 6.2f)
      arcTo(5.8f, 5.8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 17.8f)
      arcTo(5.8f, 5.8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 6.2f)
      close()
      // Centered 3-point crown cutout
      moveTo(8.8f, 14.2f)
      lineTo(8.4f, 10.2f)
      lineTo(10.4f, 11.8f)
      lineTo(12f, 9.0f)
      lineTo(13.6f, 11.8f)
      lineTo(15.6f, 10.2f)
      lineTo(15.2f, 14.2f)
      close()
    }
  }.build()
}

/**
 * Custom vector icon representing a Tic-Tac-Toe grid with X and O marks.
 */
val TicTacToeIcon: ImageVector by lazy {
  ImageVector.Builder(
    name = "TicTacToeGrid",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  ).apply {
    path(
      fill = SolidColor(Color.Black),
      pathFillType = PathFillType.EvenOdd,
    ) {
      // Center vertical grid bar
      moveTo(11.2f, 3f)
      horizontalLineTo(12.8f)
      verticalLineTo(21f)
      horizontalLineTo(11.2f)
      close()
      // Center horizontal grid bar
      moveTo(3f, 11.2f)
      horizontalLineTo(21f)
      verticalLineTo(12.8f)
      horizontalLineTo(3f)
      close()
      // Top-left X
      moveTo(5.1f, 4.1f)
      lineTo(7.0f, 6.0f)
      lineTo(8.9f, 4.1f)
      lineTo(9.9f, 5.1f)
      lineTo(8.0f, 7.0f)
      lineTo(9.9f, 8.9f)
      lineTo(8.9f, 9.9f)
      lineTo(7.0f, 8.0f)
      lineTo(5.1f, 9.9f)
      lineTo(4.1f, 8.9f)
      lineTo(6.0f, 7.0f)
      lineTo(4.1f, 5.1f)
      close()
      // Bottom-right X
      moveTo(15.1f, 14.1f)
      lineTo(17.0f, 16.0f)
      lineTo(18.9f, 14.1f)
      lineTo(19.9f, 15.1f)
      lineTo(18.0f, 17.0f)
      lineTo(19.9f, 18.9f)
      lineTo(18.9f, 19.9f)
      lineTo(17.0f, 18.0f)
      lineTo(15.1f, 19.9f)
      lineTo(14.1f, 18.9f)
      lineTo(16.0f, 17.0f)
      lineTo(14.1f, 15.1f)
      close()
      // Top-right O
      moveTo(17f, 4.2f)
      arcTo(2.8f, 2.8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 17f, 9.8f)
      arcTo(2.8f, 2.8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 17f, 4.2f)
      close()
      moveTo(17f, 5.6f)
      arcTo(1.4f, 1.4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 17f, 8.4f)
      arcTo(1.4f, 1.4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 17f, 5.6f)
      close()
      // Bottom-left O
      moveTo(7f, 14.2f)
      arcTo(2.8f, 2.8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 7f, 19.8f)
      arcTo(2.8f, 2.8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 7f, 14.2f)
      close()
      moveTo(7f, 15.6f)
      arcTo(1.4f, 1.4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 7f, 18.4f)
      arcTo(1.4f, 1.4f, 0f, isMoreThanHalf = true, isPositiveArc = false, 7f, 15.6f)
      close()
    }
  }.build()
}
