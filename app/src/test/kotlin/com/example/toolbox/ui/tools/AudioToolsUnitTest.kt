package com.example.toolbox.ui.tools

import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioToolsUnitTest {

  @Test
  fun guitarPitchDetector_detectsFlatDropA1_andClampsOutOfBoundsSampleCount() {
    val sampleRate = 22050
    val targetFreq = 53.5 // Slightly flat A1 (55.0 Hz in Drop A)
    val n = 4096
    val samples = ShortArray(n) { i ->
      val t = i.toDouble() / sampleRate
      // Guitar-like fundamental + harmonics
      val signal = 0.70 * sin(2.0 * PI * targetFreq * t) +
        0.22 * sin(2.0 * PI * (targetFreq * 2.0) * t) +
        0.08 * sin(2.0 * PI * (targetFreq * 3.0) * t)
      (signal * 18000.0).toInt().toShort()
    }

    val detected = GuitarPitchDetector.detectFundamentalFrequency(
      samples = samples,
      sampleCount = n,
      sampleRate = sampleRate,
    )
    assertNotNull("Expected flat Drop A1 (53.5 Hz) to be detected instead of rejected at 55 Hz", detected)
    assertEquals(targetFreq, detected!!, 1.0)

    val match = GuitarPitchDetector.matchClosestString(detected, GuitarTuningPreset.DROP_A.strings)
    assertEquals("A1", "${match.stringSpec.noteName}${match.stringSpec.octave}")
    assertTrue(match.centsOffset < 0f)

    // Passing sampleCount > samples.size must clamp safely without ArrayIndexOutOfBoundsException
    val shortBuffer = samples.copyOf(1024)
    val clamped = GuitarPitchDetector.detectFundamentalFrequency(
      samples = shortBuffer,
      sampleCount = 8192,
      sampleRate = sampleRate,
    )
    assertNotNull(clamped)

    // Empty string list must not throw IndexOutOfBoundsException
    val emptyMatch = GuitarPitchDetector.matchClosestString(440.0, emptyList())
    assertEquals(440.0, emptyMatch.detectedFrequencyHz, 1e-6)
  }

  @Test
  fun metronomeSynthesizer_cachesByMinBufferSize_andPendulumAlternatesInOddMeters() {
    val small = MetronomeClickSynthesizer.resolveOrSynthesizeClickPcm(
      frequencyHz = 1080.0,
      minBufferBytes = 0,
    )
    val large = MetronomeClickSynthesizer.resolveOrSynthesizeClickPcm(
      frequencyHz = 1080.0,
      minBufferBytes = 16_384,
    )
    assertTrue(small.size < large.size)
    assertTrue("Expected large minBufferBytes request to return >= 8192 samples", large.size >= 8192)

    // Across 5 consecutive quarter-note beats (e.g. in 3/4 time: 0,1,2,0,1), swing sign must strictly alternate
    val swings = (1L..5L).map { step -> computePendulumTargetDegrees(isPlaying = true, swingStep = step) }
    for (i in 1 until swings.size) {
      assertTrue("Pendulum must swing to opposite side on every beat", swings[i] == -swings[i - 1])
    }
    assertEquals(0f, computePendulumTargetDegrees(isPlaying = false, swingStep = 3L), 0f)
  }

  @Test
  fun decibelMeterMath_handlesNaNAndInfinityInputsSafely() {
    assertEquals(0f, DecibelMeterMath.rmsToDecibels(Double.NaN, 0f), 0f)
    assertEquals(0f, DecibelMeterMath.rmsToDecibels(Double.POSITIVE_INFINITY, 0f), 0f)
    val finiteWithNanOffset = DecibelMeterMath.rmsToDecibels(0.1, Float.NaN)
    assertTrue(finiteWithNanOffset.isFinite())
    assertTrue(finiteWithNanOffset in 0f..120f)

    assertEquals(0f, DecibelMeterMath.smoothDecibels(Float.NaN, Float.NaN), 0f)
    val smoothedFromZero = DecibelMeterMath.smoothDecibels(
      previousDb = 0f,
      targetDb = 60f,
      alpha = 0.25f,
      hasPreviousReading = true,
    )
    assertEquals(15f, smoothedFromZero, 0.01f)
    assertEquals("0.0 dB", DecibelMeterMath.formatDb(Float.NaN))
    assertEquals("+0.0 dB", DecibelMeterMath.formatCalibrationOffset(Float.NaN))
  }
}
