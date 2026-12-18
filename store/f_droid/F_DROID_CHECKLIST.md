# F-Droid Publishing Checklist — Toolbox

Tracking progress for publishing **Toolbox** (`dev.knoir.toolbox`) on **F-Droid** (and optionally **IzzyOnDroid** as a fast-track FOSS repository).

> **Legend:** `- [ ]` Todo · `- [x]` Done · F-Droid builds every app from source on Debian containers and runs `fdroid scanner` to enforce strict FOSS-only rules (no proprietary SDKs, no prebuilt binary blobs, no Google Play Services).

---

## 1. Hard FOSS Blockers (Must Fix Before Submitting to F-Droid)

Audit of `gradle/libs.versions.toml`, `app/build.gradle.kts`, and `app/src/main/`:

- [ ] **Replace or remove `com.google.mlkit:text-recognition:16.0.1` in an `fdroid` flavor**
  - Google ML Kit is **proprietary / closed-source** and pulls in `com.google.android.gms` (Google Play Services). `fdroid scanner` will reject any build containing it.
  - **Options**:
    1. Abstract OCR behind an interface and swap in a FOSS engine (e.g., Tesseract / `tesseract4android`) for the `fdroid` flavor.
    2. Gracefully disable ML Kit OCR features (Camera Document Scanner, Gallery OCR tags, Viewer OCR, Convert OCR) in the `fdroid` flavor.
- [ ] **Remove prebuilt `app/src/main/jniLibs/arm64-v8a/libadb.so` (4.9 MB) from the `fdroid` flavor**
  - F-Droid **strictly forbids prebuilt `.so` / executable binaries** committed to git.
  - **Options**:
    1. Exclude `libadb.so` from the `fdroid` flavor (keep local `/system/bin/sh` Terminal; disable bundled Wireless ADB or detect system `adb`).
    2. Build `adb` from source during the F-Droid build recipe (complex; usually not worth the maintenance burden).
- [ ] **Disable AGP's encrypted Google `DEPENDENCY_INFO_BLOCK`**
  - Android Gradle Plugin embeds a Google-encrypted dependency metadata signing block into release APKs/AABs by default, which F-Droid flags as a proprietary binary blob.
  - **Fix**: Add to `android { ... }` in `app/build.gradle.kts`:
    ```kotlin
    dependenciesInfo {
      includeInApk = false
      includeInBundle = false
    }
    ```
- [ ] **Audit `com.google.mediapipe:tasks-vision:1.2.3` transitive dependencies**
  - MediaPipe itself is Apache 2.0, but run `./gradlew :app:dependencies --configuration fdroidReleaseRuntimeClasspath` to verify it does **not** pull in `com.google.android.gms` or proprietary Google telemetry/Play Services artifacts.
  - Also verify `fdroid scanner` accepts its prebuilt JNI `.so` files from Maven Central (if flagged, gate MediaPipe Vision behind the flavor or build from source).
- [ ] **Audit `ffmpeg-kit-16kb` and `whisper-android` Maven artifacts**
  - Both are pulled from Maven Central (`com.moizhassan.ffmpeg:ffmpeg-kit-16kb:6.1.1` and `dev.ffmpegkit-maintained:whisper-android:1.0.0`).
  - Confirm their licenses (LGPL/GPL/MIT) are compatible with Toolbox's **GPL v3.0** license.
  - Verify whether F-Droid reviewers accept these Maven Central AARs or require source-build recipes / upstream links for their native `.so` binaries.

---

## 2. Bundled ML Model Weights & APK Size

- [ ] **Document exact provenance, upstream URLs, and licenses for bundled models**
  - `app/src/main/assets/whisper/ggml-base-q5_1.bin` (**57 MB**) — OpenAI Whisper / `whisper.cpp` (MIT License).
  - `app/src/main/assets/models/efficientdet_lite2.tflite` (**12 MB**) — TensorFlow / MediaPipe (Apache 2.0).
  - `app/src/main/assets/models/efficientnet_lite2.tflite` (**23 MB**) — TensorFlow / MediaPipe (Apache 2.0).
  - Add a `MODEL_LICENSES.md` or section in `README.md` with upstream URLs, SHA-256 checksums, and license texts so F-Droid reviewers can verify they are not unverified proprietary blobs.
- [ ] **Check final `fdroidRelease` APK size**
  - F-Droid prefers reasonably sized APKs (large APKs > 100 MB get extra scrutiny from reviewers).
  - Consider whether to keep the 57 MB Whisper model bundled (total APK ~110–130 MB) or allow on-demand download from Hugging Face / GitHub Releases (note: downloading models from the internet triggers the `NonFreeNet` / network note only if non-free, otherwise F-Droid allows optional user-initiated FOSS model downloads).

---

## 3. Build System, Offline Builds & Reproducibility

