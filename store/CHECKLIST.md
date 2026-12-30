# Unified Publishing Checklist — Toolbox & App Suite (Google Play Store & F-Droid)

Tracking progress toward publishing **Toolbox** (`dev.knoir.toolbox`) and its focused **multi-module app suite** on the **Google Play Store** and **F-Droid** from a **single shared Gradle multi-module repository**.

> **Strategy Decisions:**
> 1. **OCR:** Replace proprietary `com.google.mlkit:text-recognition` with a FOSS OCR engine everywhere.
> 2. **Wireless ADB:** Reimplement Wireless ADB in pure Kotlin and remove the prebuilt `libadb.so` binary everywhere.
> 3. **Store Split (Gradle Multi-Module):** See [MODULARIZATION_PLAN.md](./MODULARIZATION_PLAN.md).
>    - **F-Droid / GitHub Releases:** Ship the full all-in-one **Toolbox** (`dev.knoir.toolbox`) plus power/system standalones (**Files Pro** with `MANAGE_EXTERNAL_STORAGE` + `REQUEST_INSTALL_PACKAGES`, and **Terminal**).
>    - **Google Play Store (and F-Droid):** Ship focused, trimmed bundles and standalones (**Productivity**, **Guitarist Studio**, **Audio Studio**, **Audio Recorder**, **Music**, **Camera**, **Gallery**, **Screen Recorder**, **Math & Measure**, **Board Games**, **Office Suite** [SAF-only], **Bluetooth Remote**, **Bluetooth Gamepad**, **OBD2**) so Play apps avoid `MANAGE_EXTERNAL_STORAGE` / `REQUEST_INSTALL_PACKAGES` rejections and stay lean.

---

## Phase 1: Unified Code & FOSS Engineering

- [x] **Replace ML Kit OCR with a FOSS OCR engine**
  - Removed `com.google.mlkit:text-recognition:16.0.1` from `gradle/libs.versions.toml` and `app/build.gradle.kts` (zero `com.google.mlkit` or `com.google.android.gms` transitive deps remain).
  - Integrated ONNX Runtime Android (`1.32.0`, MIT, 16 KB aligned) + Apache-2.0 PaddleOCR PP-OCRv5 English/Latin mobile models (`ppocrv5_det_mobile.onnx` + `ppocrv5_rec_latin_mobile.onnx`) behind `ToolboxOcrEngine`.
  - Wired into all OCR consumers: **Camera** (Document Scanner), **Gallery** (smart tag indexing), **Viewer** (PDF clickable link OCR), and **Convert** (image/PDF OCR).
  - Removed `com.google.mlkit.**` / `com.google.android.gms.**` keep rules from `app/proguard-rules.pro` and `app/proguard-rules-release.pro`.
- [x] **Reimplement Wireless ADB in pure Kotlin & remove `libadb.so`**
  - Implemented zero-dependency pure-Kotlin Wireless ADB under `dev.knoir.toolbox.adb` (`AdbKeyManager`, `AdbSpake2`, `AdbPairingClient`, `AdbTransport`) using platform `SSLSockets.exportKeyingMaterial` (Android 12+), BoringSSL-compatible SPAKE2 over Ed25519 + AES-128-GCM, `STLS`/legacy `AUTH` handshake, `shell,v2` execution, and built-in `adb` CLI commands in `TerminalController` (retaining existing `NsdManager` mDNS discovery).
  - Deleted `app/src/main/jniLibs/arm64-v8a/libadb.so` (4.9 MB, 4 KB aligned).
  - Switched `jniLibs { useLegacyPackaging = false }` in `app/build.gradle.kts`.
- [x] **Disable AGP's encrypted Google `DEPENDENCY_INFO_BLOCK`**
  - Added `dependenciesInfo { includeInApk = false; includeInBundle = false }` inside `android { ... }` in `app/build.gradle.kts` (required by F-Droid; zero downside on Play Store).
