# Toolbox 🧰

A modern, offline-first multi-tool utility app for Android built with **Jetpack Compose**, **Material 3**, and **Kotlin**.

Toolbox consolidates 40 everyday utilities—from notes, tasks, and calendar planning to media editing, music playback, measurement, board games, and hardware tools—into a single private, customizable app with zero analytics or network requests.

---

## 🛠️ Included Tools

40 tools organized into 12 categories. Tools marked `†` are hidden by default and can be enabled in **Settings** (or launched anytime via **Search**).

| Tool | Category | Summary |
| :--- | :--- | :--- |
| **🔢 Calculate** | Math | Scientific & standard calculator with pull-up calculation history, memory registers, and 2D function graphing (tracing, tangents, roots, intersections, integrals). |
| **📏 Ruler** | Math | Calibrated on-screen ruler (metric & imperial), caliper, pitch gauge, protractor, and 2-axis spirit level. |
| **📐 Units** `†` | Math | Two-way unit converter covering 45 units across Length, Weight, Temperature, Volume, Speed, and Data. |
| **🧪 Elements** `†` | Math | Interactive 118-element Periodic Table with temperature phase simulator, Bohr shell diagrams, molar mass calculator, and AppWidget. |
| **🗒️ Notes** | Productivity | Offline Keep-style notes & nested checklists saved as `.text` files in `/Notes`, with colors, labels, pinning, and AppWidget. |
| **📝 To Do** | Productivity | Offline task & nested subtask manager backed by `/ToDo/to-do.text`, with scheduling (shown in Tasks only when due), custom recurrence (auto-rescheduling on completion or deletion), alarm reminders, pull-up saved task templates, and a configurable AppWidget (Tasks, Scheduled, or Unscheduled). |
| **📅 Calendar** | Productivity | Schedule, Month, Week, and Day planner with gated two-way Android calendar sync, optional Toolbox event reminder notifications (with 10-minute snooze), projected To Do tasks, `.ics` import/export, and 2 AppWidgets. |
| **📷 Camera** | Media | Photo (multi-frame Night Sight with pyramid tile alignment, highlight recovery, shadow chroma denoise, Android 12+ `EXTENSION_NIGHT` support & front Screen Fill-Light, low-overhead ambient YUV QR/barcode scanning with smart one-tap actions, plus filters, aspect ratios, grids & self-timer), Video (with low-light AE auto-FPS), seamless multi-lens optical zoom (`Ultra` / `Wide` / `Tele`), ML-powered PaddleOCR document scanner, live ONNX Vision (`YOLOX-Tiny` + `MobileNetV4`), Smart AF, and AppWidget. |
| **🏞️ Gallery** | Media | Photo & video organizer with pinchable grid density, inline muted video previews, on-device ONNX Vision & PaddleOCR smart tag search, and editor handoffs. |
| **🖥️ Screen Recorder** `†` | Media | One-tap full-screen or single-app H.264 recorder with Mic, Device, and Combined audio options, Video Editor handoff, and AppWidget. |
| **🎧 Music** | Audio | Offline music player with `MediaSession` integration, dynamic Home feed with playlist pinning (6 generated ~1-hour mixes + shuffled-in user playlists & dynamic favorites-preferred artist/album mixes), 1:1 draggable mini-player & pull-up playback queue, contextual ~1-hour **Mix** generation for songs/artists/albums/genres, experimental on-demand Whisper `.lrc` lyrics generation, live synced lyrics editor, dynamic album-art theming, and AppWidget. |
| **🎙️ Record** | Audio | Voice & audio recorder (M4A, WAV, AAC, OGG, 3GP) with live waveform, searchable library, mini player, and AppWidget. |
| **🔊 Decibels** `†` | Audio | Real-time dB SPL sound level meter with rolling history graph, min/avg/max stats, and calibration offset. |
| **🎚️ Audio Editor** `†` | Audio | Waveform editor with trim, cut, gain/normalize, fade envelopes, speed/pitch resampling, reverse, metadata editing, and multi-format export. |
| **📁 Files** | Files | Offline file manager with list/pinchable grid views, image & video media thumbnails backed by a dedicated directory-scoped cache, breadcrumbs, removable drive hot-plug & eject support, text/code editor, MD5 inspector, folder shortcuts, and cross-tool handoffs. |
| **🔄 Convert** `†` | Files | Offline 35-format converter (image, audio, video, document, archive) using Android/Media3 APIs, FFmpeg, PaddleOCR (ONNX), and Whisper speech-to-text. |
| **📄 Document Viewer** `†` | Files | Paginated viewer for PDF, text/markup, and Office documents with continuous scrolling, clickable hyperlinks/emails/phone numbers, freehand drawing, text annotations, and annotated PDF export. |
| **📝 Text Editor** `†` | Files | Plain-text and code file editor with monospace formatting, undo/redo history, live-highlighted case-sensitive find & replace, line/character counts, and read-only safety for large (>2 MB) files. |
| **🗜️ Archive** `†` | Files | Explorer, extractor, and compressor for `.zip`, `.tar`, `.tar.gz`, and `.gz`, supporting AES-256 / ZipCrypto password encryption and in-archive previews. |
| **🖼️ Viewer** `†` | Design | Full-screen image and animated GIF/WebP viewer with pinch-to-zoom, double-tap zoom, folder paging, pull-up OCR/QR & file info inspector, and live color picker. |
| **🖌️ Image Editor** `†` | Design | Non-destructive photo editor with crop/rotate/flip, color adjustments, filters, freehand drawing, text overlays, and PNG/JPEG export. |
| **🎬 Video Editor** `†` | Design | Offline video trimmer and editor with filmstrip timeline, lossless stream-copy trim/mute, crop/rotate, speed, audio fades, filters, and MP4/GIF/M4A export. |
| **🎨 Colors** `†` | Design | HSV color picker, live camera sampler, HEX/RGB/HSV/HSL/CMYK converter, WCAG 2.1 contrast checker, and color harmony generator. |
| **🍽️ Recipes** | Lifestyle | Offline recipe book (38+ preloaded recipes) with time-of-day meal suggestions, serving scaler, ingredient checklists, and AppWidget. |
| **🌱 Plants** | Lifestyle | 12-month planting & harvest schedule (48+ preloaded plants) with care guides, custom entries, and AppWidget. |
| **🌙 Stars** `†` | Lifestyle | Offline astrology & daily horoscopes, Big Three natal chart wheel, AR **Night Sky** constellation camera overlay, lunar phases, synastry, and AppWidget. |
| **♟️ Chess** | Games | Full-rules offline chess (castling, en passant, pawn promotion, check/checkmate/stalemate & draw detection) with 3-tier iterative-deepening alpha-beta AI (transposition table, check-aware quiescence search, tapered middlegame/endgame evaluation, and opening book), 2-player pass-and-play, SAN move history, captured material tracker, board flip, and undo. |
| **🔴 Checkers** | Games | Classic 8×8 American checkers (draughts) with mandatory jumps, multi-jump chains, king crowning, 3-tier AI bot, 2-player pass-and-play, board flip, undo, and session scoreboard. |
| **❌ Tic-Tac-Toe** | Games | Classic 3×3 and zero-draw **Infinity** (3-piece vanishing) Tic-Tac-Toe with Easy, Medium, and Unbeatable Minimax AI, 2-player mode, animated strokes & win lines, undo, and scoreboard. |
| **🎸 Tuner** | Instruments | Real-time chromatic pitch detector with autocorrelation DSP, reference tone generator, 22 tuning presets, and AppWidget. |
| **🎼 Chords** | Instruments | Algorithmic chord voicing & fingering solver across 7 instruments, reverse chord finder, 20 scale/mode diagrams, strum synthesis, and songbook. |
| **⏱️ Metronome** `†` | Instruments | Low-latency PCM metronome (10–300 BPM) with pendulum visual, tap tempo, time signatures, subdivisions, and haptic pulse. |
| **📺 Remote** | Devices | Bluetooth HID remote for TVs and PCs with pull-up device scanner, D-Pad, media/volume controls, wireless keyboard, and touchpad / gyroscope air-mouse. |
| **🎮 Gamepad** `†` | Devices | Bluetooth HID wireless game controller with pull-up device scanner, dual thumbsticks, D-Pad, ABXY (with layout flip), shoulder triggers, and haptic feedback. |
| **🚗 OBD2** `†` | Devices | BLE ELM327 vehicle diagnostics scanner with pull-up adapter scanner, live Mode 01 gauges/telemetry, trouble code scanner & MIL reset, VIN decoder, I/M readiness, and Demo mode. |
| **🎲 Dice** | Misc | Tabletop RPG polyhedral dice roller (D4–D100) with 3D physics, Advantage/Disadvantage, presets, searchable structured SRD 5.2.1 spell & weapon stat cards, and D20 AppWidget. |
| **😊 Good** | Misc | Minimalist daily encouragement canvas with smart repeat avoidance and a compact refreshable AppWidget. |
| **📱 Codes** | Misc | Standalone QR code & 1D/2D barcode generator (all 13 formats, structured Wi-Fi/Contact/Email/Phone/SMS templates), saved codes wallet with favorites & search, fullscreen brightness-boost display, PNG export, and image decoder. |
| **🔍 Search** | System | Universal launcher with one-tap Home Screen shortcut pinning and instant evaluator for math, units, colors, dice formulas, user data, and built-in tool catalogs. |
| **💻 Terminal** `†` | System | Local Android shell (`/system/bin/sh`) plus pure-Kotlin Wireless ADB (`uid=2000`) with TLS 1.3 + SPAKE2 pairing, `shell,v2` execution, built-in `adb` CLI commands, extra keys, and command presets. |
| **⚙️ Settings** | System | Accessible from the top-right Settings gear on every tool (hidden from the tool drawer) via a reusable, capability-driven **Grouped Quick-Hub** (`AppSettingsConfig`) ready for standalone & bundled app modules: inline active-tool controls (including capability-scoped per-tool Cache Clear, cross-compatible JSON Backup/Restore, and Reset) & 1-tap Theme Mode at the top, plus categorized drill-down sub-pages for **Colors & Style** (Material You / Star Sign / live album-art colors, accent harmonies, 13 textures, Hexagonify), **Navigation & Tools** (sorting, density, visibility & Home Screen shortcuts), scoped **Permissions**, **Backup & Restore**, **Error Logs**, **License & Attributions**, and Style AppWidget. |