- [ ] **Create `fdroid` Gradle product flavor**
  - Cleanly separate `fdroid` (100% FOSS dependencies, no `libadb.so`, no ML Kit) from `play` / `full`.
  - Keep `applicationId = "dev.knoir.toolbox"` consistent across flavors (unless intentionally publishing separate IDs).
- [ ] **Verify `StripUnusedMaterialIconsTask` is 100% deterministic**
  - `app/build.gradle.kts` already sets a fixed timestamp (`347155260000L`) on zip entries — great for reproducible builds!
  - Ensure `usedClasses` / `ZipEntry` iteration order is sorted deterministically (and `classesInputZip.entries()` are written in sorted name order) so two builds produce byte-identical APKs.
- [ ] **Check Gradle toolchain & offline build compatibility**
  - `settings.gradle.kts` uses `org.gradle.toolchains.foojay-resolver-convention` (which downloads JDKs over the network).
  - Verify `./gradlew assembleFdroidRelease` works cleanly on Linux with a system-installed JDK 17 (`JAVA_HOME`) and `--offline` after dependencies are cached.
  - Verify `gradle/wrapper/gradle-wrapper.properties` has a `distributionSha256Sum` pinned (best practice for F-Droid security checks).
- [ ] **Check `fdroid scanner` locally**
  - Install `fdroidserver` (or run the official `registry.gitlab.com/fdroid/fdroidserver` Docker image) and run:
    - `fdroid scanner` on the source repo and built `fdroidRelease` APK.
    - Fix every `ERROR` or `WARNING` reported by the scanner.
- [ ] **Verify clean Git tagging & versioning**
  - Tag releases cleanly (e.g., `v1.0.0`) with matching `versionCode` and `versionName` in `app/build.gradle.kts` so F-Droid's `UpdateCheckMode: Tags` auto-detects new versions.

---

## 4. Licensing & Repository Hygiene

- [ ] **Verify `LICENSE` file (GPL v3.0)** — already present at repo root (`LICENSE`).
- [ ] **Audit all bundled content & datasets for FOSS compatibility**
  - Confirm **Recipes**, **Plants**, **Stars**, **Good** messages, **Elements**, **Chords**, and **Dice SRD 5.2.1** data (CC-BY-4.0) have proper attribution and compatible licenses.
- [ ] **Remove `.DS_Store` and untracked clutter from git**
  - Ensure `.gitignore` ignores `.DS_Store`, keystores (`*.jks`, `*.keystore`), and local signing configs.
- [ ] **Ensure a public Git repository URL** (GitHub / GitLab / Codeberg) with issue tracker enabled.

---

## 5. Fastlane Metadata (Auto-Read by F-Droid & IzzyOnDroid)

Create the standard Fastlane directory structure in the repo:

- [ ] `fastlane/metadata/android/en-US/title.txt` — App name (≤ 30–50 chars)
- [ ] `fastlane/metadata/android/en-US/short_description.txt` — One-liner (≤ 80 chars)
- [ ] `fastlane/metadata/android/en-US/full_description.txt` — Full store description (≤ 4,000 chars, plain text / basic HTML)
- [ ] `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` — Release notes per `versionCode` (≤ 500 chars)
- [ ] `fastlane/metadata/android/en-US/images/icon.png` — `512 × 512` PNG
- [ ] `fastlane/metadata/android/en-US/images/featureGraphic.png` — `1024 × 500` PNG
- [ ] `fastlane/metadata/android/en-US/images/phoneScreenshots/*.png` — 4–8 phone screenshots (`1.png`, `2.png`, ...)

---

## 6. Submission & Release Process

- [ ] **(Optional Fast Track) Submit to IzzyOnDroid first**
  - IzzyOnDroid pulls signed FOSS APKs directly from GitHub Releases (usually approved in days rather than weeks) and runs `fdroid scanner` automatically—great dry run before official F-Droid!
- [ ] **Prepare F-Droid metadata recipe (`metadata/dev.knoir.toolbox.yml`)**
  - Specify `Categories`, `License: GPL-3.0-only`, `SourceCode`, `IssueTracker`, `Builds` (`gradle: [fdroid]`, `srclibs` if needed), `AutoUpdateMode: Version`, `UpdateCheckMode: Tags`.
  - Decide between **F-Droid signing** (default) vs **Reproducible Builds** (signed with your own release key via `Binaries:` pointing to GitHub Release APK, verified byte-for-byte by F-Droid).
- [ ] **Test build in F-Droid buildserver / Docker locally**
  - Run `fdroid build -v -l dev.knoir.toolbox` to confirm the build succeeds from a clean Debian container.
- [ ] **Open Merge Request on GitLab (`fdroid/fdroiddata`)**
  - Fork `https://gitlab.com/fdroid/fdroiddata`, add `metadata/dev.knoir.toolbox.yml`, open an MR, and address any reviewer feedback from F-Droid maintainers.
- [ ] **Verify live listing & automatic updates**
  - Confirm the app appears on `f-droid.org`, installs cleanly via the F-Droid client, and updates automatically on the next git tag.
