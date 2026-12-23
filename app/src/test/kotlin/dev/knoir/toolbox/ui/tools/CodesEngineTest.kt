package dev.knoir.toolbox.ui.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CodesEngineTest {

  @Test
  fun buildWifiQrPayload_escapesDelimitersAndHandlesSecurityModes() {
    val wpa = CodesEngine.buildWifiQrPayload(
      ssid = "Cafe;Guest:5G",
      password = "p\\ss,1\"2",
      security = QrWifiSecurity.WPA,
      hidden = true,
    )
    assertEquals("""WIFI:T:WPA;S:Cafe\;Guest\:5G;P:p\\ss\,1\"2;H:true;;""", wpa)

    val open = CodesEngine.buildWifiQrPayload(
      ssid = "Lobby",
      password = "ignored",
      security = QrWifiSecurity.NONE,
      hidden = false,
    )
    assertEquals("WIFI:T:nopass;S:Lobby;P:;;", open)
    assertEquals("", CodesEngine.buildWifiQrPayload(ssid = "   ", password = "abc"))
  }

  @Test
  fun buildContactPhoneSmsPayloads_produceValidStandardStrings() {
    val vcard = CodesEngine.buildContactQrPayload(
      fullName = "Ada Lovelace",
      phone = "+15550101",
      email = "ada@example.com",
      organization = "Analytical",
    )
    assertTrue(vcard.startsWith("BEGIN:VCARD"))
    assertTrue(vcard.contains("FN:Ada Lovelace"))
    assertTrue(vcard.contains("ORG:Analytical"))
    assertTrue(vcard.contains("TEL:+15550101"))
    assertTrue(vcard.contains("EMAIL:ada@example.com"))
    assertTrue(vcard.endsWith("END:VCARD"))

    assertEquals("tel:+15550101", CodesEngine.buildPhoneQrPayload(" +15550101 "))
    assertEquals("SMSTO:+15550101:Hello", CodesEngine.buildSmsQrPayload("+15550101", "Hello"))
    assertEquals("SMSTO:+15550101", CodesEngine.buildSmsQrPayload("+15550101", ""))
  }

  @Test
  fun serializeAndFilterSavedCodes_roundTripsAndSortsFavoritesFirst() {
    val items = listOf(
      SavedCodeItem(
        id = "1",
        label = "Home Wi-Fi",
        content = "WIFI:T:WPA;S:Home;P:secret;;",
        format = CameraBarcodeFormat.QR_CODE,
        createdAtMs = 100L,
        isFavorite = false,
      ),
      SavedCodeItem(
        id = "2",
        label = "Library Card",
        content = "9780201379624",
        format = CameraBarcodeFormat.EAN_13,
        createdAtMs = 50L,
        isFavorite = true,
      ),
    )

    val json = CodesEngine.serializeSavedCodes(items)
    val restored = CodesEngine.deserializeSavedCodes(json)
    assertEquals(2, restored.size)
    assertEquals("Home Wi-Fi", restored[0].label)
    assertEquals(CameraBarcodeFormat.EAN_13, restored[1].format)
    assertTrue(restored[1].isFavorite)

    val allSorted = CodesEngine.filterSavedCodes(restored, SavedCodesFilter.ALL)
    assertEquals("2", allSorted.first().id)

    val oneDOnly = CodesEngine.filterSavedCodes(restored, SavedCodesFilter.ONE_D)
    assertEquals(1, oneDOnly.size)
    assertEquals("2", oneDOnly.first().id)

    val queryMatch = CodesEngine.filterSavedCodes(restored, SavedCodesFilter.ALL, query = "wi-fi")
    assertEquals(1, queryMatch.size)
    assertEquals("1", queryMatch.first().id)
  }

  @Test
  fun ambientYuvLumaDecoder_decodesQrCodeFromExtractedLumaPlane() {
    val w = 320
    val h = 320
    val argb = CameraEngine.renderCodeToArgbPixels(
      content = "https://toolbox.example.com/codes",
      format = CameraBarcodeFormat.QR_CODE,
      width = w,
      height = h,
    )
    assertNotNull(argb)
    val yBytes = ByteArray(w * h) { i ->
      val px = argb!![i]
      val r = (px shr 16) and 0xFF
      val g = (px shr 8) and 0xFF
      val b = px and 0xFF
      ((r * 77 + g * 150 + b * 29) shr 8).toByte()
    }
    val frame = CameraEngine.extractUprightLumaFrame(
      yBytes = yBytes,
      width = w,
      height = h,
      yRowStride = w,
      sensorOrientationDegrees = 90,
      lensFacing = CameraLensFacing.BACK,
    )
    assertNotNull(frame)
    val reader = CameraEngine.createAmbientBarcodeReader(CameraScanFilter.ALL)
    val decoded = CameraEngine.decodeCodeFromYuvLumaAmbient(frame!!, reader = reader)
    assertNotNull(decoded)
    assertEquals("https://toolbox.example.com/codes", decoded!!.rawValue)
    assertEquals(CameraBarcodeFormat.QR_CODE, decoded.format)
  }
}