---

## ✨ Highlights

- **Customizable Pull-Up Drawer**: Permanently anchored to the bottom of the device with adjustable grid density (3–6 columns) and 4 organization modes (**Manual** drag-and-drop, **Tool Categories**, **Usage**, and **Alphabetical**).
- **Rich Theming & Style**: Material You dynamic colors, custom hex seeds, **Current Star Sign** color, live Music Player / system media album-art theming, automatic accent harmonies, 13 procedural background textures, and a **Hexagonify** shape toggle (turning circles and pills into hexagons and cards & Home Screen AppWidgets into chamfered octagons).
- **Home Screen Shortcuts & 16 AppWidgets**: Pin any tool or folder as a standalone Home Screen shortcut, or add AppWidgets for **Notes**, **To Do**, **Calendar Schedule**, **Calendar Month**, **Music Player**, **Record**, **Camera Modes**, **Screen Recorder**, **Recipe Suggestions**, **Planting Schedule**, **Guitar Tuner**, **D20 Roller**, **Periodic Table**, **Stars**, **Good**, and **Style**.
- **Cross-Tool Handoffs & "Open with..."**: Seamlessly pass files and content between tools. File-handling tools register dedicated Android **"Open with..."** entries, and sharing generates rich image/video thumbnail previews via `ToolboxFileProvider`.
- **Edge-to-Edge & Smart Orientation**: Full gesture navigation, predictive back, pinch-to-zoom grid density, horizontal pill-bar paging, and per-tool orientation policies (portrait-locked for handheld utilities, free rotation for wide-canvas tools).
- **Resilient Background Processing**: Heavy tasks—including Gallery smart indexing, Music library & lyrics indexing, Whisper transcription, File Converter, Video/Audio exports, and Archive operations—run under a unified `dataSync` foreground service with ongoing progress notifications (when notification permission is granted) so Android does not kill them while the app is in the background.
- **100% Offline & Private**: Zero analytics, telemetry, or external network requests—all ONNX vision (`YOLOX-Tiny` & `MobileNetV4`), PaddleOCR (ONNX), Whisper transcription, DSP, and file processing run locally on-device.

