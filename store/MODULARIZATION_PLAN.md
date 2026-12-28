# Toolbox Multi-Module & Store Split Plan

Planning document for splitting **Toolbox** into a **Gradle multi-module** repository that builds:
- The full all-in-one **Toolbox** app (`dev.knoir.toolbox`) for F-Droid, GitHub Releases, and personal use, **and**
- Focused **bundles** and **standalone apps** tailored for **Google Play** (minimal permissions, small APK/AAB size, clear single-purpose store listings) and **F-Droid**.

> **Related Docs:** [README.md](../README.md) · [DESIGN_LANGUAGE.md](../DESIGN_LANGUAGE.md) · [store/CHECKLIST.md](./CHECKLIST.md) · [store/MODEL_PROVENANCE.md](./MODEL_PROVENANCE.md)

---

## 1. Product Lineup & Distribution Matrix

### 1.1 Confirmed Apps & Bundles

| App Module | Proposed `applicationId` *(TBD)* | Included Tools | Target Stores | Key Permissions / Heavy Deps |
| :--- | :--- | :--- | :--- | :--- |
| **Toolbox (Full)** (`:apps:toolbox`) | `dev.knoir.toolbox` | All 40 tools | F-Droid, GitHub / Obtainium | All permissions + all ML/FFmpeg assets (~148 MB AAB) |
| **Productivity** (`:apps:productivity`) | `dev.knoir.productivity` | Notes, To Do, Calendar | Google Play, F-Droid | `READ/WRITE_CALENDAR`, `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`. No ML/FFmpeg (~12–15 MB). |
| **Guitarist Studio** (`:apps:guitarist`) | `dev.knoir.guitarist` | Tuner, Chords, Metronome, Decibels, Record, Audio Editor | Google Play, F-Droid | `RECORD_AUDIO`, `FOREGROUND_SERVICE_MICROPHONE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION` *(device audio)*, `VIBRATE`, `:core:media-ffmpeg` (~30–35 MB). |
| **Audio Studio** (`:apps:audio-studio`) | `dev.knoir.audiostudio` | Record, Audio Editor, Decibels *(guitar-less audio suite)* | Google Play, F-Droid | `RECORD_AUDIO`, `FOREGROUND_SERVICE_MICROPHONE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION` *(device audio)*, `VIBRATE`, `:core:media-ffmpeg` (~30–35 MB). |
| **Audio Recorder** (`:apps:audio-recorder`) | `dev.knoir.recorder` | Record (standalone voice/audio recorder) | Google Play, F-Droid | `RECORD_AUDIO`, `FOREGROUND_SERVICE_MICROPHONE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION` *(device audio)*, `VIBRATE`, `:core:media-ffmpeg` (~30–35 MB). |
| **Music** (`:apps:music`) | `dev.knoir.music` | Music (standalone offline player) | Google Play, F-Droid | Audio media read, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE_DATA_SYNC`, optional `BIND_NOTIFICATION_LISTENER_SERVICE`, `:core:ml-whisper` *(57 MB — or optional/F-Droid-only)*. |
| **Camera** (`:apps:camera`) | `dev.knoir.camera` | Camera (root) + integrated Colors live sampler (Photo, Video, Night Sight, QR, OCR Doc Scan, ONNX Vision) | Google Play, F-Droid | `CAMERA`, `RECORD_AUDIO`, `VIBRATE`, `:core:ml-vision` (29 MB) + `:core:ml-ocr` (12 MB). |
| **Gallery** (`:apps:gallery`) | `dev.knoir.gallery` | Gallery (root) with integrated Viewer, Image Editor, Video Editor & Colors picker *(no tool drawer)* | Google Play, F-Droid | Media read/write (`MediaStore`), `FOREGROUND_SERVICE_DATA_SYNC`, `:core:ml-vision` (29 MB), `:core:ml-ocr` (12 MB), `:core:media-ffmpeg`. |
| **Screen Recorder** (`:apps:screen-recorder`) | `dev.knoir.screenrecorder` | Screen Recorder (standalone) | Google Play, F-Droid | `FOREGROUND_SERVICE_MEDIA_PROJECTION`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`. Tiny APK (~10–12 MB). |
| **Math & Measure** (`:apps:math`) | `dev.knoir.math` | Calculate, Ruler, Units, Elements | Google Play, F-Droid | `VIBRATE` only. Zero sensitive permissions. Tiny APK (~10–12 MB). |
| **Board Games** (`:apps:games`) | `dev.knoir.games` | Chess, Checkers, Tic-Tac-Toe, Dice | Google Play, F-Droid | `VIBRATE` only. Zero sensitive permissions. Tiny APK (~10–12 MB). |
| **Bluetooth Remote** (`:apps:bt-remote`) | `dev.knoir.remote` | Remote (standalone) | Google Play, F-Droid | `BLUETOOTH_*` (+ legacy `ACCESS_FINE_LOCATION` ≤ API 30), `VIBRATE`. Tiny APK. |
| **Bluetooth Gamepad** (`:apps:bt-gamepad`) | `dev.knoir.gamepad` | Gamepad (standalone) | Google Play, F-Droid | `BLUETOOTH_*` (+ legacy `ACCESS_FINE_LOCATION` ≤ API 30), `VIBRATE`. Tiny APK. |
| **OBD2 Scanner** (`:apps:obd2`) | `dev.knoir.obd2` | OBD2 (standalone) | Google Play, F-Droid | `BLUETOOTH_*` (+ legacy `ACCESS_FINE_LOCATION` ≤ API 30). Tiny APK. |
| **Terminal** (`:apps:terminal`) | `dev.knoir.terminal` | Terminal + pure-Kotlin Wireless ADB (standalone) | F-Droid, GitHub *(Play unlikely)* | `INTERNET`, `ACCESS_NETWORK_STATE` (local LAN/loopback ADB). Tiny APK. |
| **Files Pro** (`:apps:files-pro`) | `dev.knoir.files` | Files + Archive + Document Viewer + Text Editor + Viewer + Convert *(full power)* | Personal, GitHub, F-Droid | `MANAGE_EXTERNAL_STORAGE`, `REQUEST_INSTALL_PACKAGES`, `FOREGROUND_SERVICE_DATA_SYNC`, FFmpeg/OCR/Whisper *(optional/configurable)*. |

