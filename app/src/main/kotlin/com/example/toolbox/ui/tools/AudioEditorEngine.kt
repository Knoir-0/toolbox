package com.example.toolbox.ui.tools

import android.content.Context
import android.media.MediaMetadataRetriever
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.ReturnCode
import com.example.toolbox.ui.main.Tool
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext

/**
 * Bottom tool panel modes in the Audio Editor, aligned with [ImageEditorMode] and [VideoEditorMode].
 */
enum class AudioEditorMode(val displayName: String) {
  TRIM("Trim"),
  VOLUME_FADE("Volume"),
  SPEED_EFFECTS("Speed"),
  DATA("Data"),
}

/**
 * Editable audio metadata tags supported by the Audio Editor's `Data` tool.
 */
data class AudioMetadataTags(
  val title: String = "",
  val artist: String = "",
  val album: String = "",
  val genre: String = "",
  val year: String = "",
  val trackNumber: String = "",
  val comment: String = "",
) {
  val isEmpty: Boolean
    get() = title.isBlank() &&
      artist.isBlank() &&
      album.isBlank() &&
      genre.isBlank() &&
      year.isBlank() &&
      trackNumber.isBlank() &&
      comment.isBlank()

  val populatedFieldCount: Int
    get() = listOf(title, artist, album, genre, year, trackNumber, comment).count { it.isNotBlank() }

  fun sanitized(): AudioMetadataTags {
    fun clean(value: String, maxLen: Int = 256): String =
      value.replace("\u0000", "")
        .replace("\r", " ")
        .replace("\n", " ")
        .trim()
        .take(maxLen)

    return AudioMetadataTags(
      title = clean(title),
      artist = clean(artist),
      album = clean(album),
      genre = clean(genre, 128),
      year = clean(year, 32),
      trackNumber = clean(trackNumber, 32),
      comment = clean(comment, 512),
    )
  }

  fun toFfmpegMetadataMap(): Map<String, String> {
    val clean = sanitized()
    return buildMap {
      if (clean.title.isNotEmpty()) put("title", clean.title)
      if (clean.artist.isNotEmpty()) put("artist", clean.artist)
      if (clean.album.isNotEmpty()) put("album", clean.album)
      if (clean.genre.isNotEmpty()) put("genre", clean.genre)
      if (clean.year.isNotEmpty()) put("date", clean.year)
      if (clean.trackNumber.isNotEmpty()) put("track", clean.trackNumber)
      if (clean.comment.isNotEmpty()) put("comment", clean.comment)
    }
  }
}

/**
 * Interactive drag targets on the waveform clipping stage.
 */
enum class WaveformDragTarget {
  NONE,
  PLAYHEAD,
  START_HANDLE,
  END_HANDLE,
}

/**
 * Supported export formats for the Audio Editor, backed by [ConvertibleFormat] from [FileConverterEngine].
 */
enum class AudioExportFormat(
  val convertibleFormat: ConvertibleFormat,
  val label: String,
  val subtitle: String,
) {
  WAV(ConvertibleFormat.WAV, "WAV", "Lossless 16-bit PCM"),
  M4A(ConvertibleFormat.M4A, "M4A", "AAC in MPEG-4 container"),
  MP3(ConvertibleFormat.MP3, "MP3", "Universal MP3 audio"),
  AAC(ConvertibleFormat.AAC, "AAC", "AAC ADTS audio stream"),
  OGG(ConvertibleFormat.OGG, "OGG", "Ogg Vorbis audio"),
  FLAC(ConvertibleFormat.FLAC, "FLAC", "Lossless FLAC audio");

  val extension: String
    get() = convertibleFormat.extension

  val mimeType: String
    get() = convertibleFormat.mimeType

  companion object {
    fun fromFileName(fileName: String): AudioExportFormat {
      val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
      return entries.firstOrNull { it.extension.equals(ext, ignoreCase = true) } ?: WAV
    }
  }
}

/**
 * In-memory 16-bit PCM audio buffer used by [AudioEditorEngine] for waveform visualization,
 * non-destructive undo/redo editing, real-time preview playback, and export.
 */
data class AudioSampleBuffer(
  val samples: ShortArray,
  val sampleRate: Int = AudioEditorEngine.DEFAULT_SAMPLE_RATE,
  val channels: Int = 1,
) {
  val safeChannels: Int
    get() = channels.coerceIn(1, 2)

  val frameCount: Int
    get() = if (safeChannels > 0) samples.size / safeChannels else 0

  val durationMs: Long
    get() = if (sampleRate > 0) (frameCount * 1000L) / sampleRate else 0L

  val pcmByteSize: Long
    get() = samples.size * 2L

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is AudioSampleBuffer) return false
    return sampleRate == other.sampleRate &&
      channels == other.channels &&
      samples.contentEquals(other.samples)
  }

  override fun hashCode(): Int {
    var result = samples.contentHashCode()
    result = 31 * result + sampleRate
    result = 31 * result + channels
    return result
  }
}

/**
 * Snapshot stored in [ImageEditorHistory] to support multi-step undo/redo in the Audio Editor.
 */
data class AudioEditSnapshot(
  val buffer: AudioSampleBuffer,
  val trimStartFraction: Float = 0f,
  val trimEndFraction: Float = 1f,
  val metadata: AudioMetadataTags = AudioMetadataTags(),
  val actionLabel: String = "Original",
)

/**
 * Core audio processing engine for the Audio Editor tool.
 *
 * Reuses shared audio and file infrastructure across the app:
 * - [AudioRecorderEngine] for WAV headers, supported extensions, duration formatting, and `/Audio` directory resolution.
 * - [FileConverterEngine] for decoding compressed formats (`.m4a`, `.mp3`, `.aac`, `.ogg`, `.flac`, `.opus`) to PCM WAV
 *   and encoding edited audio back into target formats via Native `MediaCodec`/`MediaMuxer` and `FFmpegKit`.
 * - [FileManagerEngine] for file size formatting and filename validation.
 */
object AudioEditorEngine {

  const val DEFAULT_SAMPLE_RATE = 44100
  const val MIN_TRIM_SPAN_FRACTION = 0.02f

  /** Maximum number of 16-bit samples loaded into memory (~15 minutes mono at 44.1kHz). */
  private const val MAX_IN_MEMORY_SAMPLES = 40_000_000

  /**
   * Resolves which waveform drag target ([WaveformDragTarget.START_HANDLE], [WaveformDragTarget.END_HANDLE],
   * or [WaveformDragTarget.PLAYHEAD]) a pointer at [touchFraction] should control.
   *
   * Supports both single-finger and simultaneous multi-finger (dual-handle) clipping:
   * - If one handle is already claimed by another active finger ([alreadyClaimedTarget]),
   *   a second finger near the other handle (or anywhere on the opposite side) claims the remaining handle.
   * - When both handles are close together, directional disambiguation selects the start handle when touching
   *   at or left of the midpoint and the end handle when touching right of the midpoint.
   */
  fun resolveWaveformHandleTarget(
    touchFraction: Float,
    startFraction: Float,
    endFraction: Float,
    handleHitRadiusFraction: Float = 0.07f,
    alreadyClaimedTarget: WaveformDragTarget = WaveformDragTarget.NONE,
  ): WaveformDragTarget {
    val clampedTouch = touchFraction.coerceIn(0f, 1f)
    val clampedStart = startFraction.coerceIn(0f, 1f)
    val clampedEnd = endFraction.coerceIn(clampedStart, 1f)

    when (alreadyClaimedTarget) {
      WaveformDragTarget.START_HANDLE -> return WaveformDragTarget.END_HANDLE
      WaveformDragTarget.END_HANDLE -> return WaveformDragTarget.START_HANDLE
      else -> {}
    }

    val distStart = abs(clampedTouch - clampedStart)
    val distEnd = abs(clampedTouch - clampedEnd)
    val hitRadius = handleHitRadiusFraction.coerceIn(0.02f, 0.25f)

    if (distStart > hitRadius && distEnd > hitRadius) {
      return WaveformDragTarget.PLAYHEAD
    }

    if (abs(distStart - distEnd) < 0.015f) {
      val mid = (clampedStart + clampedEnd) * 0.5f
      return if (clampedTouch <= mid) {
        WaveformDragTarget.START_HANDLE
      } else {
        WaveformDragTarget.END_HANDLE
      }
    }

    return if (distStart <= distEnd) {
      WaveformDragTarget.START_HANDLE
    } else {
      WaveformDragTarget.END_HANDLE
    }
  }

