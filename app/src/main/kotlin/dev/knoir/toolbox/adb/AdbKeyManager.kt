package dev.knoir.toolbox.adb

import android.content.Context
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.math.BigInteger
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Principal
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPrivateCrtKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPublicKeySpec
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509ExtendedKeyManager
import javax.net.ssl.X509TrustManager

/**
 * Manages Toolbox's persistent RSA-2048 ADB identity keypair, Android's 524-byte ADB public key
 * encoding, legacy `AUTH` token signing, and self-signed X.509v3 client certificates for TLS 1.3
 * mutual authentication with `adbd` — in pure Kotlin with zero third-party crypto dependencies.
 */
internal class AdbKeyManager(
  private val keyDirectory: File,
  private val keyLabel: String = DEFAULT_KEY_LABEL,
) {
  companion object {
    const val DEFAULT_KEY_LABEL = "toolbox@android"
    private const val PRIVATE_KEY_FILE = "adbkey.pk8"
    private const val PUBLIC_KEY_FILE = "adbkey.pub"
    private const val RSA_KEY_SIZE_BITS = 2048
    private const val ANDROID_PUBKEY_MODULUS_WORDS = RSA_KEY_SIZE_BITS / 32 // 64
    private const val ANDROID_PUBKEY_STRUCT_BYTES = 4 + 4 + 256 + 256 + 4 // 524

    // DER-encoded ASN.1 DigestInfo prefix for SHA-1 (RFC 8017 Section 9.2)
    private val SHA1_DIGEST_INFO_PREFIX = byteArrayOf(
      0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e,
      0x03, 0x02, 0x1a, 0x05, 0x00, 0x04, 0x14,
    )

    fun defaultKeyDirectory(context: Context?): File {
      val base = context?.filesDir ?: File(System.getProperty("java.io.tmpdir") ?: "/tmp")
      return File(base, "adb_home/.android").apply { mkdirs() }
    }

    /**
     * Encodes an RSA-2048 public key into Android's `adbkey.pub` wire format:
     * `Base64(524-byte RSAPublicKey struct) + " <label>\0"`.
     */
    fun encodeAdbPublicKey(
      publicKey: RSAPublicKey,
      label: String = DEFAULT_KEY_LABEL,
      includeNullTerminator: Boolean = true,
    ): ByteArray {
      val structBytes = encodeAndroidRsaPublicKeyStruct(publicKey)
      val base64 = Base64.getEncoder().encodeToString(structBytes)
      val text = if (includeNullTerminator) "$base64 $label\u0000" else "$base64 $label"
      return text.toByteArray(StandardCharsets.US_ASCII)
    }

    /**
     * Builds Android's 524-byte little-endian `RSAPublicKey` binary struct:
     * - `uint32 len` (64 words)
     * - `uint32 n0inv` (`-N^-1 mod 2^32`)
     * - `uint32 n[64]` (modulus N, little-endian)
     * - `uint32 rr[64]` (`R^2 mod N` where `R = 2^2048`, little-endian)
     * - `uint32 exponent` (65537)
     */
    internal fun encodeAndroidRsaPublicKeyStruct(publicKey: RSAPublicKey): ByteArray {
      val modulus = publicKey.modulus
      val r32 = BigInteger.ONE.shiftLeft(32)
      val n0 = modulus.remainder(r32)
      val n0inv = r32.subtract(n0.modInverse(r32)).remainder(r32).toInt()

      val r = BigInteger.ONE.shiftLeft(RSA_KEY_SIZE_BITS)
      val rr = r.multiply(r).mod(modulus)

      val buf = ByteBuffer.allocate(ANDROID_PUBKEY_STRUCT_BYTES).order(ByteOrder.LITTLE_ENDIAN)
      buf.putInt(ANDROID_PUBKEY_MODULUS_WORDS)
      buf.putInt(n0inv)
      writeLittleEndianWords(buf, modulus, ANDROID_PUBKEY_MODULUS_WORDS)
      writeLittleEndianWords(buf, rr, ANDROID_PUBKEY_MODULUS_WORDS)
      buf.putInt(publicKey.publicExponent.toInt())
      return buf.array()
    }

    private fun writeLittleEndianWords(buf: ByteBuffer, value: BigInteger, wordCount: Int) {
      val mask = BigInteger.ONE.shiftLeft(32).subtract(BigInteger.ONE)
      var current = value
      repeat(wordCount) {
        buf.putInt(current.and(mask).toInt())
        current = current.shiftRight(32)
      }
    }

    /**
     * Generates a minimal self-signed X.509v3 certificate in DER format for TLS 1.3 mTLS
     * handshakes with `adbd`, using only standard JDK/Android `Signature` and `CertificateFactory`.
     */
    internal fun buildSelfSignedX509Certificate(
      keyPair: KeyPair,
      commonName: String = "toolbox",
    ): X509Certificate {
      val now = Date(System.currentTimeMillis() - 86_400_000L) // -1 day for clock skew tolerance
      val expiry = Date(now.time + 10L * 365L * 86_400_000L) // +10 years

      // OID 1.2.840.113549.1.1.11 (sha256WithRSAEncryption) + NULL
      val sha256WithRsaAlgId = derSequence(
        derOid(intArrayOf(1, 2, 840, 113549, 1, 1, 11)),
        derNull(),
      )

      // Distinguished Name: CN=<commonName> (OID 2.5.4.3)
      val dn = derSequence(
        derSet(
          derSequence(
            derOid(intArrayOf(2, 5, 4, 3)),
            derUtf8String(commonName),
          ),
        ),
      )

      val serialBytes = ByteArray(8).apply {
        SecureRandom().nextBytes(this)
        this[0] = (this[0].toInt() and 0x7F).toByte()
        if (this.all { it == 0.toByte() }) this[7] = 1
      }

      val validity = derSequence(
        derTime(now),
        derTime(expiry),
      )

      // TBSCertificate
      val tbsCertificate = derSequence(
        derExplicitTag(0, derInteger(BigInteger.valueOf(2))), // v3
        derInteger(BigInteger(1, serialBytes)),
        sha256WithRsaAlgId,
        dn, // issuer
        validity,
        dn, // subject
        keyPair.public.encoded, // SubjectPublicKeyInfo (already DER-encoded)
      )

      val signatureBytes = Signature.getInstance("SHA256withRSA").run {
        initSign(keyPair.private)
        update(tbsCertificate)
        sign()
      }

      val certDer = derSequence(
        tbsCertificate,
        sha256WithRsaAlgId,
        derBitString(signatureBytes),
      )

      val factory = CertificateFactory.getInstance("X.509")
      return factory.generateCertificate(ByteArrayInputStream(certDer)) as X509Certificate
    }

    // --- Minimal DER/ASN.1 primitives ---

    private fun derTag(tag: Int, content: ByteArray): ByteArray {
      val out = ByteArrayOutputStream(content.size + 6)
      out.write(tag)
      val len = content.size
      when {
        len < 0x80 -> out.write(len)
        len <= 0xFF -> {
          out.write(0x81)
          out.write(len)
        }
        len <= 0xFFFF -> {
          out.write(0x82)
          out.write((len ushr 8) and 0xFF)
          out.write(len and 0xFF)
        }
        else -> {
          out.write(0x83)
          out.write((len ushr 16) and 0xFF)
          out.write((len ushr 8) and 0xFF)
          out.write(len and 0xFF)
        }
      }
      out.write(content)
      return out.toByteArray()
    }

    private fun derSequence(vararg items: ByteArray): ByteArray {
      val out = ByteArrayOutputStream()
      items.forEach { out.write(it) }
      return derTag(0x30, out.toByteArray())
    }

    private fun derSet(vararg items: ByteArray): ByteArray {
      val out = ByteArrayOutputStream()
      items.forEach { out.write(it) }
      return derTag(0x31, out.toByteArray())
    }

    private fun derExplicitTag(tagNumber: Int, content: ByteArray): ByteArray =
      derTag(0xA0 or tagNumber, content)

    private fun derInteger(value: BigInteger): ByteArray =
      derTag(0x02, value.toByteArray())

    private fun derNull(): ByteArray = byteArrayOf(0x05, 0x00)

    private fun derUtf8String(value: String): ByteArray =
      derTag(0x0C, value.toByteArray(StandardCharsets.UTF_8))

    private fun derBitString(bytes: ByteArray): ByteArray {
      val content = ByteArray(bytes.size + 1)
      content[0] = 0x00 // 0 unused bits
      System.arraycopy(bytes, 0, content, 1, bytes.size)
      return derTag(0x03, content)
    }

    private fun derOid(components: IntArray): ByteArray {
      val out = ByteArrayOutputStream()
      out.write(components[0] * 40 + components[1])
      for (i in 2 until components.size) {
        var v = components[i]
        val stack = IntArray(5)
        var count = 0
        stack[count++] = v and 0x7F
        v = v ushr 7
        while (v > 0) {
          stack[count++] = (v and 0x7F) or 0x80
          v = v ushr 7
        }
        for (j in count - 1 downTo 0) {
          out.write(stack[j])
        }
      }
      return derTag(0x06, out.toByteArray())
    }

    private fun derTime(date: Date): ByteArray {
      val year = SimpleDateFormat("yyyy", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
      }.format(date).toInt()
      return if (year in 1950..2049) {
        val fmt = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
          timeZone = TimeZone.getTimeZone("UTC")
        }
        derTag(0x17, fmt.format(date).toByteArray(StandardCharsets.US_ASCII)) // UTCTime
      } else {
        val fmt = SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US).apply {
          timeZone = TimeZone.getTimeZone("UTC")
        }
        derTag(0x18, fmt.format(date).toByteArray(StandardCharsets.US_ASCII)) // GeneralizedTime
      }
    }
  }

  @Volatile
  private var cachedKeyPair: KeyPair? = null

  @Volatile
  private var cachedCertificate: X509Certificate? = null

  @Synchronized
  fun getOrCreateKeyPair(): KeyPair {
    cachedKeyPair?.let { return it }
    keyDirectory.mkdirs()
    val privFile = File(keyDirectory, PRIVATE_KEY_FILE)
    if (privFile.exists() && privFile.isFile) {
      val loaded = runCatching { loadKeyPair(privFile) }.getOrNull()
      if (loaded != null) {
        cachedKeyPair = loaded
        return loaded
      }
    }
    val generator = KeyPairGenerator.getInstance("RSA")
    generator.initialize(RSA_KEY_SIZE_BITS, SecureRandom())
    val pair = generator.generateKeyPair()
    runCatching {
      privFile.writeBytes(pair.private.encoded)
      File(keyDirectory, PUBLIC_KEY_FILE).writeBytes(
        encodeAdbPublicKey(pair.public as RSAPublicKey, keyLabel, includeNullTerminator = false),
      )
    }
    cachedKeyPair = pair
    return pair
  }

  private fun loadKeyPair(privateKeyFile: File): KeyPair {
    val pkcs8Bytes = privateKeyFile.readBytes()
    val kf = KeyFactory.getInstance("RSA")
    val privateKey = kf.generatePrivate(PKCS8EncodedKeySpec(pkcs8Bytes)) as RSAPrivateCrtKey
    val publicKey = kf.generatePublic(RSAPublicKeySpec(privateKey.modulus, privateKey.publicExponent))
    return KeyPair(publicKey, privateKey)
  }

  @Synchronized
  fun getOrCreateCertificate(): X509Certificate {
    cachedCertificate?.let { return it }
    val cert = buildSelfSignedX509Certificate(getOrCreateKeyPair())
    cachedCertificate = cert
    return cert
  }

  fun getAdbPublicKeyBytes(includeNullTerminator: Boolean = true): ByteArray {
    val pub = getOrCreateKeyPair().public as RSAPublicKey
    return encodeAdbPublicKey(pub, keyLabel, includeNullTerminator)
  }

  /**
   * Signs a 20-byte ADB `AUTH` token with RSA PKCS#1 v1.5 + SHA-1 DigestInfo prefix.
   */
  fun signAuthToken(token: ByteArray): ByteArray {
    val digestInfo = ByteArray(SHA1_DIGEST_INFO_PREFIX.size + token.size)
    System.arraycopy(SHA1_DIGEST_INFO_PREFIX, 0, digestInfo, 0, SHA1_DIGEST_INFO_PREFIX.size)
    System.arraycopy(token, 0, digestInfo, SHA1_DIGEST_INFO_PREFIX.size, token.size)

    return Signature.getInstance("NONEwithRSA").run {
      initSign(getOrCreateKeyPair().private)
      update(digestInfo)
      sign()
    }
  }

  /**
   * Creates a TLS 1.3 [SSLContext] configured with Toolbox's client RSA certificate and a
   * trust-all [X509TrustManager] (required for `adbd`'s self-signed daemon certificate).
   */
  fun createTlsContext(): SSLContext {
    val keyPair = getOrCreateKeyPair()
    val cert = getOrCreateCertificate()
    val keyManager = object : X509ExtendedKeyManager() {
      private val alias = "toolbox-adb"
      override fun getClientAliases(keyType: String?, issuers: Array<out Principal>?): Array<String> =
        arrayOf(alias)

      override fun chooseClientAlias(
        keyType: Array<out String>?,
        issuers: Array<out Principal>?,
        socket: Socket?,
      ): String = alias

      override fun getServerAliases(keyType: String?, issuers: Array<out Principal>?): Array<String> =
        arrayOf(alias)
      override fun chooseServerAlias(
        keyType: String?,
        issuers: Array<out Principal>?,
        socket: Socket?,
      ): String = alias

      override fun getCertificateChain(alias: String?): Array<X509Certificate> = arrayOf(cert)
      override fun getPrivateKey(alias: String?): PrivateKey = keyPair.private
    }

    val trustAllManager = object : X509TrustManager {
      override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
      override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
      override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }

    return SSLContext.getInstance("TLSv1.3").apply {
      init(arrayOf(keyManager), arrayOf<TrustManager>(trustAllManager), SecureRandom())
    }
  }
}