---

### 1.2 Open Design Decisions (To Finalize Before Phase 5)

#### A. Stripped-Down Office Suite (Play-Store-Friendly)
Goal: A clean, lightweight document & text suite that **never requests `MANAGE_EXTERNAL_STORAGE`** so it passes Google Play review effortlessly.

- **Proposed tools:** **Document Viewer** (PDF, Office, markup, annotations), **Text Editor** (plain text & code), **Archive** (`.zip`/`.tar`/`.gz` via SAF `DocumentFile` / `Uri` streams).
- **Storage model:** Android **Storage Access Framework (SAF)** (`ACTION_OPEN_DOCUMENT`, `ACTION_CREATE_DOCUMENT`, `ACTION_OPEN_DOCUMENT_TREE`) + "Open with..." `content://` intents.
- **Open questions:**
  - Should **Notes** stay strictly in **Productivity**, or also have a lightweight `.text`/Markdown bridge here?
  - Should **Document Viewer** include the 12 MB PaddleOCR module (for clickable link/text OCR on scanned PDFs) or omit OCR in the Play Office build to stay tiny (~15 MB)?

#### B. Remaining Open Items (Music Whisper & Lifestyle/Misc)
- **Music (`:apps:music`) Whisper `.lrc` model (57 MB):** Decide whether the Play Store build bundles `:core:ml-whisper` (~65 MB AAB) or omits Whisper on Play to stay ~12 MB while keeping Whisper in F-Droid / Full Toolbox.
- **Lifestyle & Misc (Recipes, Plants, Stars, Good, Codes):** Keep in **Toolbox (Full)** initially; any tool with strong standalone appeal (e.g., **Codes** for QR/barcodes, **Recipes**, **Plants**, **Stars**) can trivially become a thin `:apps:*` module later once `:core:shell` is in place.

