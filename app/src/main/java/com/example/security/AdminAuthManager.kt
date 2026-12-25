package com.example.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Local Admin authentication helper (no backend server configured in this build).
 *
 * Security notes:
 * - Zero hardcoded passwords, master keys, or secret backdoors.
 * - First-run owner claim creates a salted PBKDF2WithHmacSHA256 hash (120,000 iterations).
 * - Verification uses constant-time byte comparison (`MessageDigest.isEqual`).
 * - Because this runs locally without a remote authority server, it protects the on-device
 *   admin UI and configuration from casual users, NOT from someone with rooted device access.
 */
object AdminAuthManager {
    private const val SALT_LEN = 32
    private const val KEY_BITS = 256
    private const val DEFAULT_ITERS = 120_000
    const val SESSION_TIMEOUT_MS = 15L * 60L * 1000L // 15 minutes
    const val MAX_FREE_ATTEMPTS = 5

    private val random = SecureRandom()

    fun hashPassword(password: String, iterations: Int = DEFAULT_ITERS): String {
        require(password.length >= 8) { "Admin password must be at least 8 characters" }
        val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
        val derived = derive(password, salt, iterations)
        return "pbkdf2:$iterations:${bytesToHex(salt)}:${bytesToHex(derived)}"
    }

    fun verifyPassword(password: String, storedHash: String): Boolean {
        if (password.isEmpty() || storedHash.isBlank()) return false
        return try {
            val parts = storedHash.split(":")
            if (parts.size != 4 || parts[0] != "pbkdf2") return false
            val iters = parts[1].toIntOrNull() ?: return false
            val salt = hexToBytes(parts[2])
            val expected = hexToBytes(parts[3])
            val actual = derive(password, salt, iters)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    fun computeLockoutSeconds(failedAttempts: Int): Long {
        if (failedAttempts < MAX_FREE_ATTEMPTS) return 0L
        val shift = (failedAttempts - MAX_FREE_ATTEMPTS).coerceAtMost(5)
        return 30L * (1L shl shift)
    }

    private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val chars = password.toCharArray()
        return try {
            val spec = PBEKeySpec(chars, salt, iterations, KEY_BITS)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val bytes = factory.generateSecret(spec).encoded
            spec.clearPassword()
            bytes
        } finally {
            chars.fill('\u0000')
        }
    }

    private fun bytesToHex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    private fun hexToBytes(hex: String): ByteArray {
        require(hex.length % 2 == 0)
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