  /**
   * Computes the updated `(startFraction, endFraction)` clipping bounds when the user drags
   * the start handle ([draggedStart]), the end handle ([draggedEnd]), or both handles simultaneously.
   *
   * Preserves whichever handle is not being dragged and enforces [minSpan] between start and end.
   */
  fun updateSelectionFromHandles(
    currentStart: Float,
    currentEnd: Float,
    draggedStart: Float? = null,
    draggedEnd: Float? = null,
    minSpan: Float = MIN_TRIM_SPAN_FRACTION,
  ): Pair<Float, Float> {
    val safeMinSpan = minSpan.coerceIn(0.005f, 0.5f)
    val baseStart = currentStart.coerceIn(0f, 1f - safeMinSpan)
    val baseEnd = currentEnd.coerceIn(baseStart + safeMinSpan, 1f)

    return when {
      draggedStart != null && draggedEnd != null -> {
        val low = min(draggedStart, draggedEnd).coerceIn(0f, 1f - safeMinSpan)
        val high = max(draggedStart, draggedEnd).coerceIn(low + safeMinSpan, 1f)
        val adjustedLow = min(low, high - safeMinSpan).coerceAtLeast(0f)
        adjustedLow to high
      }
      draggedStart != null -> {
        val newStart = draggedStart.coerceIn(0f, (baseEnd - safeMinSpan).coerceAtLeast(0f))
        newStart to baseEnd
      }
      draggedEnd != null -> {
        val newEnd = draggedEnd.coerceIn((baseStart + safeMinSpan).coerceAtMost(1f), 1f)
        baseStart to newEnd
      }
      else -> baseStart to baseEnd
    }
  }

  /**
   * Returns `true` if [file] has a supported audio extension or is recognized as an audio format by [FileConverterEngine].
   */
  fun isSupportedAudioFile(file: File): Boolean {
    if (file.isDirectory) return false
    val ext = file.extension.lowercase(Locale.ROOT)
    if (ext in AudioRecorderEngine.SUPPORTED_AUDIO_EXTENSIONS) return true
    return FileConverterEngine.detectFormat(file)?.category == ConversionMediaCategory.AUDIO
  }

  /**
   * Extracts normalized peak amplitude buckets in `0f..1f` for rendering the waveform canvas.
   */
  fun extractWaveformPeaks(
    buffer: AudioSampleBuffer,
    bucketCount: Int = 120,
  ): List<Float> {
    val count = bucketCount.coerceIn(1, 2000)
    val totalSamples = buffer.samples.size
    if (totalSamples == 0) return List(count) { 0f }

    val peaks = ArrayList<Float>(count)
    for (bucket in 0 until count) {
      val startIdx = ((bucket.toLong() * totalSamples) / count).toInt().coerceIn(0, totalSamples - 1)
      val endIdx = (((bucket + 1L) * totalSamples) / count).toInt().coerceIn(startIdx + 1, totalSamples)
      var maxAbs = 0
      for (i in startIdx until endIdx) {
        val sample = buffer.samples[i].toInt()
        val absVal = if (sample == Short.MIN_VALUE.toInt()) 32768 else abs(sample)
        if (absVal > maxAbs) maxAbs = absVal
      }
      peaks.add((maxAbs / 32768f).coerceIn(0f, 1f))
    }
    return peaks
  }

  /**
   * Computes the peak normalized amplitude (`0f..1f`) within `[startFraction, endFraction]`.
   */
  fun calculatePeakAmplitude(
    buffer: AudioSampleBuffer,
    startFraction: Float = 0f,
    endFraction: Float = 1f,
  ): Float {
    val (startSample, endSample) = resolveSampleRange(buffer, startFraction, endFraction)
    if (endSample <= startSample) return 0f
    var maxAbs = 0
    for (i in startSample until endSample) {
      val s = buffer.samples[i].toInt()
      val absVal = if (s == Short.MIN_VALUE.toInt()) 32768 else abs(s)
      if (absVal > maxAbs) maxAbs = absVal
    }
    return (maxAbs / 32768f).coerceIn(0f, 1f)
  }

  /**
   * Trims [buffer] to keep only the frames within `[startFraction, endFraction]`.
   */
  fun trim(
    buffer: AudioSampleBuffer,
    startFraction: Float,
    endFraction: Float,
  ): AudioSampleBuffer {
    if (buffer.samples.isEmpty()) return buffer
    val (startSample, endSample) = resolveSampleRange(buffer, startFraction, endFraction)
    if (endSample <= startSample) {
      return AudioSampleBuffer(
        samples = ShortArray(buffer.safeChannels),
        sampleRate = buffer.sampleRate,
        channels = buffer.safeChannels,
      )
    }
    val trimmed = buffer.samples.copyOfRange(startSample, endSample)
    return buffer.copy(samples = trimmed)
  }

  /**
   * Cuts (removes) the frames within `[startFraction, endFraction]` and splices the remaining parts together.
   */
  fun cutSelection(
    buffer: AudioSampleBuffer,
    startFraction: Float,
    endFraction: Float,
  ): AudioSampleBuffer {
    if (buffer.samples.isEmpty()) return buffer
    val (startSample, endSample) = resolveSampleRange(buffer, startFraction, endFraction)
    val prefixLen = startSample
    val suffixLen = (buffer.samples.size - endSample).coerceAtLeast(0)
    val remainingLen = prefixLen + suffixLen
    if (remainingLen <= 0) {
      return AudioSampleBuffer(
        samples = ShortArray(buffer.safeChannels),
        sampleRate = buffer.sampleRate,
        channels = buffer.safeChannels,
      )
    }
    val result = ShortArray(remainingLen)
    if (prefixLen > 0) {
      System.arraycopy(buffer.samples, 0, result, 0, prefixLen)
    }
    if (suffixLen > 0) {
      System.arraycopy(buffer.samples, endSample, result, prefixLen, suffixLen)
    }
    return buffer.copy(samples = result)
  }

