package com.example.util

import android.os.Build
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordUtils {
    private const val ITERATIONS = 120_000
    private const val SALT_BYTES = 16
    private const val KEY_LENGTH_BITS = 256

    private val USERNAME_REGEX = Regex("^[a-z0-9_.]{3,30}$")
    private val EMAIL_REGEX = Regex("^[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}$")

    fun normalizeUsername(raw: String): String =
        raw.trim().removePrefix("@").lowercase(Locale.US)

    fun isValidUsername(username: String): Boolean =
        USERNAME_REGEX.matches(username)

    fun isValidEmail(email: String): Boolean =
        EMAIL_REGEX.matches(email.trim())

    fun hashPassword(password: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val useSha256 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
        val algLabel = if (useSha256) "pbkdf2_sha256" else "pbkdf2_sha1"
        val jcaAlg = if (useSha256) "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"

        val derived = deriveKey(
            password = password,
            salt = salt,
            iterations = ITERATIONS,
            keyLengthBits = KEY_LENGTH_BITS,
            jcaAlg = jcaAlg
        )
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "$algLabel$$ITERATIONS$$saltB64$$hashB64"
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        return MessageDigest.isEqual(
            a.toByteArray(Charsets.UTF_8),
            b.toByteArray(Charsets.UTF_8)
        )
    }

    fun verifyPassword(password: String, storedHash: String): Boolean {
        val parts = storedHash.split("$")
        if (parts.size != 4) return false

        val jcaAlg = when (parts[0]) {
            "pbkdf2_sha256" -> "PBKDF2WithHmacSHA256"
            "pbkdf2_sha1" -> "PBKDF2WithHmacSHA1"
            else -> return false
        }
        val iterations = parts[1].toIntOrNull()?.takeIf { it in 10_000..500_000 } ?: return false

        return try {
            val salt = Base64.decode(parts[2], Base64.DEFAULT)
            val expected = Base64.decode(parts[3], Base64.DEFAULT)
            if (salt.isEmpty() || expected.isEmpty()) return false
            val computed = deriveKey(
                password = password,
                salt = salt,
                iterations = iterations,
                keyLengthBits = expected.size * 8,
                jcaAlg = jcaAlg
            )
            MessageDigest.isEqual(computed, expected)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(
        password: String,
        salt: ByteArray,
        iterations: Int,
        keyLengthBits: Int,
        jcaAlg: String
    ): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, keyLengthBits)
        return try {
            SecretKeyFactory.getInstance(jcaAlg).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
