package com.example.toolbox.ui.tools

import com.example.toolbox.ui.main.Tool
import com.example.toolbox.ui.main.ToolCategory
import java.io.File
import java.nio.file.Files
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Test

class VideoEditorEngineTest {

  @Test
  fun videoEditorTool_isRegisteredInDesignBeforeSettings() {
    assertEquals("Video Editor", Tool.VIDEO_EDITOR.title)
    assertEquals(ToolCategory.DESIGN, Tool.VIDEO_EDITOR.category)
    assertEquals(Tool.SETTINGS, Tool.entries.last())
    assertTrue(Tool.entries.indexOf(Tool.VIDEO_EDITOR) < Tool.entries.indexOf(Tool.SETTINGS))
  }

  @Test
  fun isVideoFile_recognizesSupportedVideoExtensionsAndRejectsNonVideos() {
    val tempDir = Files.createTempDirectory("video_ext_test").toFile()
    try {
      assertTrue(VideoEditorEngine.isVideoFile(File(tempDir, "clip.mp4")))
      assertTrue(VideoEditorEngine.isVideoFile(File(tempDir, "CLIP.MOV")))
      assertTrue(VideoEditorEngine.isVideoFile(File(tempDir, "movie.mkv")))
      assertTrue(VideoEditorEngine.isVideoFile(File(tempDir, "recording.webm")))
      assertTrue(VideoEditorEngine.isVideoFile(File(tempDir, "cam.3gp")))

      assertFalse(VideoEditorEngine.isVideoFile(tempDir))
      assertFalse(VideoEditorEngine.isVideoFile(File(tempDir, "photo.png")))
      assertFalse(VideoEditorEngine.isVideoFile(File(tempDir, "song.mp3")))
      assertFalse(VideoEditorEngine.isVideoFile(File(tempDir, "notes.txt")))
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun formatTimecode_andFormatFfmpegSeconds_formatAccurately() {
    assertEquals("00:00.0", VideoEditorEngine.formatTimecode(0L))
    assertEquals("00:04.2", VideoEditorEngine.formatTimecode(4_250L))
    assertEquals("01:05.9", VideoEditorEngine.formatTimecode(65_910L))
    assertEquals("01:05", VideoEditorEngine.formatTimecode(65_910L, includeTenths = false))
    assertEquals("1:02:03.4", VideoEditorEngine.formatTimecode(3_723_400L))
    assertEquals("1:02:03", VideoEditorEngine.formatTimecode(3_723_400L, includeTenths = false))

    assertEquals("0.000", VideoEditorEngine.formatFfmpegSeconds(0L))
    assertEquals("1.250", VideoEditorEngine.formatFfmpegSeconds(1_250L))
    assertEquals("14.080", VideoEditorEngine.formatFfmpegSeconds(14_080L))
  }

  @Test
  fun extractFileStem_andResolveOutputFile_avoidCollisionsAndSourceOverwrite() {
    assertEquals("sunset_clip", VideoEditorEngine.extractFileStem("sunset_clip.mp4"))
    assertEquals("my.vacation.2026", VideoEditorEngine.extractFileStem("my.vacation.2026.mov"))
    assertEquals("edited_video", VideoEditorEngine.extractFileStem("   "))

    val tempDir = Files.createTempDirectory("video_resolve_test").toFile()
    try {
      val src = File(tempDir, "clip.mp4").apply { writeText("source") }
      // Same name as sourceFile must auto-increment using _edited_1 / _edited_2 so source is never overwritten
      val resolvedSameAsSource = VideoEditorEngine.resolveOutputFile(
        outputDir = tempDir,
        desiredStem = "clip",
        extension = "mp4",
        sourceFile = src,
      )
      assertEquals("clip_edited_1.mp4", resolvedSameAsSource.name)
      resolvedSameAsSource.writeText("first edit")

      // Next collision increments _edited_1 -> _edited_2
      val resolvedSecond = VideoEditorEngine.resolveOutputFile(
        outputDir = tempDir,
        desiredStem = "clip",
        extension = "mp4",
        sourceFile = src,
      )
      assertEquals("clip_edited_2.mp4", resolvedSecond.name)

      // When desiredStem already has _edited_1 and it exists, increments to _edited_2
      val resolvedFromEdited = VideoEditorEngine.resolveOutputFile(
        outputDir = tempDir,
        desiredStem = "clip_edited_1",
        extension = "mp4",
      )
      assertEquals("clip_edited_2.mp4", resolvedFromEdited.name)
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun videoEditState_detectsChangesAndCoercesBoundsSafely() {
    val initial = VideoEditState.initialForDuration(10_000L)
    assertFalse(initial.hasAnyChanges)
    assertFalse(initial.hasTrimChanges)
    assertFalse(initial.hasVisualReencodeChanges)
    assertEquals(10_000L, initial.estimatedOutputDurationMs)

    val trimmedAndFast = initial.copy(
      trimStartMs = 2_000L,
      trimEndMs = 8_000L,
      playbackSpeed = 2.0f,
    ).coerceForDuration(10_000L)

    assertTrue(trimmedAndFast.hasTrimChanges)
    assertTrue(trimmedAndFast.hasSpeedChanges)
    assertTrue(trimmedAndFast.hasVisualReencodeChanges)
    assertEquals(6_000L, trimmedAndFast.trimmedSourceDurationMs)
    assertEquals(3_000L, trimmedAndFast.estimatedOutputDurationMs)

    // Coerce inverted or out-of-range trim bounds to preserve MIN_VIDEO_TRIM_DURATION_MS
    val coerced = initial.copy(
      trimStartMs = 9_950L,
      trimEndMs = 1_000L,
      rotationDegrees = -90,
    ).coerceForDuration(10_000L)
    assertEquals(9_800L, coerced.trimStartMs)
    assertEquals(10_000L, coerced.trimEndMs)
    assertEquals(270, coerced.normalizedRotation)
  }

  @Test
  fun determineStrategy_selectsStreamCopyForPureTrimOrMute_andHardwareWhenReencoding() {
    val mp4Meta = VideoMetadata(
      file = File("/tmp/sample.mp4"),
      durationMs = 12_000L,
      width = 1920,
      height = 1080,
    )
    val mkvMeta = mp4Meta.copy(file = File("/tmp/sample.mkv"))

    // 1. Pure trim + mute on MP4 at Original resolution -> STREAM_COPY
    val trimMuteState = VideoEditState.initialForDuration(12_000L).copy(
      trimStartMs = 1_000L,
      trimEndMs = 9_000L,
      isMuted = true,
    )
    assertEquals(
      VideoProcessingStrategy.STREAM_COPY,
      VideoEditorEngine.determineStrategy(mp4Meta, trimMuteState, VideoExportOptions()),
    )

    // 2. MKV source -> MP4 requires container/codec transcode -> HARDWARE_FFMPEG
    assertEquals(
      VideoProcessingStrategy.HARDWARE_FFMPEG,
      VideoEditorEngine.determineStrategy(mkvMeta, trimMuteState, VideoExportOptions()),
    )

    // 3. Resolution downscale -> HARDWARE_FFMPEG
    assertEquals(
      VideoProcessingStrategy.HARDWARE_FFMPEG,
      VideoEditorEngine.determineStrategy(
        mp4Meta,
        trimMuteState,
        VideoExportOptions(resolution = VideoResolutionPreset.P720),
      ),
    )

    // 4. Visual filter or crop -> HARDWARE_FFMPEG with SOFTWARE_FFMPEG fallback
    val filteredState = trimMuteState.copy(filterPreset = VideoFilterPreset.WARM)
    val chain = VideoEditorEngine.buildStrategyFallbackChain(mp4Meta, filteredState, VideoExportOptions())
    assertEquals(
      listOf(VideoProcessingStrategy.HARDWARE_FFMPEG, VideoProcessingStrategy.SOFTWARE_FFMPEG),
      chain,
    )

    // 5. GIF -> SOFTWARE_FFMPEG
    assertEquals(
      VideoProcessingStrategy.SOFTWARE_FFMPEG,
      VideoEditorEngine.determineStrategy(
        mp4Meta,
        trimMuteState,
        VideoExportOptions(format = VideoExportFormat.GIF),
      ),
    )
  }

  @Test
  fun computeEvenCropPixels_alwaysProducesEvenDimensionsWithinFrame() {
    val rect = NormalizedRect(left = 0.133f, top = 0.077f, right = 0.891f, bottom = 0.923f)
    val px = VideoEditorEngine.computeEvenCropPixels(rect, frameWidth = 1920, frameHeight = 1080)

    assertEquals(0, px.x % 2)
    assertEquals(0, px.y % 2)
    assertEquals(0, px.width % 2)
    assertEquals(0, px.height % 2)
    assertTrue(px.width >= 2)
    assertTrue(px.height >= 2)
    assertTrue(px.x + px.width <= 1920)
    assertTrue(px.y + px.height <= 1080)
  }

  @Test
  fun buildFilterStages_usesOnlyLgplVerifiedFilters_andChainsExtremeAtempo() {
    val meta = VideoMetadata(
      file = File("/tmp/clip.mp4"),
      durationMs = 10_000L,
      width = 1920,
      height = 1080,
    )
    val state = VideoEditState(
      durationMs = 10_000L,
      trimStartMs = 1_000L,
      trimEndMs = 9_000L,
      cropRect = NormalizedRect(0.1f, 0.1f, 0.9f, 0.9f),
      rotationDegrees = 90,
      flipHorizontal = true,
      playbackSpeed = 0.25f,
      volume = 1.5f,
      fadeInOut = true,
      brightness = 20f,
      contrast = 1.2f,
      saturation = 1.3f,
      filterPreset = VideoFilterPreset.VINTAGE,
    )

    val vf = VideoEditorEngine.buildVideoFilterStages(
      metadata = meta,
      editState = state,
      options = VideoExportOptions(resolution = VideoResolutionPreset.P720),
    )
    val vfJoined = vf.joinToString(",")

    assertTrue(vfJoined.contains("transpose=1"))
    assertTrue(vfJoined.contains("hflip"))
    assertTrue(vfJoined.contains("crop="))
    assertTrue(vfJoined.contains("scale="))
    assertTrue(vfJoined.contains("colorchannelmixer="))
    assertTrue(vfJoined.contains("vignette="))
    assertTrue(vfJoined.contains("hue=s=1.30"))
    assertTrue(vfJoined.contains("lutyuv="))
    assertTrue(vfJoined.contains("setpts=4.0000*(PTS-STARTPTS)"))
    assertTrue(vfJoined.contains("fade=t=in"))
    assertTrue(vfJoined.contains("fade=t=out"))
    // Never emit GPL-only eq filter
    assertFalse(vfJoined.contains("eq="))

    val afSlow = VideoEditorEngine.buildAudioFilterStages(state)
    // 0.25x requires two chained atempo=0.5 stages
    assertEquals(2, afSlow.count { it.startsWith("atempo=0.5") })
    assertTrue(afSlow.any { it == "volume=1.50" })
    assertTrue(afSlow.any { it.startsWith("afade=t=in") })

    val afFast = VideoEditorEngine.buildAudioFilterStages(state.copy(playbackSpeed = 3.0f))
    // 3.0x decomposes into atempo=2.0 followed by atempo=1.5000
    assertTrue(afFast.contains("atempo=2.0"))
    assertTrue(afFast.contains("atempo=1.5000"))
  }

  @Test
  fun buildFfmpegArguments_neverUsesMissingLibx264_andUsesStreamCopyOrHardwareEncoder() {
    val meta = VideoMetadata(
      file = File("/tmp/clip.mp4"),
      durationMs = 8_000L,
      width = 1280,
      height = 720,
    )
    val trimOnly = VideoEditState.initialForDuration(8_000L).copy(
      trimStartMs = 1_500L,
      trimEndMs = 5_500L,
    )

    val copyArgs = VideoEditorEngine.buildFfmpegArguments(
      inputPath = "/tmp/clip.mp4",
      outputPath = "/tmp/out.mp4",
      metadata = meta,
      editState = trimOnly,
      options = VideoExportOptions(),
      strategy = VideoProcessingStrategy.STREAM_COPY,
    )
    assertTrue(copyArgs.containsAll(listOf("-ss", "1.500", "-t", "4.000", "-c:v", "copy", "-c:a", "copy")))
    assertFalse(copyArgs.contains("libx264"))

    val hwArgs = VideoEditorEngine.buildFfmpegArguments(
      inputPath = "/tmp/clip.mp4",
      outputPath = "/tmp/out.mp4",
      metadata = meta,
      editState = trimOnly.copy(rotationDegrees = 180),
      options = VideoExportOptions(),
      strategy = VideoProcessingStrategy.HARDWARE_FFMPEG,
    )
    assertTrue(hwArgs.contains("h264_mediacodec"))
    assertFalse(hwArgs.contains("libx264"))
  }

  @Test
  fun exportVideo_fallsBackAutomaticallyWhenPrimaryStrategyFails_andBlocksMutedM4a() = runBlocking {
    val tempDir = Files.createTempDirectory("video_export_test").toFile()
    try {
      val src = File(tempDir, "source.mp4").apply { writeBytes(ByteArray(256) { 1 }) }
      val outDir = File(tempDir, "exports")
      val meta = VideoMetadata(file = src, durationMs = 5_000L, width = 1280, height = 720)
      val state = VideoEditState.initialForDuration(5_000L).copy(filterPreset = VideoFilterPreset.BW)

      val attemptedStrategies = mutableListOf<VideoProcessingStrategy>()
      val result = VideoEditorEngine.exportVideo(
        context = null,
        sourceFile = src,
        outputDir = outDir,
        desiredStem = "bw_export",
        metadata = meta,
        editState = state,
        options = VideoExportOptions(format = VideoExportFormat.MP4),
        ffmpegRunner = { _, targetFile, strategy ->
          attemptedStrategies.add(strategy)
          if (strategy == VideoProcessingStrategy.HARDWARE_FFMPEG) {
            // Simulate hardware codec busy/unavailable on first attempt
            false
          } else {
            targetFile.writeBytes(ByteArray(512) { 2 })
            true
          }
        },
      )

      assertTrue(result.success)
      assertTrue(result.usedFallback)
      assertEquals(VideoProcessingStrategy.SOFTWARE_FFMPEG, result.strategyUsed)
      assertEquals(
        listOf(VideoProcessingStrategy.HARDWARE_FFMPEG, VideoProcessingStrategy.SOFTWARE_FFMPEG),
        attemptedStrategies,
      )
      assertNotNull(result.outputFile)
      assertTrue(result.outputFile!!.exists())

      // Muted clip + Audio-only M4A export should fail fast with clear message
      val mutedM4a = VideoEditorEngine.exportVideo(
        context = null,
        sourceFile = src,
        outputDir = outDir,
        desiredStem = "muted_audio",
        metadata = meta,
        editState = state.copy(isMuted = true),
        options = VideoExportOptions(format = VideoExportFormat.M4A),
      )
      assertFalse(mutedM4a.success)
      assertNull(mutedM4a.outputFile)
      assertTrue(mutedM4a.message.contains("Mute Audio"))
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun videoEditorMode_includesDataTool_andVideoMetadataTagsBuildFfmpegArgsAndRoundTrip() {
    assertEquals("Data", VideoEditorMode.DATA.label)
    assertTrue(VideoEditorMode.entries.contains(VideoEditorMode.DATA))

    val tags = VideoMetadataTags(
      title = "  Mountain Time-Lapse ",
      artist = " Toolbox Studio ",
      album = "Nature Reels",
      genre = "Documentary",
      year = "2026",
      comment = "Shot at 4K 60fps",
      location = "46.8523, -121.7603",
    ).sanitized()

    assertEquals("Mountain Time-Lapse", tags.title)
    assertEquals("Toolbox Studio", tags.artist)
    assertEquals(7, tags.populatedFieldCount)
    assertFalse(tags.isEmpty)

    val meta = VideoMetadata(
      file = File("/tmp/clip.mp4"),
      durationMs = 8_000L,
      width = 1920,
      height = 1080,
      tags = tags,
    )
    val initialState = VideoEditState.initialForDuration(8_000L, tags = tags)
    assertFalse(initialState.hasMetadataChanges)

    val editedTags = tags.copy(title = "Updated Time-Lapse")
    val editedState = initialState.copy(metadataTags = editedTags)
    assertTrue(editedState.hasMetadataChanges)
    assertTrue(editedState.hasAnyChanges)

    val copyArgs = VideoEditorEngine.buildFfmpegArguments(
      inputPath = "/tmp/clip.mp4",
      outputPath = "/tmp/out.mp4",
      metadata = meta,
      editState = editedState,
      options = VideoExportOptions(),
      strategy = VideoProcessingStrategy.STREAM_COPY,
    )
    assertTrue(copyArgs.containsAll(listOf("-metadata", "title=Updated Time-Lapse")))
    assertTrue(copyArgs.containsAll(listOf("-metadata", "artist=Toolbox Studio")))
    assertTrue(copyArgs.containsAll(listOf("-metadata", "location=46.8523, -121.7603")))

    val tempFile = Files.createTempFile("test_video_meta_", ".mp4").toFile()
    try {
      tempFile.writeBytes(ByteArray(256) { (it + 1).toByte() })
      assertTrue(VideoEditorEngine.writeVideoMetadataTags(tempFile, editedTags))
      val readBack = VideoEditorEngine.readVideoMetadataTags(tempFile)
      assertEquals(editedTags, readBack)
    } finally {
      tempFile.delete()
    }
  }

  /** Splits an FFmpeg filtergraph chain on commas that are not inside single quotes. */
  private fun splitFilterChain(chain: String): List<String> {
    val parts = mutableListOf<String>()
    val current = StringBuilder()
    var inQuote = false
    for (ch in chain) {
      when {
        ch == '\'' -> {
          inQuote = !inQuote
          current.append(ch)
        }
        ch == ',' && !inQuote -> {
          parts.add(current.toString())
          current.clear()
        }
        else -> current.append(ch)
      }
    }
    parts.add(current.toString())
    return parts
  }

  @Test
  fun buildVideoFilterStages_cropWithNullMetadata_quotesCommaExpressions() {
    val state = VideoEditState(
      durationMs = 10_000L,
      cropRect = NormalizedRect(0.1f, 0.2f, 0.7f, 0.9f),
    )
    val stages = VideoEditorEngine.buildVideoFilterStages(
      metadata = null,
      editState = state,
      options = VideoExportOptions(),
    )
    val crop = stages.first { it.startsWith("crop=") }
    assertTrue(crop.contains("'max(2,trunc(iw*"))
    assertTrue(crop.contains("'max(2,trunc(ih*"))

    val joined = stages.joinToString(",")
    val split = splitFilterChain(joined)
    // Every comma outside quotes must separate exactly the stages we emitted
    assertEquals(stages, split)
    val knownPrefixes = listOf("crop=", "scale=", "hflip", "vflip", "transpose=")
    for (stage in split) {
      assertTrue("Broken stage: $stage", knownPrefixes.any { stage.startsWith(it) })
    }
  }

  @Test
  fun buildFfmpegArguments_oddDimensionAudioOnlyMp4ReencodeForcesEvenScale() {
    val meta = VideoMetadata(
      file = File("/tmp/odd.mp4"),
      durationMs = 6_000L,
      width = 853,
      height = 480,
    )
    val audioOnly = VideoEditState.initialForDuration(6_000L).copy(volume = 1.5f)
    val strategy = VideoEditorEngine.determineStrategy(meta, audioOnly, VideoExportOptions())
    assertEquals(VideoProcessingStrategy.HARDWARE_FFMPEG, strategy)
    val args = VideoEditorEngine.buildFfmpegArguments(
      inputPath = "/tmp/odd.mp4",
      outputPath = "/tmp/odd_out.mp4",
      metadata = meta,
      editState = audioOnly,
      options = VideoExportOptions(),
      strategy = strategy,
    )
    val vfIndex = args.indexOf("-vf")
    assertTrue(vfIndex >= 0)
    assertTrue(args[vfIndex + 1].contains("scale=trunc(iw/2)*2:trunc(ih/2)*2"))

    // Null metadata also forces even dimensions on MP4 re-encode
    val nullMetaStages = VideoEditorEngine.buildVideoFilterStages(null, audioOnly, VideoExportOptions())
    assertTrue(nullMetaStages.contains("scale=trunc(iw/2)*2:trunc(ih/2)*2"))

    // Even dimensions with audio-only change need no scale filter
    val evenStages = VideoEditorEngine.buildVideoFilterStages(
      meta.copy(width = 1280, height = 720),
      audioOnly,
      VideoExportOptions(),
    )
    assertTrue(evenStages.isEmpty())
  }

  @Test
  fun fadeAtNormalSpeed_resetsVideoAndAudioPtsBeforeFades() {
    val state = VideoEditState(
      durationMs = 10_000L,
      trimStartMs = 3_000L,
      trimEndMs = 9_000L,
      fadeInOut = true,
    )
    val vf = VideoEditorEngine.buildVideoFilterStages(
      File("/tmp/clip.mp4").let { VideoMetadata(file = it, durationMs = 10_000L, width = 1280, height = 720) },
      state,
      VideoExportOptions(),
    )
    val setptsIdx = vf.indexOf("setpts=PTS-STARTPTS")
    val fadeIdx = vf.indexOfFirst { it.startsWith("fade=t=in") }
    assertTrue(setptsIdx >= 0)
    assertTrue(fadeIdx > setptsIdx)

    val af = VideoEditorEngine.buildAudioFilterStages(state)
    val asetptsIdx = af.indexOf("asetpts=PTS-STARTPTS")
    val afadeIdx = af.indexOfFirst { it.startsWith("afade=t=in") }
    assertTrue(asetptsIdx >= 0)
    assertTrue(afadeIdx > asetptsIdx)
  }

  @Test
  fun exportVideo_blocksM4aWhenSourceHasNoAudio() = runBlocking {
    val tempDir = Files.createTempDirectory("video_noaudio_test").toFile()
    try {
      val src = File(tempDir, "silent.mp4").apply { writeBytes(ByteArray(256) { 1 }) }
      val meta = VideoMetadata(file = src, durationMs = 5_000L, width = 1280, height = 720, hasAudio = false)
      val state = VideoEditState.initialForDuration(5_000L)
      val options = VideoExportOptions(format = VideoExportFormat.M4A)

      assertNotNull(VideoEditorEngine.m4aExportBlockReason(meta, state, options))
      assertNull(VideoEditorEngine.m4aExportBlockReason(meta.copy(hasAudio = true), state, options))
      assertNull(VideoEditorEngine.m4aExportBlockReason(meta, state, VideoExportOptions()))

      var runnerCalled = false
      val result = VideoEditorEngine.exportVideo(
        context = null,
        sourceFile = src,
        outputDir = File(tempDir, "exports"),
        desiredStem = "silent_audio",
        metadata = meta,
        editState = state,
        options = options,
        ffmpegRunner = { _, _, _ ->
          runnerCalled = true
          true
        },
      )
      assertFalse(result.success)
      assertNull(result.outputFile)
      assertFalse(runnerCalled)
      assertTrue(result.message.contains("no audio"))
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun metadataTrailer_isWrappedInFreeBox_andLegacyTrailerStillReadable() {
    val tags = VideoMetadataTags(title = "Boxed", artist = "Toolbox", comment = "free atom")
    val original = ByteArray(256) { (it + 3).toByte() }

    val mp4 = Files.createTempFile("trailer_box_", ".mp4").toFile()
    try {
      mp4.writeBytes(original)
      assertTrue(VideoEditorEngine.writeVideoMetadataTags(mp4, tags))
      val bytes = mp4.readBytes()
      assertTrue(bytes.copyOfRange(0, original.size).contentEquals(original))
      val boxSize = java.nio.ByteBuffer.wrap(bytes, original.size, 4).int
      assertEquals(bytes.size - original.size, boxSize)
      assertEquals("free", String(bytes, original.size + 4, 4, Charsets.US_ASCII))
      assertEquals("TBXVIDMD", String(bytes, original.size + 8, 8, Charsets.US_ASCII))
      assertEquals(tags.sanitized(), VideoEditorEngine.readVideoMetadataTags(mp4))

      // Re-writing replaces (not stacks) the boxed trailer
      val updated = tags.copy(title = "Boxed v2")
      assertTrue(VideoEditorEngine.writeVideoMetadataTags(mp4, updated))
      assertEquals(updated.sanitized(), VideoEditorEngine.readVideoMetadataTags(mp4))
      assertEquals(
        original.size + VideoEditorEngine.encodeVideoTrailer(updated.sanitized(), wrapInFreeBox = true).size,
        mp4.length().toInt(),
      )

      // Clearing tags strips the trailer entirely
      assertTrue(VideoEditorEngine.writeVideoMetadataTags(mp4, VideoMetadataTags()))
      assertTrue(mp4.readBytes().contentEquals(original))
    } finally {
      mp4.delete()
    }

    val legacy = Files.createTempFile("trailer_legacy_", ".mp4").toFile()
    try {
      legacy.writeBytes(original + VideoEditorEngine.encodeVideoTrailer(tags.sanitized(), wrapInFreeBox = false))
      assertEquals(tags.sanitized(), VideoEditorEngine.readVideoMetadataTags(legacy))
      // Writing over a legacy trailer upgrades it to the free-box framing
      assertTrue(VideoEditorEngine.writeVideoMetadataTags(legacy, tags))
      val bytes = legacy.readBytes()
      assertEquals("free", String(bytes, original.size + 4, 4, Charsets.US_ASCII))
      assertEquals(tags.sanitized(), VideoEditorEngine.readVideoMetadataTags(legacy))
    } finally {
      legacy.delete()
    }
  }
}