- [x] **Remove `USE_EXACT_ALARM` from `AndroidManifest.xml`**
  - Removed `android.permission.USE_EXACT_ALARM` from `app/src/main/AndroidManifest.xml` and `AppPermission.SCHEDULE_EXACT_ALARM.manifestPermissions` in `AppPermissionsAndErrorLogs.kt`. `SCHEDULE_EXACT_ALARM` handles To Do & Calendar reminders cleanly on both stores.
- [x] **Make `StripUnusedMaterialIconsTask` 100% deterministic**
  - Sorted filtered zip entries by `entry.name` and pinned timestamps with timezone-independent `LocalDateTime.of(1981, 1, 1, 0, 1)` (`ZipEntry.timeLocal`) in `app/build.gradle.kts`; verified identical SHA-256 across `TZ=UTC` and `TZ=America/Chicago`.
- [x] **Audit remaining native/ML dependencies for FOSS, licensing & 16 KB alignment**
  - Ran `./gradlew :app:dependencies --configuration releaseRuntimeClasspath`: confirmed zero `com.google.android.gms` or `com.google.mlkit` dependencies, **but found Google Firelog telemetry** pulled in transitively by `com.google.mediapipe:tasks-vision:1.2.3` → `tasks-core:1.2.3` (`com.google.android.datatransport:transport-backend-cct:3.1.0`, `transport-runtime`, `com.google.firebase:firebase-encoders*`, invoked by `RemoteLoggingClient`).
  - Confirmed `ffmpeg-kit-16kb:6.1.1` (GPL-3.0 in AAR `res/raw/license.txt`), `whisper-android:1.0.0` (MIT), `onnxruntime-android:1.32.0` (MIT), and `mediapipe:tasks-vision:1.2.3` (Apache-2.0) are GPL-3.0 compatible; verified all 15 `arm64-v8a` `.so` libraries have `0x4000` (16 KB) `PT_LOAD` alignment.
  - Documented exact upstream URLs, licenses, sizes, and SHA-256 checksums for all 5 bundled models in `store/MODEL_PROVENANCE.md`.
- [x] **Eliminate MediaPipe Google Firelog telemetry (`com.google.android.datatransport` / `com.google.firebase`)**
  - Replaced `com.google.mediapipe:tasks-vision:1.2.3` (`efficientdet_lite2.tflite` + `efficientnet_lite2.tflite` + 15 MB `libmediapipe_tasks_jni.so`) with pure ONNX Runtime `ToolboxVisionEngine` powered by Apache-2.0 **YOLOX-Tiny** (`models/yolox_tiny.onnx`, 19.3 MB, COCO 80-class) and **MobileNetV4-Conv-Medium** (`models/mobilenetv4_conv_medium_quantized.onnx`, 9.5 MB, ImageNet-1K) — saving ~21 MB overall.
  - Verified zero `mediapipe`, `datatransport`, `firebase`, `gms`, or `mlkit` dependencies in `releaseRuntimeClasspath`; updated `OpenSourceAttributions`, `store/MODEL_PROVENANCE.md`, `README.md`, and unit tests (`ToolboxVisionEngineTest`, `CameraEngineTest`, `OpenSourceAttributionsTest`).

---

## Phase 2: Release Build, Signing & QA

- [x] **Confirm permanent `applicationId` (`dev.knoir.toolbox`) & ABI strategy**
  - Confirmed `knoir.dev` ownership (`dev.knoir.toolbox` is permanent; sibling suite `applicationId`s tracked in [MODULARIZATION_PLAN.md](./MODULARIZATION_PLAN.md)).
  - Confirmed `arm64-v8a`-only (`abiFilters += listOf("arm64-v8a")`) — meets Play Store 64-bit requirement while keeping native ML/FFmpeg size down.
- [ ] **Execute Gradle multi-module split** *(see [MODULARIZATION_PLAN.md](./MODULARIZATION_PLAN.md))*
  - [ ] Extract `build-logic/`, `:core:design`, `:core:common`, `:core:shell`, and isolated capability modules (`:core:ml-ocr`, `:core:ml-vision`, `:core:ml-whisper`, `:core:media-ffmpeg`, `:core:bluetooth-hid`).
  - [ ] Extract `:feature:*` and thin `:apps:*` modules; verify each Play app's merged manifest contains zero stray permissions and only its required assets/native libs.
