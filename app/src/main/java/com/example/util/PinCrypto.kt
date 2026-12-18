package com.example.util

import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinCrypto {
  private const val ITERATIONS = 150_000
  private const val KEY_LENGTH_BITS = 256

  data class PinSecret(val saltHex: String, val hashHex: String)

  fun createPin(pin: String): PinSecret {
    val salt = ByteArray(16)
    SecureRandom().nextBytes(salt)
    val saltHex = salt.toHex()
    val hashHex = deriveKey(pin, saltHex)
    return PinSecret(saltHex = saltHex, hashHex = hashHex)
  }

  fun verifyPin(pin: String, saltHex: String, expectedHashHex: String): Boolean {
    if (saltHex.isEmpty() || expectedHashHex.isEmpty()) return true
    val actual = deriveKey(pin, saltHex)
    return constantTimeEquals(actual, expectedHashHex)
  }

  private fun deriveKey(pin: String, saltHex: String): String {
    val spec = PBEKeySpec(
      pin.toCharArray(),
      saltHex.toByteArray(Charsets.UTF_8),
      ITERATIONS,
      KEY_LENGTH_BITS,
    )
    val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    return factory.generateSecret(spec).encoded.toHex()
  }

  private fun ByteArray.toHex(): String =
    joinToString("") { "%02x".format(it) }

  private fun constantTimeEquals(a: String, b: String): Boolean {
    if (a.length != b.length) return false
    var diff = 0
    for (i in a.indices) {
      diff = diff or (a[i].code xor b[i].code)
    }
    return diff == 0
  }
}
