import org.gradle.process.CommandLineArgumentProvider
import java.time.LocalDateTime
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

val localProps = Properties().apply {
  val localPropsFile = rootProject.file("local.properties")
  if (localPropsFile.isFile) {
    localPropsFile.inputStream().use { load(it) }
  }
}

fun resolveSigningProp(propKey: String, envKey: String): String? =
  providers.environmentVariable(envKey).orNull?.takeIf { it.isNotBlank() }
    ?: localProps.getProperty(propKey)?.takeIf { it.isNotBlank() }

val releaseStoreFilePath = resolveSigningProp("release.storeFile", "RELEASE_STORE_FILE")
val releaseStorePassword = resolveSigningProp("release.storePassword", "RELEASE_STORE_PASSWORD")
val releaseKeyAlias = resolveSigningProp("release.keyAlias", "RELEASE_KEY_ALIAS")
val releaseKeyPassword = resolveSigningProp("release.keyPassword", "RELEASE_KEY_PASSWORD")
val hasReleaseSigning = !releaseStoreFilePath.isNullOrBlank() &&
  !releaseStorePassword.isNullOrBlank() &&
  !releaseKeyAlias.isNullOrBlank() &&
  !releaseKeyPassword.isNullOrBlank() &&
  file(releaseStoreFilePath).isFile