- [ ] **Configure release signing (`signingConfigs.release`)**
  - [x] Wired `signingConfigs.release` in `app/build.gradle.kts` to read `release.storeFile` / `release.storePassword` / `release.keyAlias` / `release.keyPassword` from `local.properties` or `RELEASE_*` env vars (cleanly falling back to unsigned release builds when unset for F-Droid); added `*.jks`, `*.keystore`, `*.p12`, and `keystore.properties` to `.gitignore`.
  - [ ] Move shared release signing config into `build-logic/` convention plugin so all `:apps:*` modules share the same upload keystore setup.
  - [ ] Generate release/upload keystore with `keytool` (store securely outside git; back up offline) and populate `local.properties`.
  - [ ] Establish `versionCode` / `versionName` bump and git tag (`v1.0.0`) workflow.
- [x] **Verify AAB/APK size & 16 KB ELF alignment**
  - Built `./gradlew :app:bundleRelease :app:assembleRelease`: release `.aab` is **147.94 MB** (~124 MB excluding `BUNDLE-METADATA/` symbols & `proguard.map` — well under Play Store's **200 MB** limit); unsigned release `.apk` is **163.82 MB**.
  - Verified all **14** `arm64-v8a` `.so` libraries inside both `.aab` and `.apk` have `0x4000` (16 KB) ELF `PT_LOAD` alignment, and all 14 uncompressed `.so` entries in the APK are 16 KB zip-offset aligned. Confirmed `DEPENDENCY_INFO` is absent.
- [ ] **Verify F-Droid offline build & scanner compliance**
  - [x] `distributionSha256Sum` is pinned in `gradle/wrapper/gradle-wrapper.properties`.
  - [x] Removed hardcoded macOS `org.gradle.java.home` from tracked `gradle.properties` (moved to local `~/.gradle/gradle.properties`) and verified `./gradlew :app:assembleRelease --offline -Dorg.gradle.java.installations.auto-download=false` succeeds with explicit JDK 17 `JAVA_HOME`.
  - [x] Static pre-scan verified zero proprietary SDK/tracker classes in release `classes.dex`, zero tracked `.DS_Store` files, and only `gradle-wrapper.jar` + the 5 documented FOSS models in git.
  - [ ] Run official `fdroid scanner` (via `fdroidserver` / Docker once Docker Desktop is running) on the source repo and release APK and resolve any errors/warnings.
- [ ] **End-to-end release QA on physical devices**
  - Test the R8-minified release build (`isMinifyEnabled = true`, `isShrinkResources = true`) across all 39 tools, ONNX OCR & Vision (`ToolboxOcrEngine` / `ToolboxVisionEngine`), Whisper transcription, FFmpeg conversions, Kotlin Wireless ADB, Bluetooth HID/BLE, and all 16 AppWidgets.
  - Keep R8 `mapping.txt` (`app/build/outputs/mapping/release/mapping.txt`, also bundled into `app-release.aab`) for Play Console crash symbolication.

---

## Phase 3: Shared Store Metadata, Privacy & Legal

- [ ] **Host a public Privacy Policy URL**
  - Publish a public page (e.g., GitHub Pages) stating 100% on-device processing, zero analytics/telemetry, and explaining why each permission is requested.
  - Link in Play Console and inside **Settings → About**.
- [ ] **Verify GPL v3.0 & third-party attributions**
  - Confirm public Git repository URL + issue tracker.
  - Ensure in-app attributions cover GPL v3.0, FFmpeg, Whisper, MediaPipe, the new FOSS OCR engine, ZXing, and SRD 5.2.1 (CC-BY-4.0 for Dice).
- [ ] **Clean up repo hygiene**
  - Remove tracked `.DS_Store` files if any and ensure `.gitignore` excludes `.DS_Store`, `*.jks`, `*.keystore`, and signing configs.
- [ ] **Create Fastlane metadata & store assets per app** *(reused by F-Droid, IzzyOnDroid, and Google Play under `store/metadata/<app>/en-US/`)*
  - [ ] `title.txt` (≤ 30 chars for Play)
  - [ ] `short_description.txt` (≤ 80 chars)
  - [ ] `full_description.txt` (≤ 4,000 chars)
  - [ ] `changelogs/<versionCode>.txt` (≤ 500 chars)
  - [ ] `images/icon.png` (`512 × 512` PNG, 32-bit, no alpha) — distinct icon per app/bundle
  - [ ] `images/featureGraphic.png` (`1024 × 500` PNG)
  - [ ] `images/phoneScreenshots/*.png` (4–8 focused screenshots per app)
  - [ ] Optional tablet/foldable screenshots for Play large-screen eligibility.

---

## Phase 4: Google Play Store Submission (Focused Bundles & Standalones)

- [ ] **Register Google Play Developer Account**
  - \$25 one-time fee + identity verification (D-U-N-S number if Organization).
- [ ] **Complete Scoped Play Console Policy Declarations & Demo Videos** *(only for apps that request them — zero-permission apps like Board Games & Math & Measure skip these)*
  - [ ] **No `MANAGE_EXTERNAL_STORAGE` or `REQUEST_INSTALL_PACKAGES` on Play:** Isolated to F-Droid/personal **Toolbox** and **Files Pro**; Play **Office Suite** uses SAF only.
  - [ ] **Foreground Service Permissions (per app):**
    - `dataSync`: **Music**, **Gallery** (library/smart indexing & exports)
    - `mediaProjection`: **Screen Recorder**, **Audio Recorder**, **Audio Studio**, **Guitarist Studio** *(device audio capture)*
    - `microphone`: **Guitarist Studio**, **Audio Studio**, **Audio Recorder**
  - [ ] **Reviewer Notes (per app):** Explain optional `BIND_NOTIFICATION_LISTENER_SERVICE` on **Music** (local media controls & live album-art theming only) and local-only `BLUETOOTH_*` on **Remote / Gamepad / OBD2**.
- [ ] **Complete Play Console App Content Forms (per app)**
  - [ ] **Data Safety** (No data collected, no data shared, 100% on-device).
  - [ ] **Content Rating (IARC)**, **Target Audience**, **Ads** (No), **App Access** (No login required), **Gov/Finance/Health** (None).
- [ ] **Enroll in Play App Signing & Roll Out in Waves**
  - [ ] Start Wave 1 with 1–2 low-friction apps (e.g., **Board Games**, **Math & Measure**, or **Productivity**) to clear Internal Testing, Pre-Launch Reports, and the **14-day / 12-tester Closed Testing** requirement smoothly.
  - [ ] Upload signed `.aab` + `mapping.txt` per app and roll out remaining apps in subsequent waves.

---

## Phase 5: F-Droid (& Optional IzzyOnDroid) Submission

- [ ] **(Optional Fast Track) Submit full Toolbox to IzzyOnDroid first**
  - Uses signed FOSS APKs from GitHub Releases and runs `fdroid scanner` automatically—fast dry run before official F-Droid.
- [ ] **Create F-Droid build recipes (`metadata/dev.knoir.*.yml`)**
  - Start with full **Toolbox** (`metadata/dev.knoir.toolbox.yml`), then optionally add **Terminal** (`dev.knoir.terminal`), **Files Pro** (`dev.knoir.files`), and the focused apps.
  - Configure `Categories`, `License: GPL-3.0-only`, `SourceCode`, `IssueTracker`, `Builds`, `AutoUpdateMode: Version`, and `UpdateCheckMode: Tags`.
  - Choose between **F-Droid signing** (default) or **Reproducible Builds** (`Binaries:` pointing to your GitHub Release APK, verified byte-for-byte). *(Note: Play Store APKs will still carry Google Play App Signing's key, so cross-store in-place updates aren't possible regardless.)*
- [ ] **Verify build in F-Droid buildserver Docker container**
  - Run `fdroid build -v -l dev.knoir.toolbox` locally to confirm clean Debian container build.
- [ ] **Open Merge Request on `gitlab.com/fdroid/fdroiddata`**
  - Submit `metadata/dev.knoir.toolbox.yml`, respond to maintainer review, and verify live listing + automatic tag updates.