---

## 2. Target Gradle Multi-Module Architecture

```text
toolbox/
├── build-logic/                  # Gradle convention plugins (Android app/lib, Compose, R8,
│                                 # deterministic StripUnusedMaterialIcons, signing, 16KB packaging)
├── core/
│   ├── design/                   # Material 3 Theme, Hexagonify, BackgroundTextureRenderer,
│   │                             # ToolboxTopBar, ToolboxPillNavigationBar, SlimDotSlider,
│   │                             # ToolboxDialogs, ToolboxEmptyState, ToolboxFormatters,
│   │                             # ToolboxWidgetKit, BackgroundTextureWidgets
│   ├── common/                   # ToolboxLogger, ToolboxFileProvider, IncomingFileResolver,
│   │                             # NavigationPreferences, PhysicalDockOrientation,
│   │                             # AppPermissionsAndErrorLogs, ToolboxBackupEngine,
│   │                             # BackgroundProcessEngine, ToolboxCatalogLoader
│   ├── shell/                    # ToolId / ToolDescriptor / ToolRegistry SPI,
│   │                             # MainActivityBase, MainScreen (hides drawer for single-tool apps),
│   │                             # ToolRouter, HomeScreenShortcuts, StandaloneTaskManager,
│   │                             # UnifiedSettingsScreen, CrossToolNavigator (in-app or Intent fallback)
│   ├── ml-ocr/                   # onnxruntime + assets/ocr/ (12 MB) + ToolboxOcrEngine
│   ├── ml-vision/                # onnxruntime + assets/models/ (29 MB) + ToolboxVisionEngine
│   ├── ml-whisper/               # whisper-android + assets/whisper/ (57 MB)
│   ├── media-ffmpeg/             # ffmpeg-kit-16kb + Media3 Transformer helpers
│   └── bluetooth-hid/            # Shared BluetoothHidProtocol & BluetoothHidSession
├── feature/
│   ├── productivity/             # Notes, To Do, Calendar + AppWidgets + CustomRecurrence
│   ├── guitarist/                # Tuner, Chords, Metronome + AppWidget
│   ├── audio-recorder/           # Record + AppWidget (reused by :apps:audio-recorder, :apps:audio-studio, :apps:guitarist)
│   ├── audio-editor/             # Audio Editor + Decibels (reused by :apps:audio-studio, :apps:guitarist)
│   ├── music/                    # Offline Music Player + MediaSession + AppWidget
│   ├── math/                     # Calculate, Ruler, Units, Elements + AppWidget
│   ├── games/                    # Chess, Checkers, Tic-Tac-Toe, Dice + AppWidget
│   ├── bt-remote/                # BluetoothRemoteScreen & ViewModel (depends on :core:bluetooth-hid)
│   ├── bt-gamepad/               # BluetoothGamepadScreen (depends on :core:bluetooth-hid)
│   ├── obd2/                     # OBD2 BLE scanner & ELM327 engine
│   ├── terminal/                 # Terminal + dev.knoir.toolbox.adb (pure-Kotlin Wireless ADB)
│   ├── office/                   # Document Viewer, Text Editor, Archive (SAF-capable)
│   ├── files/                    # FileManagerEngine, FilesScreen, Convert
│   ├── colors/                   # Color Picker, live camera sampler, WCAG contrast & harmonies (reused by :apps:camera, :apps:gallery, :apps:toolbox)
│   ├── camera/                   # Camera2PreviewHost, CameraEngine, CameraScreen, CameraWidgets
│   ├── gallery/                  # Gallery + Viewer + Image Editor + Video Editor (seamless in-app editors)
│   ├── screen-recorder/          # Screen Recorder + ScreenRecorderForegroundService + AppWidget
│   ├── lifestyle/                # Recipes, Plants, Stars
│   └── misc/                     # Good, Codes, Search
└── apps/
    ├── toolbox/                  # Full 40-tool app (replaces current :app)
    ├── productivity/             # Depends on :core:shell + :feature:productivity
    ├── guitarist/                # Depends on :core:shell + :feature:guitarist + :feature:audio-recorder + :feature:audio-editor
    ├── audio-studio/             # Depends on :core:shell + :feature:audio-recorder + :feature:audio-editor
    ├── audio-recorder/           # Single-tool standalone (drawer hidden)
    ├── music/                    # Single-tool standalone (drawer hidden)
    ├── camera/                   # Camera root + integrated :feature:colors (drawer hidden)
    ├── gallery/                  # Gallery root + integrated Viewer/Image/Video Editors + :feature:colors (drawer hidden)
    ├── screen-recorder/          # Single-tool standalone (drawer hidden)
    ├── math/                     # Depends on :core:shell + :feature:math
    ├── games/                    # Depends on :core:shell + :feature:games
    ├── bt-remote/                # Single-tool standalone (drawer hidden)
    ├── bt-gamepad/               # Single-tool standalone (drawer hidden)
    ├── obd2/                     # Single-tool standalone (drawer hidden)
    ├── terminal/                 # Single-tool standalone (drawer hidden)
    ├── office/                   # Play-friendly SAF office suite
    └── files-pro/                # Full-perm power Files bundle
```