android {
  namespace = "dev.knoir.toolbox"
  compileSdk = 36
  defaultConfig {
    applicationId = "dev.knoir.toolbox"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    ndk {
      abiFilters += listOf("arm64-v8a")
    }
  }

  signingConfigs {
    if (hasReleaseSigning) {
      create("release") {
        storeFile = file(releaseStoreFilePath!!)
        storePassword = releaseStorePassword
        keyAlias = releaseKeyAlias
        keyPassword = releaseKeyPassword
      }
    }
  }

  buildTypes {
    debug {
      isMinifyEnabled = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
    create("fastDebug") {
      initWith(getByName("debug"))
      isMinifyEnabled = false
      matchingFallbacks += listOf("debug")
    }
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules-release.pro")
      if (hasReleaseSigning) {
        signingConfig = signingConfigs.getByName("release")
      }
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = false
    shaders = false
  }

  dependenciesInfo {
    includeInApk = false
    includeInBundle = false
  }

  packaging {
    jniLibs {
      useLegacyPackaging = false
      pickFirsts += "**/libc++_shared.so"
    }
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

val materialIconsExtendedConfiguration: Configuration by configurations.creating {
  isCanBeConsumed = false
  isCanBeResolved = true
  attributes {
    attribute(
      com.android.build.api.attributes.BuildTypeAttr.ATTRIBUTE,
      objects.named(com.android.build.api.attributes.BuildTypeAttr::class.java, "release")
    )
  }
}

abstract class StripUnusedMaterialIconsTask : DefaultTask() {
  @get:InputFiles
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val sourceFiles: ConfigurableFileCollection

  @get:InputFiles
  @get:PathSensitive(PathSensitivity.NONE)
  abstract val iconArtifacts: ConfigurableFileCollection

  @get:OutputFile
  abstract val outputJar: RegularFileProperty

  @TaskAction
  fun strip() {
    val usedClasses = mutableSetOf<String>()
    val importRegex = Regex("""import\s+androidx\.compose\.material\.icons\.([a-z.]+)\.([A-Za-z0-9_]+)""")
    val usageRegex = Regex("""Icons\.((?:AutoMirrored\.)?(?:Filled|Outlined|Rounded|Sharp|TwoTone|Default))\.([A-Za-z0-9_]+)""")

    sourceFiles.files.filter { it.isFile && it.extension == "kt" }.forEach { file ->
      val text = file.readText()
      importRegex.findAll(text).forEach { match ->
        val pkg = match.groupValues[1].replace('.', '/')
        val name = match.groupValues[2]
        usedClasses.add("androidx/compose/material/icons/$pkg/${name}Kt.class")
      }
      usageRegex.findAll(text).forEach { match ->
        val pkg = match.groupValues[1].lowercase().replace("default", "filled").replace('.', '/')
        val name = match.groupValues[2]
        usedClasses.add("androidx/compose/material/icons/$pkg/${name}Kt.class")
      }
    }

    val extendedAar = iconArtifacts.files.firstOrNull {
      it.name.contains("material-icons-extended") && (it.extension == "aar" || it.extension == "jar")
    } ?: error("Could not locate material-icons-extended artifact in ${iconArtifacts.files}")

    val outFile = outputJar.get().asFile
    outFile.parentFile.mkdirs()

    fun copyFilteredClasses(classesInputZip: ZipFile, zos: ZipOutputStream) {
      val deterministicTime = LocalDateTime.of(1981, 1, 1, 0, 1)
      classesInputZip.entries()
        .asSequence()
        .filter { entry ->
          !entry.isDirectory && (!entry.name.endsWith("Kt.class") || entry.name in usedClasses)
        }
        .sortedBy { it.name }
        .forEach { entry ->
          val newEntry = ZipEntry(entry.name)
          newEntry.timeLocal = deterministicTime
          zos.putNextEntry(newEntry)
          classesInputZip.getInputStream(entry).use { it.copyTo(zos) }
          zos.closeEntry()
        }
    }

    ZipOutputStream(outFile.outputStream().buffered()).use { zos ->
      if (extendedAar.extension == "aar") {
        val tempJar = File.createTempFile("material-icons-ext-classes", ".jar")
        try {
          ZipFile(extendedAar).use { aarZip ->
            val classesEntry = aarZip.getEntry("classes.jar") ?: error("No classes.jar in $extendedAar")
            aarZip.getInputStream(classesEntry).use { input ->
              tempJar.outputStream().use { output -> input.copyTo(output) }
            }
          }
          ZipFile(tempJar).use { jarZip -> copyFilteredClasses(jarZip, zos) }
        } finally {
          tempJar.delete()
        }
      } else {
        ZipFile(extendedAar).use { jarZip -> copyFilteredClasses(jarZip, zos) }
      }
    }
  }
}

val stripUnusedMaterialIcons = tasks.register<StripUnusedMaterialIconsTask>("stripUnusedMaterialIcons") {
  group = "build"
  description = "Extracts only the Material Extended icons referenced in the project into a slim JAR."
  sourceFiles.from(fileTree("src") { include("**/*.kt") })
  iconArtifacts.from(materialIconsExtendedConfiguration)
  outputJar.set(layout.buildDirectory.file("generated/material-icons/material-icons-extended-trimmed.jar"))
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)
  materialIconsExtendedConfiguration(composeBom)
  materialIconsExtendedConfiguration(libs.androidx.compose.material.icons.extended)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.kotlinx.serialization.json)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(files(stripUnusedMaterialIcons.flatMap { it.outputJar }))
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  "fastDebugImplementation"(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  "fastDebugImplementation"(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, JSON
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.org.json)

  // Instrumented tests: jUnit rules and runners
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)

  // Media3, FFmpeg & Whisper Speech-to-Text (File Converter)
  implementation(libs.androidx.media3.transformer)
  implementation(libs.androidx.media3.common)
  implementation(libs.ffmpeg.kit.android)
  implementation(libs.whisper.android)

  // ZXing (QR Code Reader & Barcode Scanner)
  implementation(libs.zxing.core)

  // ONNX Runtime Android (On-device FOSS PaddleOCR PP-OCRv5 + YOLOX-Tiny & MobileNetV4 Vision)
  implementation(libs.onnxruntime.android)
}

tasks.register<Exec>("runDebug") {
  group = "application"
  description = "Builds (unminified), delta-installs, and launches the debug APK on the connected emulator or device."
  dependsOn("assembleFastDebug")
  val apkFile = layout.buildDirectory.file("outputs/apk/fastDebug/app-fastDebug.apk")
  inputs.file(apkFile)
  commandLine("android", "run")
  argumentProviders.add(CommandLineArgumentProvider {
    listOf("--apks=${apkFile.get().asFile.absolutePath}")
  })
}