  /**
   * Scales sample amplitudes within `[startFraction, endFraction]` by [gainMultiplier] (`0.0f` to `4.0f`).
   */
  fun adjustVolume(
    buffer: AudioSampleBuffer,
    gainMultiplier: Float,
    startFraction: Float = 0f,
    endFraction: Float = 1f,
  ): AudioSampleBuffer {
    if (buffer.samples.isEmpty()) return buffer
    val gain = gainMultiplier.coerceIn(0f, 4f)
    if (abs(gain - 1f) < 1e-4f) return buffer

    val (startSample, endSample) = resolveSampleRange(buffer, startFraction, endFraction)
    if (endSample <= startSample) return buffer

    val out = buffer.samples.copyOf()
    for (i in startSample until endSample) {
      val scaled = (out[i] * gain).roundToInt()
      out[i] = scaled.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return buffer.copy(samples = out)
  }

  /**
   * Normalizes the peak amplitude within `[startFraction, endFraction]` to [targetPeakFraction] (default `0.95f`).
   */
  fun normalize(
    buffer: AudioSampleBuffer,
    targetPeakFraction: Float = 0.95f,
    startFraction: Float = 0f,
    endFraction: Float = 1f,
  ): AudioSampleBuffer {
    val currentPeak = calculatePeakAmplitude(buffer, startFraction, endFraction)
    if (currentPeak <= 1e-5f) return buffer
    val target = targetPeakFraction.coerceIn(0.1f, 1.0f)
    val gain = (target / currentPeak).coerceIn(0.05f, 8.0f)
    val (startSample, endSample) = resolveSampleRange(buffer, startFraction, endFraction)
    val out = buffer.samples.copyOf()
    for (i in startSample until endSample) {
      val scaled = (out[i] * gain).roundToInt()
      out[i] = scaled.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return buffer.copy(samples = out)
  }

  /**
   * Applies linear fade-in and/or fade-out envelopes within `[startFraction, endFraction]`.
   */
  fun applyFade(
    buffer: AudioSampleBuffer,
    fadeInMs: Long,
    fadeOutMs: Long,
    startFraction: Float = 0f,
    endFraction: Float = 1f,
  ): AudioSampleBuffer {
    if (buffer.samples.isEmpty()) return buffer
    if (fadeInMs <= 0L && fadeOutMs <= 0L) return buffer

    val channels = buffer.safeChannels
    val (startSample, endSample) = resolveSampleRange(buffer, startFraction, endFraction)
    val startFrame = startSample / channels
    val endFrame = endSample / channels
    val regionFrames = endFrame - startFrame
    if (regionFrames <= 1) return buffer

    val fadeInFrames = ((fadeInMs.coerceAtLeast(0L) * buffer.sampleRate) / 1000L)
      .toInt()
      .coerceAtMost(regionFrames)
    val fadeOutFrames = ((fadeOutMs.coerceAtLeast(0L) * buffer.sampleRate) / 1000L)
      .toInt()
      .coerceAtMost(regionFrames)

    val out = buffer.samples.copyOf()
    for (frameOffset in 0 until regionFrames) {
      var envelope = 1f
      if (fadeInFrames > 0 && frameOffset < fadeInFrames) {
        envelope = min(envelope, frameOffset.toFloat() / fadeInFrames.toFloat())
      }
      val framesFromEnd = (regionFrames - 1) - frameOffset
      if (fadeOutFrames > 0 && framesFromEnd < fadeOutFrames) {
        envelope = min(envelope, framesFromEnd.toFloat() / fadeOutFrames.toFloat())
      }
      if (envelope < 1f) {
        val baseIdx = (startFrame + frameOffset) * channels
        for (ch in 0 until channels) {
          val s = out[baseIdx + ch]
          out[baseIdx + ch] = (s * envelope).roundToInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
        }
      }
    }
    return buffer.copy(samples = out)
  }

  /**
   * Changes playback speed (and pitch) by resampling [buffer] by [speedFactor] (`0.25f` to `4.0f`).
   */
  fun changeSpeed(
    buffer: AudioSampleBuffer,
    speedFactor: Float,
  ): AudioSampleBuffer {
    if (buffer.samples.isEmpty()) return buffer
    val speed = speedFactor.coerceIn(0.25f, 4.0f)
    if (abs(speed - 1f) < 1e-4f) return buffer

    val channels = buffer.safeChannels
    val inFrames = buffer.frameCount
    if (inFrames <= 1) return buffer

    val outFrames = max(1, (inFrames / speed).roundToInt())
      .coerceAtMost(MAX_IN_MEMORY_SAMPLES / channels)
    val outSamples = ShortArray(outFrames * channels)

    for (outFrame in 0 until outFrames) {
      val srcPos = outFrame * speed
      val frame0 = srcPos.toInt().coerceIn(0, inFrames - 1)
      val frame1 = (frame0 + 1).coerceAtMost(inFrames - 1)
      val frac = srcPos - frame0
      for (ch in 0 until channels) {
        val s0 = buffer.samples[frame0 * channels + ch]
        val s1 = buffer.samples[frame1 * channels + ch]
        val interpolated = s0 + (s1 - s0) * frac
        outSamples[outFrame * channels + ch] = interpolated.roundToInt()
          .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
          .toShort()
      }
    }
    return buffer.copy(samples = outSamples)
  }

  /**
   * Reverses the audio frames within `[startFraction, endFraction]` while preserving channel order.
   */
  fun reverse(
    buffer: AudioSampleBuffer,
    startFraction: Float = 0f,
    endFraction: Float = 1f,
  ): AudioSampleBuffer {
    if (buffer.samples.isEmpty()) return buffer
    val channels = buffer.safeChannels
    val (startSample, endSample) = resolveSampleRange(buffer, startFraction, endFraction)
    val startFrame = startSample / channels
    val endFrame = endSample / channels
    if (endFrame - startFrame <= 1) return buffer

    val out = buffer.samples.copyOf()
    var leftFrame = startFrame
    var rightFrame = endFrame - 1
    while (leftFrame < rightFrame) {
      val leftBase = leftFrame * channels
      val rightBase = rightFrame * channels
      for (ch in 0 until channels) {
        val tmp = out[leftBase + ch]
        out[leftBase + ch] = out[rightBase + ch]
        out[rightBase + ch] = tmp
      }
      leftFrame++
      rightFrame--
    }
    return buffer.copy(samples = out)
  }

  /**
   * Synthesizes a pleasant 4-note musical chord arpeggio (`C4 - E4 - G4 - C5`) so users can
   * explore the Audio Editor immediately without needing an existing file.
   */
  fun createSampleAudioBuffer(
    sampleRate: Int = 22050,
    durationMs: Long = 3200L,
  ): AudioSampleBuffer {
    val safeRate = sampleRate.coerceIn(8000, 48000)
    val totalFrames = ((durationMs.coerceIn(400L, 10_000L) * safeRate) / 1000L).toInt().coerceAtLeast(1)
    val samples = ShortArray(totalFrames)
    val noteFrequencies = doubleArrayOf(261.63, 329.63, 392.00, 523.25) // C4, E4, G4, C5
    val framesPerNote = (totalFrames / noteFrequencies.size).coerceAtLeast(1)

    for (frame in 0 until totalFrames) {
      val noteIdx = (frame / framesPerNote).coerceIn(0, noteFrequencies.lastIndex)
      val frameInNote = frame - (noteIdx * framesPerNote)
      val noteProgress = frameInNote.toDouble() / framesPerNote.toDouble()

      // Smooth attack & exponential-style decay envelope per note
      val attack = (noteProgress / 0.08).coerceIn(0.0, 1.0)
      val release = ((1.0 - noteProgress) / 0.25).coerceIn(0.0, 1.0)
      val envelope = attack * (0.35 + 0.65 * release)

      val freq = noteFrequencies[noteIdx]
      val t = frame.toDouble() / safeRate.toDouble()
      val fundamental = sin(2.0 * PI * freq * t)
      val harmonic2 = 0.35 * sin(2.0 * PI * (freq * 2.0) * t)
      val harmonic3 = 0.15 * sin(2.0 * PI * (freq * 3.0) * t)

      val normalized = ((fundamental + harmonic2 + harmonic3) / 1.5) * envelope * 0.75
      samples[frame] = (normalized * Short.MAX_VALUE).roundToInt()
        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
        .toShort()
    }
    return AudioSampleBuffer(samples = samples, sampleRate = safeRate, channels = 1)
  }

  /**
   * Builds a standard RIFF `LIST` `INFO` chunk containing non-empty [metadata] fields.
   * Returns an empty array when [metadata] has no populated fields.
   */
  fun createListInfoChunk(metadata: AudioMetadataTags): ByteArray {
    val clean = metadata.sanitized()
    if (clean.isEmpty) return ByteArray(0)

    val entries = listOf(
      "INAM" to clean.title,
      "IART" to clean.artist,
      "IPRD" to clean.album,
      "IGNR" to clean.genre,
      "ICRD" to clean.year,
      "ITRK" to clean.trackNumber,
      "ICMT" to clean.comment,
    ).filter { it.second.isNotEmpty() }

    if (entries.isEmpty()) return ByteArray(0)

    val subchunksOut = ByteArrayOutputStream()
    for ((fourCc, value) in entries) {
      val idBytes = fourCc.toByteArray(Charsets.US_ASCII)
      val payload = (value + "\u0000").toByteArray(Charsets.UTF_8)
      val sizeBuf = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(payload.size).array()
      subchunksOut.write(idBytes, 0, 4)
      subchunksOut.write(sizeBuf, 0, 4)
      subchunksOut.write(payload)
      if (payload.size % 2 == 1) {
        subchunksOut.write(0)
      }
    }

    val subchunkBytes = subchunksOut.toByteArray()
    val listDataSize = 4 + subchunkBytes.size
    val out = ByteBuffer.allocate(8 + listDataSize).order(ByteOrder.LITTLE_ENDIAN)
    out.put("LIST".toByteArray(Charsets.US_ASCII))
    out.putInt(listDataSize)
    out.put("INFO".toByteArray(Charsets.US_ASCII))
    out.put(subchunkBytes)
    return out.array()
  }

  /**
   * Builds FFmpeg `-metadata key=value` argument pairs for [metadata].
   */
  fun buildFfmpegMetadataArgs(metadata: AudioMetadataTags): List<String> {
    val map = metadata.toFfmpegMetadataMap()
    if (map.isEmpty()) return emptyList()
    return buildList {
      for ((key, value) in map) {
        add("-metadata")
        add("$key=$value")
      }
    }
  }

  /**
   * Writes [buffer] as a standard 16-bit PCM RIFF WAVE file using [AudioRecorderEngine.createWavHeader],
   * and appends a RIFF `LIST` `INFO` metadata chunk when [metadata] is non-empty.
   */
  fun writeWavFile(
    buffer: AudioSampleBuffer,
    outputFile: File,
    metadata: AudioMetadataTags = AudioMetadataTags(),
  ): Boolean {
    return try {
      outputFile.parentFile?.mkdirs()
      val pcmBytesLength = buffer.samples.size * 2L
      val listChunk = createListInfoChunk(metadata)
      val header = AudioRecorderEngine.createWavHeader(
        pcmDataLength = pcmBytesLength,
        sampleRate = buffer.sampleRate,
        channels = buffer.safeChannels,
        bitsPerSample = 16,
      )
      if (listChunk.isNotEmpty()) {
        val totalRiffDataLen = (pcmBytesLength + 36L + listChunk.size).toInt()
        ByteBuffer.wrap(header, 4, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(totalRiffDataLen)
      }
      BufferedOutputStream(FileOutputStream(outputFile)).use { out ->
        out.write(header)
        val chunkFrames = 4096
        val byteChunk = ByteBuffer.allocate(chunkFrames * 2).order(ByteOrder.LITTLE_ENDIAN)
        var offset = 0
        while (offset < buffer.samples.size) {
          byteChunk.clear()
          val count = min(chunkFrames, buffer.samples.size - offset)
          for (i in 0 until count) {
            byteChunk.putShort(buffer.samples[offset + i])
          }
          out.write(byteChunk.array(), 0, count * 2)
          offset += count
        }
        if (listChunk.isNotEmpty()) {
          out.write(listChunk)
        }
        out.flush()
      }
      outputFile.exists() && outputFile.length() >= 44L
    } catch (_: Exception) {
      false
    }
  }

  /**
   * Reads RIFF `LIST` `INFO` metadata tags from a WAV file if present.
   */
  fun readWavMetadata(file: File): AudioMetadataTags {
    if (!file.exists() || file.length() < 44L) return AudioMetadataTags()
    return try {
      RandomAccessFile(file, "r").use { raf ->
        val riffHeader = ByteArray(12)
        raf.readFully(riffHeader)
        val riff = String(riffHeader, 0, 4, Charsets.US_ASCII)
        val wave = String(riffHeader, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return AudioMetadataTags()

        var title = ""
        var artist = ""
        var album = ""
        var genre = ""
        var year = ""
        var trackNumber = ""
        var comment = ""

        while (raf.filePointer + 8L <= raf.length()) {
          val chunkHeader = ByteArray(8)
          raf.readFully(chunkHeader)
          val chunkId = String(chunkHeader, 0, 4, Charsets.US_ASCII)
          val chunkSize = ByteBuffer.wrap(chunkHeader, 4, 4)
            .order(ByteOrder.LITTLE_ENDIAN)
            .int
            .toLong() and 0xFFFFFFFFL
          val chunkStart = raf.filePointer

          if (chunkId == "LIST" && chunkSize >= 4L && chunkStart + chunkSize <= raf.length()) {
            val typeBytes = ByteArray(4)
            raf.readFully(typeBytes)
            val listType = String(typeBytes, 0, 4, Charsets.US_ASCII)
            if (listType == "INFO") {
              val listEnd = chunkStart + chunkSize
              while (raf.filePointer + 8L <= listEnd) {
                val subHeader = ByteArray(8)
                raf.readFully(subHeader)
                val subId = String(subHeader, 0, 4, Charsets.US_ASCII)
                val subSize = (
                  ByteBuffer.wrap(subHeader, 4, 4)
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .int
                    .toLong() and 0xFFFFFFFFL
                  ).coerceAtMost(listEnd - raf.filePointer)
                val subStart = raf.filePointer
                if (subSize in 1L..8192L) {
                  val subBytes = ByteArray(subSize.toInt())
                  raf.readFully(subBytes)
                  val text = String(subBytes, Charsets.UTF_8)
                    .trimEnd('\u0000')
                    .trim()
                  when (subId) {
                    "INAM" -> title = text
                    "IART" -> artist = text
                    "IPRD" -> album = text
                    "IGNR" -> genre = text
                    "ICRD" -> year = text
                    "ITRK", "IPRT" -> trackNumber = text
                    "ICMT" -> comment = text
                  }
                }
                val nextSub = subStart + subSize + (if (subSize % 2L == 1L) 1L else 0L)
                if (nextSub <= subStart || nextSub > listEnd) break
                raf.seek(nextSub)
              }
            }
          }

          val nextPos = chunkStart + chunkSize + (if (chunkSize % 2L == 1L) 1L else 0L)
          if (nextPos <= chunkStart || nextPos > raf.length()) break
          raf.seek(nextPos)
        }

        AudioMetadataTags(
          title = title,
          artist = artist,
          album = album,
          genre = genre,
          year = year,
          trackNumber = trackNumber,
          comment = comment,
        ).sanitized()
      }
    } catch (_: Throwable) {
      AudioMetadataTags()
    }
  }

  private fun parseSynchsafeInt(bytes: ByteArray, offset: Int = 0): Int {
    return ((bytes[offset].toInt() and 0x7F) shl 21) or
      ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
      ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
      (bytes[offset + 3].toInt() and 0x7F)
  }

  private fun skipId3v2ExtendedHeaderIfPresent(
    raf: RandomAccessFile,
    majorVersion: Int,
    headerFlags: Int,
    tagEnd: Long,
  ) {
    if ((headerFlags and 0x40) == 0) return
    if (raf.filePointer + 4L > tagEnd) {
      raf.seek(tagEnd)
      return
    }
    val extLenBytes = ByteArray(4)
    raf.readFully(extLenBytes)
    val targetOffset = if (majorVersion == 4) {
      // ID3v2.4 extended header size is a 4-byte synchsafe integer that includes the 4 size bytes
      val extSize = parseSynchsafeInt(extLenBytes).coerceAtLeast(4).toLong()
      10L + extSize
    } else {
      // ID3v2.3 extended header size is a 32-bit big-endian integer that excludes the 4 size bytes
      val extSize = ByteBuffer.wrap(extLenBytes).order(ByteOrder.BIG_ENDIAN).int.toLong() and 0xFFFFFFFFL
      10L + 4L + extSize
    }
    raf.seek(targetOffset.coerceIn(raf.filePointer, tagEnd))
  }

  private fun undoId3Unsynchronisation(data: ByteArray, startOffset: Int = 0): ByteArray {
    if (startOffset >= data.size) return ByteArray(0)
    val out = ByteArrayOutputStream(data.size - startOffset)
    var i = startOffset
    while (i < data.size) {
      val b = data[i].toInt() and 0xFF
      out.write(b)
      if (b == 0xFF && i + 1 < data.size && data[i + 1].toInt() == 0x00) {
        i += 2
      } else {
        i += 1
      }
    }
    return out.toByteArray()
  }

  private fun normalizeId3FramePayload(
    rawPayload: ByteArray,
    majorVersion: Int,
    tagFlags: Int,
    frameFormatFlags: Int,
  ): ByteArray? {
    var offset = 0
    if (majorVersion == 4) {
      // Skip unsupported compressed (0x08) or encrypted (0x04) frames
      if ((frameFormatFlags and 0x0C) != 0) return null
      // Grouping identity (0x40) adds 1 byte before frame payload
      if ((frameFormatFlags and 0x40) != 0) {
        offset += 1
      }
      // Data length indicator (0x01) adds a 4-byte synchsafe integer before frame payload
      if ((frameFormatFlags and 0x01) != 0) {
        offset += 4
      }
    } else if (majorVersion == 3) {
      // In ID3v2.3 format flags: 0x80 = compression, 0x40 = encryption, 0x20 = grouping identity
      if ((frameFormatFlags and 0xC0) != 0) return null
      if ((frameFormatFlags and 0x20) != 0) {
        offset += 1
      }
    }
    if (offset > rawPayload.size) return null
    val isUnsynced = (tagFlags and 0x80) != 0 || (majorVersion == 4 && (frameFormatFlags and 0x02) != 0)
    return if (isUnsynced) {
      undoId3Unsynchronisation(rawPayload, offset)
    } else if (offset > 0) {
      rawPayload.copyOfRange(offset, rawPayload.size)
    } else {
      rawPayload
    }
  }

  private fun isValidId3FrameId(frameId: String): Boolean {
    return frameId.length == 4 && frameId.all { it in 'A'..'Z' || it in '0'..'9' }
  }

  /**
   * Reads ID3v2 (`ID3v2.3` / `ID3v2.4`) text metadata frames (`TIT2`, `TPE1`, `TALB`, `TCON`,
   * `TYER`/`TDRC`, `TRCK`, `COMM`) from [file] if an ID3v2 header is present at offset 0.
   */
  fun readId3v2Metadata(file: File): AudioMetadataTags {
    if (!file.exists() || !file.isFile || file.length() < 10L) return AudioMetadataTags()
    return try {
      RandomAccessFile(file, "r").use { raf ->
        val header = ByteArray(10)
        raf.readFully(header)
        if (header[0] != 'I'.code.toByte() ||
          header[1] != 'D'.code.toByte() ||
          header[2] != '3'.code.toByte()
        ) {
          return AudioMetadataTags()
        }
        val majorVersion = header[3].toInt() and 0xFF
        val headerFlags = header[5].toInt() and 0xFF
        val tagSize = parseSynchsafeInt(header, 6)
        if (tagSize <= 0) return AudioMetadataTags()

        val tagEnd = (10L + tagSize).coerceAtMost(raf.length())
        skipId3v2ExtendedHeaderIfPresent(raf, majorVersion, headerFlags, tagEnd)

        var title = ""
        var artist = ""
        var album = ""
        var genre = ""
        var year = ""
        var trackNumber = ""
        var comment = ""

        while (raf.filePointer + 10L <= tagEnd) {
          val frameHeader = ByteArray(10)
          raf.readFully(frameHeader)
          if (frameHeader[0].toInt() == 0) break
          val frameId = String(frameHeader, 0, 4, Charsets.US_ASCII)
          if (!isValidId3FrameId(frameId)) break
          val frameSize = if (majorVersion == 4) {
            parseSynchsafeInt(frameHeader, 4)
          } else {
            ByteBuffer.wrap(frameHeader, 4, 4).order(ByteOrder.BIG_ENDIAN).int
          }
          val frameFormatFlags = frameHeader[9].toInt() and 0xFF
          val frameStart = raf.filePointer
          if (frameSize <= 0 || frameStart + frameSize > tagEnd) break

          if (frameSize in 1..65536) {
            val rawPayload = ByteArray(frameSize)
            raf.readFully(rawPayload)
            val payload = normalizeId3FramePayload(
              rawPayload = rawPayload,
              majorVersion = majorVersion,
              tagFlags = headerFlags,
              frameFormatFlags = frameFormatFlags,
            )
            if (payload != null && payload.isNotEmpty()) {
              val encoding = payload[0].toInt() and 0xFF
              val charset = when (encoding) {
                1 -> Charsets.UTF_16
                2 -> Charsets.UTF_16BE
                3 -> Charsets.UTF_8
                else -> Charsets.ISO_8859_1
              }
              if (frameId == "COMM") {
                if (payload.size > 4) {
                  // Skip 1 encoding byte + 3 language bytes + null-terminated short description
                  var textStart = 4
                  val isUtf16 = encoding == 1 || encoding == 2
                  if (isUtf16) {
                    while (textStart + 1 < payload.size &&
                      (payload[textStart].toInt() != 0 || payload[textStart + 1].toInt() != 0)
                    ) {
                      textStart += 2
                    }
                    if (textStart + 1 < payload.size) textStart += 2
                  } else {
                    while (textStart < payload.size && payload[textStart].toInt() != 0) {
                      textStart++
                    }
                    while (textStart < payload.size && payload[textStart].toInt() == 0) {
                      textStart++
                    }
                  }
                  if (textStart < payload.size) {
                    comment = String(payload, textStart, payload.size - textStart, charset)
                      .trim('\u0000')
                      .trim()
                  }
                }
              } else if (payload.size > 1) {
                val value = String(payload, 1, payload.size - 1, charset)
                  .trim('\u0000')
                  .trim()
                when (frameId) {
                  "TIT2" -> if (value.isNotEmpty()) title = value
                  "TPE1" -> if (value.isNotEmpty()) artist = value
                  "TPE2" -> if (artist.isEmpty() && value.isNotEmpty()) artist = value
                  "TALB" -> if (value.isNotEmpty()) album = value
                  "TCON" -> if (value.isNotEmpty()) genre = value
                  "TYER", "TDRC" -> if (value.isNotEmpty()) year = value
                  "TRCK" -> if (value.isNotEmpty()) trackNumber = value
                }
              }
            }
          }
          raf.seek(frameStart + frameSize)
        }

        AudioMetadataTags(
          title = title,
          artist = artist,
          album = album,
          genre = genre,
          year = year,
          trackNumber = trackNumber,
          comment = comment,
        ).sanitized()
      }
    } catch (_: Throwable) {
      AudioMetadataTags()
    }
  }

  /**
   * Writes or updates an `ID3v2.3` metadata header at the beginning of [file], preserving any
   * non-text frames (such as `APIC` album art) and all following audio payload bytes.
   */
  fun writeId3v2Metadata(file: File, metadata: AudioMetadataTags): Boolean {
    if (!file.exists() || !file.isFile) return false
    val clean = metadata.sanitized()
    val editableFrameIds = setOf("TIT2", "TPE1", "TALB", "TCON", "TYER", "TDRC", "TRCK", "COMM")
    return try {
      val preservedFrames = ByteArrayOutputStream()
      var audioPayloadOffset = 0L

      RandomAccessFile(file, "r").use { raf ->
        if (raf.length() >= 10L) {
          val header = ByteArray(10)
          raf.readFully(header)
          if (header[0] == 'I'.code.toByte() &&
            header[1] == 'D'.code.toByte() &&
            header[2] == '3'.code.toByte()
          ) {
            val majorVersion = header[3].toInt() and 0xFF
            val headerFlags = header[5].toInt() and 0xFF
            val tagSize = parseSynchsafeInt(header, 6)
            val tagEnd = (10L + tagSize).coerceAtMost(raf.length())
            audioPayloadOffset = tagEnd
            skipId3v2ExtendedHeaderIfPresent(raf, majorVersion, headerFlags, tagEnd)

            while (raf.filePointer + 10L <= tagEnd) {
              val frameHeader = ByteArray(10)
              raf.readFully(frameHeader)
              if (frameHeader[0].toInt() == 0) break
              val frameId = String(frameHeader, 0, 4, Charsets.US_ASCII)
              if (!isValidId3FrameId(frameId)) break
              val frameSize = if (majorVersion == 4) {
                parseSynchsafeInt(frameHeader, 4)
              } else {
                ByteBuffer.wrap(frameHeader, 4, 4).order(ByteOrder.BIG_ENDIAN).int
              }
              val frameFormatFlags = frameHeader[9].toInt() and 0xFF
              val frameStart = raf.filePointer
              if (frameSize <= 0 || frameStart + frameSize > tagEnd) break
              if (frameId !in editableFrameIds && frameSize <= 16 * 1024 * 1024) {
                val rawFramePayload = ByteArray(frameSize)
                raf.readFully(rawFramePayload)
                val cleanPayload = normalizeId3FramePayload(
                  rawPayload = rawFramePayload,
                  majorVersion = majorVersion,
                  tagFlags = headerFlags,
                  frameFormatFlags = frameFormatFlags,
                )
                if (cleanPayload != null && cleanPayload.isNotEmpty()) {
                  val v23FrameHeader = ByteBuffer.allocate(10).order(ByteOrder.BIG_ENDIAN).apply {
                    put(frameId.toByteArray(Charsets.US_ASCII), 0, 4)
                    putInt(cleanPayload.size)
                    putShort(0)
                  }.array()
                  preservedFrames.write(v23FrameHeader)
                  preservedFrames.write(cleanPayload)
                }
              }
              raf.seek(frameStart + frameSize)
            }
          }
        }
      }

      val framesOut = ByteArrayOutputStream()
      fun writeTextFrame(frameId: String, value: String) {
        if (value.isEmpty()) return
        val textBytes = value.toByteArray(Charsets.UTF_8)
        val payloadSize = 1 + textBytes.size
        val header = ByteBuffer.allocate(10).order(ByteOrder.BIG_ENDIAN).apply {
          put(frameId.toByteArray(Charsets.US_ASCII), 0, 4)
          putInt(payloadSize)
          putShort(0)
        }.array()
        framesOut.write(header)
        framesOut.write(3) // UTF-8 encoding
        framesOut.write(textBytes)
      }

      writeTextFrame("TIT2", clean.title)
      writeTextFrame("TPE1", clean.artist)
      writeTextFrame("TALB", clean.album)
      writeTextFrame("TCON", clean.genre)
      writeTextFrame("TYER", clean.year)
      writeTextFrame("TRCK", clean.trackNumber)

      if (clean.comment.isNotEmpty()) {
        val commentBytes = clean.comment.toByteArray(Charsets.UTF_8)
        val payloadSize = 1 + 3 + 1 + commentBytes.size
        val header = ByteBuffer.allocate(10).order(ByteOrder.BIG_ENDIAN).apply {
          put("COMM".toByteArray(Charsets.US_ASCII), 0, 4)
          putInt(payloadSize)
          putShort(0)
        }.array()
        framesOut.write(header)
        framesOut.write(3) // UTF-8 encoding
        framesOut.write("eng".toByteArray(Charsets.US_ASCII))
        framesOut.write(0) // empty description terminator
        framesOut.write(commentBytes)
      }

      val preservedBytes = preservedFrames.toByteArray()
      if (preservedBytes.isNotEmpty()) {
        framesOut.write(preservedBytes)
      }

      val allFrames = framesOut.toByteArray()
      val tempOut = File(file.parentFile ?: File("."), ".id3meta_${System.nanoTime()}_${file.name}")
      try {
        BufferedOutputStream(FileOutputStream(tempOut)).use { out ->
          if (allFrames.isNotEmpty()) {
            val tagSize = allFrames.size
            val id3Header = byteArrayOf(
              'I'.code.toByte(),
              'D'.code.toByte(),
              '3'.code.toByte(),
              3, // ID3v2.3
              0,
              0,
              ((tagSize shr 21) and 0x7F).toByte(),
              ((tagSize shr 14) and 0x7F).toByte(),
              ((tagSize shr 7) and 0x7F).toByte(),
              (tagSize and 0x7F).toByte(),
            )
            out.write(id3Header)
            out.write(allFrames)
          }
          RandomAccessFile(file, "r").use { raf ->
            raf.seek(audioPayloadOffset)
            val buf = ByteArray(8192)
            while (true) {
              val read = raf.read(buf)
              if (read <= 0) break
              out.write(buf, 0, read)
            }
          }
          out.flush()
        }
        tempOut.copyTo(file, overwrite = true)
        true
      } finally {
        tempOut.delete()
      }
    } catch (_: Throwable) {
      false
    }
  }

  /**
   * Stream-copies a RIFF WAVE [file] and replaces or appends its `LIST` `INFO` metadata chunk
   * without decoding PCM samples into memory.
   */
  fun updateWavMetadataInPlace(file: File, metadata: AudioMetadataTags): Boolean {
    if (!file.exists() || !file.isFile || file.length() < 44L) return false
    return try {
      val keptChunks = mutableListOf<Pair<Long, Long>>()
      var hasFmt = false
      var hasData = false
      RandomAccessFile(file, "r").use { raf ->
        val fileLen = raf.length()
        val riffHeader = ByteArray(12)
        raf.readFully(riffHeader)
        val riff = String(riffHeader, 0, 4, Charsets.US_ASCII)
        val wave = String(riffHeader, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return false

        while (raf.filePointer + 8L <= fileLen) {
          val chunkStart = raf.filePointer
          val chunkHeader = ByteArray(8)
          raf.readFully(chunkHeader)
          val chunkId = String(chunkHeader, 0, 4, Charsets.US_ASCII)
          val chunkSize = ByteBuffer.wrap(chunkHeader, 4, 4)
            .order(ByteOrder.LITTLE_ENDIAN)
            .int
            .toLong() and 0xFFFFFFFFL
          val dataStart = raf.filePointer
          if (dataStart + chunkSize > fileLen) break

          var isInfoList = false
          if (chunkId == "LIST" && chunkSize >= 4L) {
            val typeBytes = ByteArray(4)
            raf.readFully(typeBytes)
            if (String(typeBytes, 0, 4, Charsets.US_ASCII) == "INFO") {
              isInfoList = true
            }
          }
          if (chunkId == "fmt ") hasFmt = true
          if (chunkId == "data") hasData = true

          val paddedDataSize = chunkSize + (if (chunkSize % 2L == 1L) 1L else 0L)
          if (!isInfoList) {
            keptChunks.add(chunkStart to (8L + chunkSize))
          }
          val nextPos = dataStart + paddedDataSize
          if (nextPos <= chunkStart || nextPos > fileLen) break
          raf.seek(nextPos)
        }
      }

      if (!hasFmt || !hasData) return false

      val listChunk = createListInfoChunk(metadata.sanitized())
      val keptTotalPadded = keptChunks.sumOf { (_, len) -> len + (if (len % 2L == 1L) 1L else 0L) }
      val riffPayloadSize = (4L + keptTotalPadded + listChunk.size).toInt()

      val tempOut = File(file.parentFile ?: File("."), ".wavmeta_${System.nanoTime()}_${file.name}")
      try {
        BufferedOutputStream(FileOutputStream(tempOut)).use { out ->
          val header = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(riffPayloadSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
          }.array()
          out.write(header)

          RandomAccessFile(file, "r").use { raf ->
            val buf = ByteArray(8192)
            for ((offset, length) in keptChunks) {
              raf.seek(offset)
              var remaining = length
              while (remaining > 0L) {
                val toRead = min(buf.size.toLong(), remaining).toInt()
                val read = raf.read(buf, 0, toRead)
                if (read <= 0) break
                out.write(buf, 0, read)
                remaining -= read
              }
              if (length % 2L == 1L) {
                out.write(0)
              }
            }
          }
          if (listChunk.isNotEmpty()) {
            out.write(listChunk)
          }
          out.flush()
        }
        tempOut.copyTo(file, overwrite = true)
        true
      } finally {
        tempOut.delete()
      }
    } catch (_: Throwable) {
      false
    }
  }

  /**
   * Fast pure-Kotlin reader for embedded RIFF `LIST` `INFO` (WAV) or `ID3v2` (MP3) metadata tags.
   */
  fun readEmbeddedFileMetadata(file: File): AudioMetadataTags {
    if (!file.exists() || !file.isFile || file.length() < 10L) return AudioMetadataTags()
    val wavTags = readWavMetadata(file)
    if (!wavTags.isEmpty) return wavTags
    return readId3v2Metadata(file)
  }

  /**
   * Reads audio metadata tags from [file] using RIFF `LIST` `INFO` and `ID3v2` parsing,
   * supplemented by Android [MediaMetadataRetriever] and [FFprobeKit] for all audio formats.
   */
  fun readAudioMetadata(file: File): AudioMetadataTags {
    if (!file.exists() || !file.isFile || file.length() <= 0L) return AudioMetadataTags()

    var tags = readEmbeddedFileMetadata(file)

    // Supplement via MediaMetadataRetriever when available
    val retriever = try {
      MediaMetadataRetriever()
    } catch (_: Throwable) {
      null
    }
    if (retriever != null) {
      try {
        retriever.setDataSource(file.absolutePath)
        val mmrTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim().orEmpty()
        val mmrArtist = (
          retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
            ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_AUTHOR)
          )?.trim().orEmpty()
        val mmrAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.trim().orEmpty()
        val mmrGenre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.trim().orEmpty()
        val mmrYear = (
          retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
            ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)
          )?.trim().orEmpty()
        val mmrTrack = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)?.trim().orEmpty()

        tags = tags.copy(
          title = tags.title.ifBlank { mmrTitle },
          artist = tags.artist.ifBlank { mmrArtist },
          album = tags.album.ifBlank { mmrAlbum },
          genre = tags.genre.ifBlank { mmrGenre },
          year = tags.year.ifBlank { mmrYear },
          trackNumber = tags.trackNumber.ifBlank { mmrTrack },
        )
      } catch (_: Throwable) {
      } finally {
        try {
          retriever.release()
        } catch (_: Throwable) {}
      }
    }

    // Supplement via FFprobeKit format tags (e.g. comment, Vorbis/ID3/MP4 tags) when available
    try {
      val session = FFprobeKit.getMediaInformation(file.absolutePath)
      val formatTags = session?.mediaInformation?.tags
      if (formatTags != null) {
        fun optTag(vararg keys: String): String {
          for (k in keys) {
            val v = formatTags.optString(k, "").trim()
            if (v.isNotEmpty()) return v
            val upper = formatTags.optString(k.uppercase(Locale.ROOT), "").trim()
            if (upper.isNotEmpty()) return upper
          }
          return ""
        }
        tags = tags.copy(
          title = tags.title.ifBlank { optTag("title", "INAM") },
          artist = tags.artist.ifBlank { optTag("artist", "album_artist", "author", "IART") },
          album = tags.album.ifBlank { optTag("album", "IPRD") },
          genre = tags.genre.ifBlank { optTag("genre", "IGNR") },
          year = tags.year.ifBlank { optTag("date", "year", "ICRD") },
          trackNumber = tags.trackNumber.ifBlank { optTag("track", "ITRK") },
          comment = tags.comment.ifBlank { optTag("comment", "description", "ICMT") },
        )
      }
    } catch (_: Throwable) {
      // FFprobeKit native libraries may not be loaded in local JVM tests
    }

    return tags.sanitized()
  }

  /**
   * Writes [metadata] tags into an existing audio [file] in place.
   * Supports direct lossless RIFF `LIST` `INFO` chunk updates for WAV files, FFmpeg stream-copy
   * metadata tagging for compressed formats, and pure-Kotlin `ID3v2.3` tagging fallback.
   */
  fun writeAudioMetadata(file: File, metadata: AudioMetadataTags): Boolean {
    if (!file.exists() || !file.isFile) return false
    val clean = metadata.sanitized()
    if (updateWavMetadataInPlace(file, clean)) {
      return true
    }
    readWavFile(file)?.let { wavBuffer ->
      return writeWavFile(wavBuffer, file, clean)
    }
    val ffmpegWritten = try {
      val tempOut = File(file.parentFile ?: File("."), ".meta_${System.nanoTime()}_${file.name}")
      try {
        val args = mutableListOf(
          "-y",
          "-i",
          file.absolutePath,
          "-map_metadata",
          "-1",
          "-c",
          "copy",
        )
        args.addAll(buildFfmpegMetadataArgs(clean))
        args.add(tempOut.absolutePath)
        val session = FFmpegKit.executeWithArguments(args.toTypedArray())
        if (ReturnCode.isSuccess(session.returnCode) && tempOut.exists() && tempOut.length() > 0L) {
          tempOut.copyTo(file, overwrite = true)
          true
        } else {
          false
        }
      } finally {
        tempOut.delete()
      }
    } catch (_: Throwable) {
      false
    }
    if (ffmpegWritten) return true
    return writeId3v2Metadata(file, clean)
  }

  /**
   * Parses a RIFF WAVE file into a 16-bit PCM [AudioSampleBuffer].
   * Supports 8-bit unsigned PCM, 16-bit signed PCM, 24-bit signed PCM, 32-bit signed PCM,
   * 32-bit IEEE float WAVs, `WAVE_FORMAT_EXTENSIBLE` (`0xFFFE`), and multichannel surround downmixing.
   */
  fun readWavFile(file: File): AudioSampleBuffer? {
    if (!file.exists() || file.length() < 44L) return null
    return try {
      RandomAccessFile(file, "r").use { raf ->
        val fileLen = raf.length()
        val riffHeader = ByteArray(12)
        raf.readFully(riffHeader)
        val riff = String(riffHeader, 0, 4, Charsets.US_ASCII)
        val wave = String(riffHeader, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return null

        var hasFmt = false
        var audioFormat = 1
        var channels = 1
        var sampleRate = DEFAULT_SAMPLE_RATE
        var bitsPerSample = 16
        var channelMask = 0
        var dataOffset = -1L
        var dataSize = 0L

        while (raf.filePointer + 8L <= fileLen) {
          val chunkHeader = ByteArray(8)
          raf.readFully(chunkHeader)
          val chunkId = String(chunkHeader, 0, 4, Charsets.US_ASCII)
          val chunkSize = ByteBuffer.wrap(chunkHeader, 4, 4)
            .order(ByteOrder.LITTLE_ENDIAN)
            .int
            .toLong() and 0xFFFFFFFFL
          val chunkStart = raf.filePointer

          if (chunkId == "fmt " && chunkSize >= 16L && chunkStart + 16L <= fileLen) {
            val fmtReadLen = min(chunkSize, min(40L, fileLen - chunkStart)).toInt()
            val fmtBytes = ByteArray(fmtReadLen)
            raf.readFully(fmtBytes)
            val bb = ByteBuffer.wrap(fmtBytes).order(ByteOrder.LITTLE_ENDIAN)
            var rawFormat = bb.getShort(0).toInt() and 0xFFFF
            if (rawFormat == 0xFFFE && fmtBytes.size >= 26) {
              channelMask = bb.getInt(20)
              rawFormat = bb.getShort(24).toInt() and 0xFFFF
            }
            audioFormat = rawFormat
            channels = (bb.getShort(2).toInt() and 0xFFFF).coerceIn(1, 8)
            sampleRate = bb.getInt(4).coerceIn(4000, 192000)
            bitsPerSample = (bb.getShort(14).toInt() and 0xFFFF)
            hasFmt = (audioFormat == 1 || audioFormat == 3) && bitsPerSample in setOf(8, 16, 24, 32)
            if (!hasFmt) return null
            if (dataOffset >= 0L) break
          } else if (chunkId == "data") {
            dataOffset = chunkStart
            dataSize = min(chunkSize, (fileLen - chunkStart).coerceAtLeast(0L))
            if (hasFmt) break
          }

          val nextPos = chunkStart + chunkSize + (chunkSize and 1L)
          if (nextPos <= chunkStart || nextPos > fileLen) break
          raf.seek(nextPos)
        }

        if (!hasFmt || dataOffset < 0L || dataSize <= 0L) return null
        val bytesPerSample = (bitsPerSample / 8).coerceAtLeast(1)
        val maxSamplesByByteArray = ((Int.MAX_VALUE - 64) / bytesPerSample).toLong()
        val cappedSamplesLong = min(
          dataSize / bytesPerSample.toLong(),
          min(MAX_IN_MEMORY_SAMPLES.toLong(), maxSamplesByByteArray),
        )
        val totalFrames = (cappedSamplesLong / channels.toLong()).toInt()
        val totalInputSamples = totalFrames * channels
        if (totalFrames <= 0 || totalInputSamples <= 0) return null

        raf.seek(dataOffset)
        val rawBytes = ByteArray(totalInputSamples * bytesPerSample)
        raf.readFully(rawBytes)
        val bb = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN)

        fun decodeChannelSample(frame: Int, ch: Int): Int {
          val sampleIdx = frame * channels + ch
          val bytePos = sampleIdx * bytesPerSample
          return when {
            bitsPerSample == 8 -> {
              val u8 = rawBytes[bytePos].toInt() and 0xFF
              ((u8 - 128) shl 8).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            }
            bitsPerSample == 16 -> {
              bb.getShort(bytePos).toInt()
            }
            bitsPerSample == 24 -> {
              val b1 = rawBytes[bytePos + 1].toInt() and 0xFF
              val b2 = rawBytes[bytePos + 2].toInt()
              (b2 shl 8) or b1
            }
            bitsPerSample == 32 && audioFormat == 3 -> {
              val rawF = bb.getFloat(bytePos)
              // NaN carries no sample information -> silence; +/-Infinity hard-clips to full scale.
              val safeF = if (rawF.isNaN()) 0f else rawF.coerceIn(-1f, 1f)
              (safeF * Short.MAX_VALUE).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            }
            bitsPerSample == 32 -> {
              bb.getInt(bytePos) shr 16
            }
            else -> 0
          }
        }

        val outChannels = channels.coerceIn(1, 2)
        val outSamples = ShortArray(totalFrames * outChannels)
        val centerGain = 0.70710677f

        if (channels == 1) {
          for (frame in 0 until totalFrames) {
            outSamples[frame] = decodeChannelSample(frame, 0).toShort()
          }
        } else if (channels == 2) {
          for (frame in 0 until totalFrames) {
            outSamples[frame * 2] = decodeChannelSample(frame, 0).toShort()
            outSamples[frame * 2 + 1] = decodeChannelSample(frame, 1).toShort()
          }
        } else {
          // Multichannel (>2ch) ITU-style stereo downmix preserving center vocals (ch=2 at -3 dB / 0.707f)
          val isPureQuadWithoutCenter = channels == 4 && channelMask != 0 && (channelMask and 0x04) == 0
          for (frame in 0 until totalFrames) {
            var left = decodeChannelSample(frame, 0).toFloat()
            var right = decodeChannelSample(frame, 1).toFloat()
            if (isPureQuadWithoutCenter) {
              left += decodeChannelSample(frame, 2) * centerGain
              right += decodeChannelSample(frame, 3) * centerGain
            } else {
              // ch=2 is Front Center (vocals/dialogue) -> mix equally into L & R at 0.707f
              val center = decodeChannelSample(frame, 2) * centerGain
              left += center
              right += center
              when (channels) {
                4 -> {
                  val backCenter = decodeChannelSample(frame, 3) * 0.5f
                  left += backCenter
                  right += backCenter
                }
                5 -> {
                  left += decodeChannelSample(frame, 3) * centerGain
                  right += decodeChannelSample(frame, 4) * centerGain
                }
                else -> {
                  // 5.1 (6ch) / 6.1 (7ch) / 7.1 (8ch): ch=3 is LFE, ch=4/6 surround L, ch=5/7 surround R
                  if (channels >= 5) left += decodeChannelSample(frame, 4) * centerGain
                  if (channels >= 6) right += decodeChannelSample(frame, 5) * centerGain
                  if (channels >= 7) left += decodeChannelSample(frame, 6) * centerGain
                  if (channels >= 8) right += decodeChannelSample(frame, 7) * centerGain
                }
              }
            }
            outSamples[frame * 2] = left.roundToInt()
              .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
              .toShort()
            outSamples[frame * 2 + 1] = right.roundToInt()
              .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
              .toShort()
          }
        }

        AudioSampleBuffer(
          samples = outSamples,
          sampleRate = sampleRate,
          channels = outChannels,
        )
      }
    } catch (_: Exception) {
      null
    }
  }

  /**
   * Loads any supported audio file into an [AudioSampleBuffer].
   * Uses direct RIFF WAV parsing when possible, or delegates to [FileConverterEngine]
   * (`convertMediaToWavNative` + `convertFile` FFmpeg backup) for compressed formats.
   */
  suspend fun loadAudioFile(
    context: Context?,
    file: File,
  ): Result<AudioSampleBuffer> = withContext(Dispatchers.IO) {
    if (!file.exists() || !file.isFile || file.length() <= 0L) {
      return@withContext Result.failure(IllegalArgumentException("Audio file does not exist or is empty."))
    }

    // 1. Direct WAV read fast-path
    readWavFile(file)?.let { wavBuffer ->
      if (wavBuffer.samples.isNotEmpty()) {
        return@withContext Result.success(wavBuffer)
      }
    }

    // 2. Decode compressed audio via shared FileConverterEngine
    val tempDir = context?.cacheDir ?: file.parentFile ?: File(System.getProperty("java.io.tmpdir") ?: "/tmp")
    val tempWav = File.createTempFile("audio_editor_decode_", ".wav", tempDir)
    var convertedFile: File? = null
    try {
      val nativeSuccess = try {
        FileConverterEngine.convertMediaToWavNative(file, tempWav)
      } catch (_: Throwable) {
        false
      }

      val wavToRead = if (nativeSuccess && tempWav.exists() && tempWav.length() > 44L) {
        tempWav
      } else if (context != null) {
        val convResult = FileConverterEngine.convertFile(
          sourceFile = file,
          targetFormat = ConvertibleFormat.WAV,
          outputDir = tempDir,
          desiredStem = "audio_editor_ffmpeg_${System.nanoTime()}",
          context = context,
        )
        convertedFile = convResult.outputFile
        convResult.outputFile ?: tempWav
      } else {
        tempWav
      }

      val decodedBuffer = readWavFile(wavToRead)
      if (decodedBuffer != null && decodedBuffer.samples.isNotEmpty()) {
        Result.success(decodedBuffer)
      } else {
        Result.failure(IllegalStateException("Could not decode ${file.name} into PCM audio."))
      }
    } catch (e: Exception) {
      Result.failure(e)
    } finally {
      tempWav.delete()
      convertedFile?.delete()
    }
  }

  /**
   * Produces the effective [AudioSampleBuffer] to save or share by applying any uncommitted
   * slider adjustments (volume gain, fade-in/out, speed factor) and active clip selection
   * (`[trimStartFraction, trimEndFraction]`) on top of [buffer].
   */
  fun buildEffectiveOutputBuffer(
    buffer: AudioSampleBuffer,
    trimStartFraction: Float = 0f,
    trimEndFraction: Float = 1f,
    volumeGainPercent: Float = 100f,
    fadeInSeconds: Float = 0f,
    fadeOutSeconds: Float = 0f,
    speedMultiplier: Float = 1.0f,
    applyTrimSelection: Boolean = true,
  ): AudioSampleBuffer {
    var working = buffer
    val gainMultiplier = volumeGainPercent / 100f
    if (abs(gainMultiplier - 1f) > 0.01f) {
      working = adjustVolume(
        buffer = working,
        gainMultiplier = gainMultiplier,
        startFraction = trimStartFraction,
        endFraction = trimEndFraction,
      )
    }
    val fadeInMs = (fadeInSeconds * 1000f).roundToInt().toLong()
    val fadeOutMs = (fadeOutSeconds * 1000f).roundToInt().toLong()
    if (fadeInMs > 0L || fadeOutMs > 0L) {
      working = applyFade(
        buffer = working,
        fadeInMs = fadeInMs,
        fadeOutMs = fadeOutMs,
        startFraction = trimStartFraction,
        endFraction = trimEndFraction,
      )
    }
    if (applyTrimSelection && (trimStartFraction > 0.005f || trimEndFraction < 0.995f)) {
      working = trim(working, trimStartFraction, trimEndFraction)
    }
    if (abs(speedMultiplier - 1f) >= 0.02f) {
      working = changeSpeed(working, speedMultiplier)
    }
    return working
  }

  /**
   * Exports [buffer] to [outputFile] in the specified [format], reusing [AudioRecorderEngine]
   * for WAV headers and [FileConverterEngine] for M4A, MP3, AAC, OGG, and FLAC encoding.
   * When [overwriteExisting] is `true`, writes directly to [outputFile] in place instead of
   * appending a collision counter suffix.
   */
  suspend fun exportAudioBuffer(
    context: Context,
    buffer: AudioSampleBuffer,
    outputFile: File,
    format: AudioExportFormat,
    overwriteExisting: Boolean = false,
    metadata: AudioMetadataTags = AudioMetadataTags(),
    sourceFile: File? = null,
  ): Result<File> = withContext(Dispatchers.IO) {
    val bgTaskId = "audio_export_${outputFile.name}_${System.nanoTime()}"
    val currentJob = coroutineContext[Job]
    BackgroundProcessManager.startTask(
      context = context,
      taskId = bgTaskId,
      tool = Tool.AUDIO_EDITOR,
      title = "Exporting audio",
      detail = "${outputFile.name} (${format.label})",
      onCancel = {
        runCatching { FFmpegKit.cancel() }
        currentJob?.cancel()
      },
    )
    try {
      val cleanMetadata = metadata.sanitized()
      val outDir = outputFile.parentFile ?: AudioRecorderEngine.getDefaultAudioDirectory(context)
      outDir.mkdirs()
      val desiredStem = FileConverterEngine.extractFileStem(outputFile.name)

      if (format == AudioExportFormat.WAV) {
        val targetWav = if (overwriteExisting) {
          File(outDir, "$desiredStem.${format.extension}")
        } else {
          FileConverterEngine.resolveOutputFile(
            outputDir = outDir,
            desiredStem = desiredStem,
            targetFormat = ConvertibleFormat.WAV,
            sourceFile = sourceFile,
          )
        }
        return@withContext if (writeWavFile(buffer, targetWav, cleanMetadata)) {
          Result.success(targetWav)
        } else {
          Result.failure(IllegalStateException("Failed to write WAV file."))
        }
      }

      val resolvedTargetFile = if (overwriteExisting) {
        File(outDir, "$desiredStem.${format.extension}")
      } else {
        FileConverterEngine.resolveOutputFile(
          outputDir = outDir,
          desiredStem = desiredStem,
          targetFormat = format.convertibleFormat,
          sourceFile = sourceFile,
        )
      }
      val resolvedStem = FileConverterEngine.extractFileStem(resolvedTargetFile.name)

      val tempWav = File.createTempFile("audio_editor_export_", ".wav", context.cacheDir)
      try {
        if (!writeWavFile(buffer, tempWav, cleanMetadata)) {
          return@withContext Result.failure(IllegalStateException("Failed to stage temporary WAV for encoding."))
        }
        val convertDir = if (overwriteExisting) context.cacheDir else outDir
        val convResult = FileConverterEngine.convertFile(
          sourceFile = tempWav,
          targetFormat = format.convertibleFormat,
          outputDir = convertDir,
          desiredStem = if (overwriteExisting) "overwrite_stage_${System.nanoTime()}" else resolvedStem,
          context = context,
          showBackgroundNotification = false,
        )
        val stagedFile = convResult.outputFile
        if (convResult.success && stagedFile != null && stagedFile.exists() && stagedFile.length() > 0L) {
          if (!cleanMetadata.isEmpty) {
            writeAudioMetadata(stagedFile, cleanMetadata)
          }
          if (overwriteExisting) {
            val destination = File(outDir, "$desiredStem.${format.extension}")
            stagedFile.copyTo(destination, overwrite = true)
            stagedFile.delete()
            Result.success(destination)
          } else {
            Result.success(stagedFile)
          }
        } else {
          Result.failure(IllegalStateException(convResult.message.ifBlank { "Failed to encode ${format.label} audio." }))
        }
      } finally {
        tempWav.delete()
      }
    } catch (e: Exception) {
      Result.failure(e)
    } finally {
      BackgroundProcessManager.finishTask(context, bgTaskId)
    }
  }

  private fun resolveSampleRange(
    buffer: AudioSampleBuffer,
    startFraction: Float,
    endFraction: Float,
  ): Pair<Int, Int> {
    val channels = buffer.safeChannels
    val totalFrames = buffer.frameCount
    if (totalFrames <= 0) return 0 to 0
    val clampedStart = startFraction.coerceIn(0f, 1f)
    val clampedEnd = endFraction.coerceIn(clampedStart, 1f)
    val startFrame = (clampedStart * totalFrames).roundToInt().coerceIn(0, totalFrames)
    val endFrame = (clampedEnd * totalFrames).roundToInt().coerceIn(startFrame, totalFrames)
    return (startFrame * channels) to (endFrame * channels)
  }
}