### Why Heavy Capability Modules (`:core:ml-*`, `:core:media-ffmpeg`) Matter
In Android Gradle, assets inside a library module are **only packaged into apps that depend on that library**. Moving `assets/ocr/`, `assets/models/`, and `assets/whisper/` into `:core:ml-ocr`, `:core:ml-vision`, and `:core:ml-whisper` automatically guarantees:
- `:apps:games`, `:apps:math`, `:apps:guitarist`, `:apps:productivity`, `:apps:bt-*`, and `:apps:terminal` contain **0 MB** of ML models and **0** FFmpeg/ONNX native `.so` binaries.
- Only apps that explicitly opt into OCR, Vision, Whisper, or FFmpeg pay the APK size cost.

---

## 3. Core Decoupling Refactors Required

Inspecting the current `:app` codebase revealed **6 central coupling points** that must be abstracted before features can move out cleanly:

1. **Replace hardcoded `enum class Tool` (`ui/main/Tool.kt`) with a `ToolRegistry` SPI:**
   - Currently `Tool` is a closed 40-value enum referenced by `MainScreen`, `ToolRouter`, `NavigationPreferences`, `HomeScreenShortcuts`, and `SettingsScreen`.
   - Refactor to `data class ToolDescriptor(val id: ToolId, val title: String, val icon: ImageVector, val category: ToolCategory, val orientation: Int, val defaultHidden: Boolean, ...)` + `interface ToolFeature` registered by each `:apps:*` module at startup.
   - **Single-tool standalone mode:** When `ToolRegistry.tools.size == 1`, `MainScreen` automatically omits the pull-up bottom tool drawer, Search launcher, and drawer customization settings.
2. **Decouple `MainActivity.kt` deep-link & widget dispatch:**
   - Currently `MainActivity.applyIncomingToolActions(...)` directly imports 20+ tool engines (`NotesEngine`, `TodoListEngine`, `MusicPlayerEngine`, `CameraEngine`, `GuitarTunerEngine`, etc.).
   - Replace with a `ToolLaunchHandler` interface implemented by each feature module and queried via `ToolRegistry`.
