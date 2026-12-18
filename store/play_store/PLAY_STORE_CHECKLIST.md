# Google Play Store Publishing Checklist — Toolbox

Tracking progress for publishing **Toolbox** (`dev.knoir.toolbox`) on the Google Play Store.

> **Legend:** `- [ ]` Todo · `- [x]` Done · Update status notes inline as items progress.

---

## 1. Architecture & Build Flavor Decisions

- [ ] **Decide on Gradle product flavors (`play` vs `foss` / `full`)**
  - Allows stripping Play-restricted permissions (`REQUEST_INSTALL_PACKAGES`, `USE_EXACT_ALARM`) or `libadb.so` from the Play Store build while keeping them in GitHub / standalone builds.
- [ ] **Confirm permanent `applicationId` (`dev.knoir.toolbox`)**
  - Verify ownership of `knoir.dev` and confirm this ID is final (cannot be changed after first Play Console upload).
- [ ] **Confirm ABI strategy (`arm64-v8a` only vs adding `armeabi-v7a`)**
  - `app/build.gradle.kts` currently sets `abiFilters += listOf("arm64-v8a")`. 64-bit-only is allowed on Google Play, but excludes older 32-bit-only devices.

---

## 2. Hard Technical Blockers (Upload & Compatibility)

- [ ] **Verify AAB base module download size is under 200 MB**
  - Current `app/src/main/assets/` total is **~92 MB** (`whisper/ggml-base-q5_1.bin` 57 MB + `models/efficientdet_lite2.tflite` 12 MB + `models/efficientnet_lite2.tflite` 23 MB).
  - Build `./gradlew bundleRelease` and inspect the compressed `.aab` download size (using `bundletool get-size total`).
  - If over 200 MB (or close to the limit), move `assets/whisper` and/or `assets/models` into **Play Asset Delivery** (`fast-follow` or `on-demand` asset packs).
- [ ] **Fix 16 KB ELF page size alignment (`targetSdk = 36` requirement)**
  - Google Play enforces 16 KB page alignment (`p_align = 0x4000`) for all `arm64-v8a` native libraries on Android 15+ (API 35+).
  - **`app/src/main/jniLibs/arm64-v8a/libadb.so` is currently 4 KB aligned (`0x1000`)** — rebuild/replace with `-Wl,-z,max-page-size=16384`, or exclude `libadb.so` in the `play` flavor.
  - Audit **every** `.so` file inside the built `.aab` (`ffmpeg-kit-16kb`, `whisper-android`, `mediapipe-tasks-vision`, `mlkit-text-recognition`, `libc++_shared.so`) for 16 KB alignment.
- [ ] **Review `jniLibs { useLegacyPackaging = true }`**
  - Currently enabled in `app/build.gradle.kts` (needed to extract `libadb.so` for execution). If `libadb.so` is excluded from the `play` flavor, switch `useLegacyPackaging = false` for Play to reduce install size and support uncompressed 16 KB `.so` mapping.
- [ ] **Configure release signing (`signingConfigs.release`)**
  - Generate an upload keystore via `keytool` (store securely outside git; back up in a password manager / encrypted backup).
  - Wire keystore path/alias/passwords via `local.properties` or environment variables in `app/build.gradle.kts`.
  - Enroll in **Play App Signing** when creating the app in Play Console.
- [ ] **Test minified release `.aab` end-to-end on physical devices**
  - Build `./gradlew bundleRelease`, install APKs via `bundletool`, and verify no R8/ProGuard crashes across all 39 tools, ML Kit OCR, MediaPipe Vision, Whisper transcription, FFmpeg conversions, Bluetooth HID/BLE, and all 16 AppWidgets.
  - Review `app/proguard-rules-release.pro` and upload the R8 `mapping.txt` (+ native debug symbols if applicable) to Play Console.
- [ ] **Set up `versionCode` and `versionName` versioning scheme**
  - Currently `versionCode = 1`, `versionName = "1.0"`. Establish a repeatable bump workflow for releases.

---

## 3. Permissions & Google Play Policy Compliance

Audit of sensitive declarations in `app/src/main/AndroidManifest.xml`:

- [ ] **Remove `USE_EXACT_ALARM`**
  - Strictly restricted by Google Play to Alarm Clock and Calendar apps. `SCHEDULE_EXACT_ALARM` is already declared and sufficient without triggering the strict policy gate.
- [ ] **Decide on `REQUEST_INSTALL_PACKAGES`**
  - Heavily restricted and commonly rejected for multi-tool apps.
  - Recommended: Remove from the `play` flavor (keep in `foss`/GitHub flavor), or prepare a strong policy justification & demo video for the **Files** tool.
- [ ] **Prepare `MANAGE_EXTERNAL_STORAGE` (All Files Access) declaration**
  - Fill out the Play Console **All Files Access** declaration form.
  - Record an unlisted YouTube demo video showing the **Files** tool (and cross-tool file management) and why Scoped Storage / SAF is insufficient.