---

## 🎨 Design Guidelines

See [DESIGN_LANGUAGE.md](DESIGN_LANGUAGE.md) and [AGENTS.md](AGENTS.md) for Material 3 color tokens, typography, standard shapes, shared components (`ToolboxTopBar`, `ToolboxPillNavigationBar`, `SlimDotSlider`), and UI conventions.

---

## 📄 Custom `.text` File Format

**Notes** (individual files in `/Notes`) and **To Do** (single `/ToDo/to-do.text` file) store data as human-readable UTF-8 `.text` files—a lightweight Markdown superset:

1. **Title**: First non-blank line prefixed with `# `.
2. **Body**: Standard Markdown text or checklist items (`- ` for unchecked/active, `+ ` for checked/completed). Nested items use leading tabs (`\t` in Notes; one `\t` per depth level in To Do).
3. **Labels Footer** *(Notes)*: Final non-blank line with comma-separated `#Label` tokens (the `#` prefix is hidden in the UI).

```text
# Camping Checklist

- Tent
	- Rainfly & stakes
	+ Titanium pegs
+ Sleeping bag
- Water filter

#outdoors, #weekend trip
```

---

## 🏗️ Tech Stack

- **Language & UI**: [Kotlin](https://kotlinlang.org/) 2.3 (JVM 17), [Jetpack Compose](https://developer.android.com/jetpack/compose), Material 3
- **Architecture & Navigation**: MVVM (`StateFlow`, Coroutines), custom Compose tool scaffold & standalone task routing
- **Build**: Gradle 9.x, AGP 9.x, Version Catalogs (`gradle/libs.versions.toml`)
- **Media & ML**: AndroidX Media3, `MediaCodec`, `PdfRenderer`/`PdfDocument`, 16KB-aligned FFmpeg (`ffmpeg-kit-16kb`), offline Whisper (`ggml-base-q5_1.bin`), ONNX Runtime Vision (`yolox_tiny.onnx` COCO 80-class Object Detection & `mobilenetv4_conv_medium_quantized.onnx` ImageNet 1,000-class Image Classification), PaddleOCR PP-OCRv5 on ONNX Runtime (`ppocrv5_det_mobile.onnx` + `ppocrv5_rec_latin_mobile.onnx`, adaptive multi-pass OCR with auto-deskew, contrast/sharpen enhancement & multi-orientation recovery), ZXing
- **Audio & Hardware**: `AudioTrack` PCM synthesis, autocorrelation pitch/dB DSP, Bluetooth HID Peripheral (Remote & Gamepad), BLE GATT (ELM327 OBD2)

---

## 📁 Repository Structure

```text
toolbox/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── kotlin/dev/knoir/toolbox/
│       │   │   ├── MainActivity.kt         # Entry point & standalone shortcut router
│       │   │   └── ui/
│       │   │       ├── main/               # MainScreen, bottom drawer, shortcuts & preferences
│       │   │       ├── theme/              # Material 3 theme, dynamic colors & textures
│       │   │       └── tools/              # 39 tool screens, engines, AppWidgets & shared UI
│       │   └── res/                        # Drawables, adaptive icons, AppWidget layouts & XML
│       ├── test/                           # Local unit tests
│       └── androidTest/                    # Instrumented Compose UI tests
├── gradle/libs.versions.toml               # Dependency version catalog
├── DESIGN_LANGUAGE.md                      # UI design system & component specs
├── AGENTS.md                               # AI agent checklist & guidelines
├── LICENSE                                 # GNU GPL v3.0
└── README.md
```

---

## 🚀 Getting Started

### Prerequisites

- **Android Studio**: Ladybug (2024.2.1) or newer
- **JDK**: 17
- **Android SDK**: `compileSdk` **36**, `minSdk` **24** (Android 7.0), `targetSdk` **36**

### Building & Running

```bash
# Build the minified debug APK
./gradlew assembleDebug

# Build the debug apk when shit's fucked
./gradlew assembleDebug --rerun-tasks --no-build-cache --no-configuration-cache

# Run local unit tests
./gradlew test

# Run Android instrumented tests on an attached device or emulator
./gradlew connectedAndroidTest

# Build (unminified via fastDebug), delta-install, and launch on connected device/emulator
./gradlew runDebug
```

---

## 📋 Permissions

All permissions are used strictly for local hardware, notifications, and storage, and can be audited in **Settings → App Permissions**:

| Permission | Used By |
| :--- | :--- |
| `CAMERA` | **Camera** (photo, video, QR/OCR, Vision), **Colors** (live sampler), **Stars** (Night Sky AR) |
| `READ_CALENDAR` / `WRITE_CALENDAR` | **Calendar** (two-way device calendar sync), **Search** (when authorized) |
| `RECORD_AUDIO` | **Record**, **Camera** (video audio), **Tuner** & **Decibels** (in-memory DSP only) |
| `MANAGE_EXTERNAL_STORAGE` / Storage | **Files**, **Gallery**, **Music**, **Record**, and local media/document editors |
| `BLUETOOTH_*` / `ACCESS_FINE_LOCATION` *(≤ Android 11)* | **Remote** & **Gamepad** (HID), **OBD2** (BLE ELM327), **Music** (audio route) |
| `POST_NOTIFICATIONS` / `SCHEDULE_EXACT_ALARM` / `RECEIVE_BOOT_COMPLETED` | **To Do** & **Calendar** reminders (with reboot persistence), **Music** & **Screen Recorder** controls |
| `BIND_NOTIFICATION_LISTENER_SERVICE` *(optional)* | **Music** & **Settings** (system media controls & live album-art theming) |
| `VIBRATE` | Haptic feedback, beat pulses, and alerts across tools |
| `REQUEST_INSTALL_PACKAGES` | **Files** (launching the system installer for local `.apk` files) |

---

## 📄 License

Licensed under the GNU General Public License v3.0 — see [LICENSE](LICENSE) for details.