3. **Decouple `CrossToolFileHost.kt` & `CrossToolActions.kt`:**
   - Currently `CrossToolFileHost` directly instantiates 13 tool screens (`FileConverterScreen`, `ImageEditorScreen`, `VideoEditorScreen`, `AudioEditorScreen`, `ArchiveScreen`, `PdfViewerScreen`, `MusicPlayerScreen`, `GalleryScreen`, `ColorPickerScreen`, `FilesScreen`, `TextEditorScreen`, etc.).
   - Replace with `interface CrossToolNavigator`:
     - If the target `ToolId` is registered in the current app → open it in-app as a sub-screen (preserving today's exact UX).
     - If not registered → fire a standard Android `ACTION_VIEW` / `ACTION_EDIT` / `ACTION_SEND` `Intent` via `FileProvider` (so sibling apps installed on the device still interoperate seamlessly).
   - Move `FileManagerEngine.getMimeType` / `isImageFile` / `isVideoFile` helpers used by `CrossToolActions` into `:core:common` so non-Files apps don't depend on `FileManagerEngine`.
4. **Split monolithic `SettingsScreen.kt` (~171 KB) & `AppPermissionsAndErrorLogs.kt`:**
   - Each `ToolFeature` contributes its own `ToolSettingsSection` composable and declares its required `AppPermission` set.
   - `Global Settings` automatically hides sections that don't apply (e.g., no "Drawer Layout" in single-tool apps; no "Live Album-Art Theme" unless Music/NotificationListener is present; no Camera/Bluetooth permissions in Board Games).
5. **Side-by-side installation safety (zero manifest collisions):**
   - Every `:apps:*` module has its own `applicationId`, launcher icon, and trimmed `AndroidManifest.xml`.
   - All `FileProvider` authorities already use `${applicationId}.fileprovider` (verify in every manifest & widget).
   - Ensure AppWidget providers, BroadcastReceivers, custom intent actions, and shortcut IDs are scoped by `context.packageName` / `${applicationId}` so installing **Toolbox** + **Productivity** + **Guitarist Toolkit** on the same phone never collides.
   - **Shared data compatibility:** Keep human-readable `.text` formats (`/Notes`, `/ToDo/to-do.text`) and JSON backup schemas compatible across **Toolbox** and **Productivity**.
6. **Per-app `StripUnusedMaterialIconsTask` in `build-logic`:**
   - Move the deterministic `StripUnusedMaterialIconsTask` from `app/build.gradle.kts` into a `build-logic` convention plugin that scans the transitive Kotlin sources of each `:apps:*` module (or each module's own icon usage) so every app stays deterministic (F-Droid compliant) and stripped of unused Material icons.

---

## 4. Phased Migration Roadmap

Each phase keeps **`:apps:toolbox` (the full 40-tool app) compiling and passing tests at every commit**.

### Phase 0: Finalize Naming & Scope
- [ ] Confirm `applicationId` naming convention (`dev.knoir.<app>` vs. `dev.knoir.toolbox.<app>`).
- [ ] Confirm Office Suite scope (Document Viewer + Text Editor + Archive; with or without 12 MB OCR).
- [ ] Confirm **Music** Whisper inclusion on Play.
- [ ] Confirm whether `app/` is renamed to `apps/toolbox/` immediately or at the end (keeping `:app` as a temporary alias avoids disrupting existing muscle memory/scripts).

### Phase 1: Build Logic & Core Foundation
- [ ] Create `build-logic/` with convention plugins:
  - `toolbox.android.application` (compileSdk 36, minSdk 24, targetSdk 36, `arm64-v8a`, 16 KB `jniLibs`, `dependenciesInfo = false`, signing config, R8/ProGuard, `fastDebug`, `runDebug`)
  - `toolbox.android.library`
  - `toolbox.android.compose`
- [ ] Extract `:core:design` (theme, `ToolboxTopBar`, `ToolboxPillNavigationBar`, `SlimDotSlider`, dialogs, formatters, widget kit, textures).
- [ ] Extract `:core:common` (logger, `ToolboxFileProvider`, file MIME helpers, permissions model, preferences base, background process base, backup base).
- [ ] Verify `./gradlew :app:assembleFastDebug :app:test` passes identically.

### Phase 2: Decouple App Shell (`:core:shell`)
- [ ] Introduce `ToolId`, `ToolDescriptor`, `ToolFeature`, and `ToolRegistry`.
- [ ] Refactor `MainActivity`, `MainScreen`, `ToolRouter`, `HomeScreenShortcuts`, and `StandaloneTaskManager` into `:core:shell` with single-tool mode support (auto-hide drawer).
- [ ] Refactor `CrossToolFileHost` / `CrossToolActions` behind `CrossToolNavigator` with Intent fallback.
- [ ] Modularize `UnifiedSettingsScreen` / `SettingsScreen` so tool settings & permission lists are contributed by `ToolFeature`.
- [ ] Verify all 40 tools, shortcuts, widgets, and cross-tool handoffs still work in full Toolbox.

### Phase 3: Pilot Bundles (Prove End-to-End Multi-Module Flow)
Start with the cleanest, lowest-permission bundles to validate APK size, manifest trimming, R8 release builds, and side-by-side installation:
- [ ] Extract `:feature:games` → build `:apps:games` (**Board Games**).
- [ ] Extract `:feature:math` → build `:apps:math` (**Math & Measure**).
- [ ] Extract `:feature:productivity` → build `:apps:productivity` (**Productivity**).
- [ ] Extract `:core:media-ffmpeg`, `:feature:guitarist`, `:feature:audio-recorder`, and `:feature:audio-editor` → build `:apps:guitarist` (**Guitarist Studio**), `:apps:audio-studio` (**Audio Studio**), and `:apps:audio-recorder` (**Audio Recorder**).
- [ ] Verify release `.aab` / `.apk` sizes (~10–15 MB for non-FFmpeg apps; ~30–35 MB for FFmpeg audio apps), merged manifests (zero stray permissions), 16 KB alignment, and side-by-side install alongside full Toolbox.

### Phase 4: Standalone Hardware & System Apps
- [ ] Extract `:core:bluetooth-hid`, `:feature:bt-remote`, `:feature:bt-gamepad`, `:feature:obd2`.
- [ ] Create `:apps:bt-remote`, `:apps:bt-gamepad`, `:apps:obd2` (single-tool shell, drawer hidden).
- [ ] Extract `:feature:terminal` (including `dev.knoir.toolbox.adb`) → create `:apps:terminal` (F-Droid / GitHub target).

### Phase 5: Heavy-Asset, Office & Files Split
- [ ] Extract `:core:ml-ocr`, `:core:ml-vision`, `:core:ml-whisper`, `:core:media-ffmpeg` (moving the 98 MB of assets out of `:app`).
- [ ] Extract `:feature:office` (SAF-based Document Viewer, Text Editor, Archive) → create `:apps:office` (Play-friendly, no `MANAGE_EXTERNAL_STORAGE`).
- [ ] Extract `:feature:files` → create `:apps:files-pro` (full-permission power Files bundle).
- [ ] Extract `:feature:music` → create `:apps:music` (**Music** standalone).
- [ ] Extract `:feature:colors`, `:feature:camera` → create `:apps:camera` (**Camera** + integrated Colors, drawer hidden).
- [ ] Extract `:feature:gallery` (Gallery + Viewer + Image Editor + Video Editor) → create `:apps:gallery` (**Gallery** + integrated Colors, drawer hidden).
- [ ] Extract `:feature:screen-recorder` → create `:apps:screen-recorder` (**Screen Recorder** standalone).
- [ ] Extract `:feature:lifestyle` & `:feature:misc`; convert `:app` into thin `:apps:toolbox` assembling all feature modules.

### Phase 6: Store Assets, Release Pipeline & Rollout
- [ ] Per-app Fastlane metadata directories (`store/metadata/<app>/en-US/...`) and distinct launcher icons.
- [ ] Shared Gradle release helper tasks (e.g., `./gradlew bundleAllPlayApps`, `./gradlew assembleAllFdroidApks`).
- [ ] Roll out to Google Play in waves (start with 1–2 zero-permission apps like **Board Games** / **Math & Measure** or **Productivity** to clear the 14-day / 12-tester closed test smoothly before scaling up).