- [ ] **Prepare Foreground Service Permissions declarations**
  - Declare and record short screen-capture videos for each FGS type in `AndroidManifest.xml`:
    - [ ] `FOREGROUND_SERVICE_DATA_SYNC` (`BackgroundProcessForegroundService` — FFmpeg/Whisper/indexing)
    - [ ] `FOREGROUND_SERVICE_MEDIA_PROJECTION` (`ScreenRecorderForegroundService`)
    - [ ] `FOREGROUND_SERVICE_MICROPHONE` (`GuitarTunerWidgetService`)
  - Verify Android 15+ `dataSync` 6-hour/24-hour runtime limit handling.
- [ ] **Audit `INTERNET` and `ACCESS_NETWORK_STATE` permissions**
  - If only needed for local loopback/LAN Wireless ADB sockets, document this clearly. If `libadb.so` is excluded from `play` and nothing else needs sockets, remove `INTERNET` to strengthen the 100% offline claim.
- [ ] **Document Terminal / `libadb.so` and `BIND_NOTIFICATION_LISTENER_SERVICE` in Reviewer Notes**
  - Clearly explain optional Notification Listener access (local media playback controls & live album-art theming only) and local shell/Wireless ADB (if kept in Play build) to avoid automated Malicious Behavior / Device Abuse flags.
- [ ] **Audit `<queries>` intents in `AndroidManifest.xml`**
  - Verify broad `ACTION_MAIN` / `CATEGORY_LAUNCHER` queries don't trigger a `QUERY_ALL_PACKAGES`-style policy question (keep queries scoped to what Search/Music actually need).

---

## 4. Play Console Account, Legal & Compliance Forms

- [ ] **Register Google Play Developer Account**
  - Pay \$25 one-time fee and complete identity verification (D-U-N-S number if registering as an Organization).
- [ ] **Host a public Privacy Policy URL**
  - Publish a Privacy Policy page (e.g., GitHub Pages or repo doc) explicitly covering offline on-device processing, zero analytics/telemetry, and why each permission (`CAMERA`, `RECORD_AUDIO`, `READ_CALENDAR`, storage, Bluetooth, etc.) is requested.
  - Link the Privacy Policy URL in Play Console and inside the app (**Settings → About**).
- [ ] **Complete Play Console App Content questionnaires**
  - [ ] **Data Safety** form (No data collected, no data shared, 100% on-device processing).
  - [ ] **Content Rating (IARC)** questionnaire.
  - [ ] **Target Audience & Content** (confirm age group / Not designed for children).
  - [ ] **Ads** declaration (No ads).
  - [ ] **App Access** (No login required; add reviewer notes for permissions & hidden `†` tools).
  - [ ] **Government Apps / Financial Features / Health** declarations (None / N/A).
- [ ] **Verify GPL v3.0 compliance & third-party attributions**
  - Ensure source code link is public (GPL v3.0 requirement) and open-source notices (FFmpeg, Whisper, ZXing, MediaPipe, SRD 5.2.1 CC-BY-4.0 attribution for Dice spells/weapons) are accessible in the app.

---

## 5. Store Listing Assets & Copy

- [ ] **App Icon**: `512 × 512` PNG (32-bit, no transparency).
- [ ] **Feature Graphic**: `1024 × 500` PNG or JPEG.
- [ ] **Phone Screenshots**: 4–8 high-res screenshots (16:9 or 9:16, min 320 px, max 3840 px) showcasing:
  - Pull-up tool drawer & theming/textures
  - Productivity (Notes, To Do, Calendar)
  - Media & Audio (Camera, Gallery, Music Player)
  - Files / Convert / Editors
  - Home Screen AppWidgets
- [ ] **Tablet / Foldable Screenshots** *(optional, recommended for large-screen eligibility)*: 7-inch and 10-inch screenshots.
- [ ] **Store Listing Copy**
  - [ ] App title (≤ 30 chars): `Toolbox` (or `Toolbox: Offline Utilities` if `Toolbox` is taken/ambiguous).
  - [ ] Short description (≤ 80 chars).
  - [ ] Full description (≤ 4,000 chars) highlighting offline-first privacy and key tools.
  - [ ] Category (e.g., **Tools**), contact email, website/repo URL.

---

## 6. Testing Tracks & Production Rollout

- [ ] **Internal Testing track**
  - Upload first signed `.aab`, resolve any Play Console pre-launch warnings, and test installation from Play Store on real devices.
- [ ] **Closed Testing track** *(mandatory for new Personal developer accounts)*
  - Recruit **at least 12 opted-in testers** and keep the closed test active for **14 consecutive days**.
  - Collect feedback, fix crashes/ANRs reported in Android Vitals / Pre-launch report, and push updates as needed.
- [ ] **Apply for Production Access** *(Personal accounts)* and submit v1.0 for Production review.
- [ ] **Monitor post-launch**: Watch Play Console Policy Status, Android Vitals (crash/ANR rate), and user reviews.
