package dev.knoir.toolbox.adb

import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pure-Kotlin implementation of BoringSSL's `spake25519` (SPAKE2 over Ed25519) and Android's
 * `pairing_auth` HKDF-SHA256 + AES-128-GCM cipher used by Android 11+ Wireless Debugging pairing.
 *
 * Wire-compatible with AOSP `packages/modules/adb/pairing_auth/` and BoringSSL
 * `crypto/curve25519/spake25519.c`.
 */
internal object AdbSpake2 {

  // Null-terminated role identities matching AOSP `pairing_auth.cpp` (`sizeof(kClientName) == 16`).
  val CLIENT_NAME: ByteArray = "adb pair client\u0000".toByteArray(StandardCharsets.US_ASCII)
  val SERVER_NAME: ByteArray = "adb pair server\u0000".toByteArray(StandardCharsets.US_ASCII)

  // HKDF info string matching AOSP `aes_128_gcm.cpp` (`sizeof(info) - 1 == 32`, no NUL).
  val AES_128_GCM_HKDF_INFO: ByteArray =
    "adb pairing_auth aes-128-gcm key".toByteArray(StandardCharsets.US_ASCII)

  enum class Role { ALICE, BOB }

  /**
   * Ed25519 prime-field & twisted Edwards curve arithmetic (`-x^2 + y^2 = 1 + d*x^2*y^2 mod p`).
   */
  internal object Ed25519 {
    val P: BigInteger = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19))
    val L: BigInteger = BigInteger.ONE.shiftLeft(252).add(
      BigInteger("27742317777372353535851937790883648493"),
    )
    private val TWO = BigInteger.valueOf(2)
    private val D: BigInteger = BigInteger.valueOf(-121665)
      .multiply(BigInteger.valueOf(121666).modInverse(P))
      .mod(P)
    private val TWO_D: BigInteger = D.shiftLeft(1).mod(P)
    private val SQRT_M1: BigInteger = TWO.modPow(P.subtract(BigInteger.ONE).shiftRight(2), P)
    private val EXP_P_PLUS_3_DIV_8: BigInteger = P.add(BigInteger.valueOf(3)).shiftRight(3)

    /** Extended homogeneous coordinates `(X : Y : Z : T)` with `x = X/Z`, `y = Y/Z`, `x*y = T/Z`. */
    data class Point(
      val x: BigInteger,
      val y: BigInteger,
      val z: BigInteger,
      val t: BigInteger,
    ) {
      fun toAffine(): Pair<BigInteger, BigInteger> {
        val zInv = z.modInverse(P)
        return x.multiply(zInv).mod(P) to y.multiply(zInv).mod(P)
      }

      fun isIdentity(): Boolean {
        val (ax, ay) = toAffine()
        return ax == BigInteger.ZERO && ay == BigInteger.ONE
      }
    }

    val IDENTITY = Point(BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE, BigInteger.ZERO)

    // Standard Ed25519 base point B (y = 4/5 mod p, x positive/even)
    val BASE: Point = run {
      val y = BigInteger.valueOf(4).multiply(BigInteger.valueOf(5).modInverse(P)).mod(P)
      val x = recoverX(y, signBit = 0) ?: error("Failed to compute Ed25519 base point")
      fromAffine(x, y)
    }

    // BoringSSL `spake25519.c` constant points M and N (compressed 32-byte Ed25519 encodings)
    val M: Point = decode(hexToBytes("5ada7e4bf6ddd9adb6626d32131c6b5c51a1e347a3478f53cfcf441b88eed12e"))
      ?: error("Invalid SPAKE2 constant M")

    val N: Point = decode(hexToBytes("10e3df0ae37d8e7a99b5fe74b44672103dbddcbd06af680d71329a11693bc778"))
      ?: error("Invalid SPAKE2 constant N")

    fun fromAffine(x: BigInteger, y: BigInteger): Point {
      val xm = x.mod(P)
      val ym = y.mod(P)
      return Point(xm, ym, BigInteger.ONE, xm.multiply(ym).mod(P))
    }

    fun negate(p: Point): Point =
      Point(P.subtract(p.x).mod(P), p.y, p.z, P.subtract(p.t).mod(P))

    /** Complete unified addition formula for twisted Edwards curve with `a = -1`. */
    fun add(p1: Point, p2: Point): Point {
      val a = p1.y.subtract(p1.x).multiply(p2.y.subtract(p2.x)).mod(P)
      val b = p1.y.add(p1.x).multiply(p2.y.add(p2.x)).mod(P)
      val c = p1.t.multiply(TWO_D).multiply(p2.t).mod(P)
      val d = p1.z.shiftLeft(1).multiply(p2.z).mod(P)
      val e = b.subtract(a).mod(P)
      val f = d.subtract(c).mod(P)
      val g = d.add(c).mod(P)
      val h = b.add(a).mod(P)
      return Point(
        x = e.multiply(f).mod(P),
        y = g.multiply(h).mod(P),
        z = f.multiply(g).mod(P),
        t = e.multiply(h).mod(P),
      )
    }

    fun subtract(p1: Point, p2: Point): Point = add(p1, negate(p2))

    fun doublePoint(p: Point): Point {
      val a = p.x.multiply(p.x).mod(P)
      val b = p.y.multiply(p.y).mod(P)
      val c = p.z.multiply(p.z).shiftLeft(1).mod(P)
      val h = a.add(b).mod(P)
      val xPlusY = p.x.add(p.y)
      val e = h.subtract(xPlusY.multiply(xPlusY)).mod(P)
      val g = a.subtract(b).mod(P)
      val f = c.add(g).mod(P)
      return Point(
        x = e.multiply(f).mod(P),
        y = g.multiply(h).mod(P),
        z = f.multiply(g).mod(P),
        t = e.multiply(h).mod(P),
      )
    }

    /** Computes `scalar * point` where `scalar` is a non-negative [BigInteger]. */
    fun scalarMult(point: Point, scalar: BigInteger): Point {
      var result = IDENTITY
      var addend = point
      val bitLen = scalar.bitLength()
      for (i in 0 until bitLen) {
        if (scalar.testBit(i)) {
          result = add(result, addend)
        }
        addend = doublePoint(addend)
      }
      return result
    }

    /** Encodes a curve point into its 32-byte RFC 8032 compressed representation. */
    fun encode(point: Point): ByteArray {
      val (x, y) = point.toAffine()
      val out = toLittleEndian32(y)
      if (x.testBit(0)) {
        out[31] = (out[31].toInt() or 0x80).toByte()
      }
      return out
    }

    /** Decodes a 32-byte RFC 8032 compressed curve point, returning `null` if invalid. */
    fun decode(bytes: ByteArray): Point? {
      if (bytes.size != 32) return null
      val copy = bytes.copyOf()
      val signBit = (copy[31].toInt() ushr 7) and 1
      copy[31] = (copy[31].toInt() and 0x7F).toByte()
      val y = fromLittleEndianUnsigned(copy)
      if (y >= P) return null
      val x = recoverX(y, signBit) ?: return null
      return fromAffine(x, y)
    }

    private fun recoverX(y: BigInteger, signBit: Int): BigInteger? {
      val y2 = y.multiply(y).mod(P)
      val u = y2.subtract(BigInteger.ONE).mod(P)
      val v = D.multiply(y2).add(BigInteger.ONE).mod(P)
      val x2 = u.multiply(v.modInverse(P)).mod(P)
      if (x2 == BigInteger.ZERO) {
        return if (signBit == 1) null else BigInteger.ZERO
      }
      var x = x2.modPow(EXP_P_PLUS_3_DIV_8, P)
      if (x.multiply(x).mod(P) != x2) {
        x = x.multiply(SQRT_M1).mod(P)
      }
      if (x.multiply(x).mod(P) != x2) return null
      if ((if (x.testBit(0)) 1 else 0) != signBit) {
        x = P.subtract(x)
      }
      return x
    }

    fun fromLittleEndianUnsigned(bytes: ByteArray): BigInteger {
      val be = ByteArray(bytes.size)
      for (i in bytes.indices) {
        be[bytes.size - 1 - i] = bytes[i]
      }
      return BigInteger(1, be)
    }

    fun toLittleEndian32(value: BigInteger): ByteArray {
      val be = value.toByteArray()
      val out = ByteArray(32)
      var idx = 0
      for (i in be.size - 1 downTo 0) {
        if (idx >= 32) break
        out[idx++] = be[i]
      }
      return out
    }

    private fun hexToBytes(hex: String): ByteArray {
      val out = ByteArray(hex.length / 2)
      for (i in out.indices) {
        out[i] = hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
      }
      return out
    }
  }

  /**
   * Stateful SPAKE2 exchange context mirroring BoringSSL's `SPAKE2_CTX`.
   */
  class Context(
    val role: Role,
    val myName: ByteArray = if (role == Role.ALICE) CLIENT_NAME else SERVER_NAME,
    val theirName: ByteArray = if (role == Role.ALICE) SERVER_NAME else CLIENT_NAME,
    private val random: SecureRandom = SecureRandom(),
  ) {
    private var privateScalar: BigInteger? = null
    private var passwordScalar: BigInteger? = null
    private var passwordScalarBytes: ByteArray? = null
    private var myMsg: ByteArray? = null

    /**
     * Generates the 32-byte SPAKE2 public message from [password].
     */
    fun generateMessage(password: ByteArray): ByteArray {
      check(myMsg == null) { "SPAKE2 generateMessage already called" }

      // Hash password with SHA-512 and reduce mod L (matches BoringSSL `x25519_sc_reduce`)
      val hash = MessageDigest.getInstance("SHA-512").digest(password)
      val w = Ed25519.fromLittleEndianUnsigned(hash).mod(Ed25519.L)
      val wBytes = Ed25519.toLittleEndian32(w)

      // Generate ephemeral private scalar clamped as a multiple of cofactor 8
      val privBytes = ByteArray(32).also { random.nextBytes(it) }
      privBytes[0] = (privBytes[0].toInt() and 248).toByte()
      privBytes[31] = ((privBytes[31].toInt() and 63) or 64).toByte()
      val priv = Ed25519.fromLittleEndianUnsigned(privBytes)

      val maskPoint = if (role == Role.ALICE) Ed25519.M else Ed25519.N
      val xB = Ed25519.scalarMult(Ed25519.BASE, priv)
      val wMask = Ed25519.scalarMult(maskPoint, w)
      val msg = Ed25519.encode(Ed25519.add(xB, wMask))

      privateScalar = priv
      passwordScalar = w
      passwordScalarBytes = wBytes
      myMsg = msg
      return msg.copyOf()
    }

    /**
     * Processes the peer's 32-byte SPAKE2 message and returns the 64-byte shared key.
     */
    fun processMessage(theirMsg: ByteArray): ByteArray {
      val priv = checkNotNull(privateScalar) { "generateMessage must be called first" }
      val w = checkNotNull(passwordScalar)
      val wBytes = checkNotNull(passwordScalarBytes)
      val localMsg = checkNotNull(myMsg)

      require(theirMsg.size == 32) { "Invalid SPAKE2 message length: ${theirMsg.size}" }
      val theirPoint = Ed25519.decode(theirMsg)
        ?: throw IllegalArgumentException("Invalid Ed25519 point in SPAKE2 message")

      val theirMask = if (role == Role.ALICE) Ed25519.N else Ed25519.M
      val unblinded = Ed25519.subtract(theirPoint, Ed25519.scalarMult(theirMask, w))
      val sharedPoint = Ed25519.scalarMult(unblinded, priv)
      if (sharedPoint.isIdentity()) {
        throw IllegalStateException("SPAKE2 derived identity shared point")
      }
      val kBytes = Ed25519.encode(sharedPoint)

      val (aliceName, bobName, aliceMsg, bobMsg) = if (role == Role.ALICE) {
        Quad(myName, theirName, localMsg, theirMsg)
      } else {
        Quad(theirName, myName, theirMsg, localMsg)
      }

      val sha512 = MessageDigest.getInstance("SHA-512")
      fun updateWithLengthPrefix(data: ByteArray) {
        val lenBuf = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
          .putLong(data.size.toLong())
          .array()
        sha512.update(lenBuf)
        sha512.update(data)
      }

      updateWithLengthPrefix(aliceName)
      updateWithLengthPrefix(bobName)
      updateWithLengthPrefix(aliceMsg)
      updateWithLengthPrefix(bobMsg)
      updateWithLengthPrefix(kBytes)
      updateWithLengthPrefix(wBytes)
      return sha512.digest()
    }

    private data class Quad(
      val aName: ByteArray,
      val bName: ByteArray,
      val aMsg: ByteArray,
      val bMsg: ByteArray,
    )
  }

  /**
   * HKDF-SHA256 (RFC 5869) single-step derive helper.
   */
  fun hkdfSha256(
    ikm: ByteArray,
    info: ByteArray,
    length: Int,
    salt: ByteArray = ByteArray(32),
  ): ByteArray {
    val prk = hmacSha256(if (salt.isEmpty()) ByteArray(32) else salt, ikm)
    val result = ByteArray(length)
    var prev = ByteArray(0)
    var offset = 0
    var counter = 1
    while (offset < length) {
      val input = ByteArray(prev.size + info.size + 1)
      System.arraycopy(prev, 0, input, 0, prev.size)
      System.arraycopy(info, 0, input, prev.size, info.size)
      input[prev.size + info.size] = counter.toByte()
      prev = hmacSha256(prk, input)
      val toCopy = minOf(prev.size, length - offset)
      System.arraycopy(prev, 0, result, offset, toCopy)
      offset += toCopy
      counter++
    }
    return result
  }

  private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray =
    Mac.getInstance("HmacSHA256").run {
      init(SecretKeySpec(key, "HmacSHA256"))
      doFinal(data)
    }

  /**
   * AES-128-GCM session cipher matching AOSP `adb/pairing_auth/aes_128_gcm.cpp`, using a 16-byte
   * key derived via HKDF-SHA256 and monotonically incrementing 64-bit little-endian nonces.
   */
  class PairingCipher(sharedKey: ByteArray) {
    private val keySpec = SecretKeySpec(
      hkdfSha256(ikm = sharedKey, info = AES_128_GCM_HKDF_INFO, length = 16),
      "AES",
    )
    private var encSeq: Long = 0L
    private var decSeq: Long = 0L

    fun encrypt(plaintext: ByteArray): ByteArray {
      val nonce = buildNonce(encSeq++)
      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(128, nonce))
      return cipher.doFinal(plaintext)
    }

    fun decrypt(ciphertext: ByteArray): ByteArray {
      val nonce = buildNonce(decSeq++)
      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(128, nonce))
      return cipher.doFinal(ciphertext)
    }

    private fun buildNonce(seq: Long): ByteArray {
      val nonce = ByteArray(12)
      ByteBuffer.wrap(nonce).order(ByteOrder.LITTLE_ENDIAN).putLong(seq)
      return nonce
    }
  }
}
