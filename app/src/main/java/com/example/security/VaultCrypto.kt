package com.example.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Genuine two-tier envelope encryption engine for MR Calculator File Vault.
 *
 * - Each vault has a random 256-bit Data Encryption Key (DEK).
 * - Every imported file is encrypted with AES-256-GCM using a fresh 12-byte random IV.
 * - The DEK is never stored in plaintext:
 *   1. Wrapped with a key derived from the user's password/PIN via PBKDF2WithHmacSHA256 (120k iters, 32-byte salt).
 *   2. Wrapped with a key derived from a generated 24-character Recovery Code via PBKDF2WithHmacSHA256.
 *   3. Optionally wrapped with a key derived from a Security Question answer.
 * - Password changes and genuine password recovery re-wrap the SAME DEK under the new password,
 *   preserving every encrypted file without bypassing encryption.
 * - On Android, wrapped DEK envelopes can additionally be sealed with an Android Keystore master key.
 */
object VaultCrypto {

    private const val AES_GCM = "AES/GCM/NoPadding"
    private const val GCM_IV_LEN = 12
    private const val GCM_TAG_BITS = 128
    private const val KEY_LEN_BYTES = 32 // 256-bit
    private const val SALT_LEN_BYTES = 32
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEYSTORE_ALIAS = "mr_calc_vault_master_key_v1"
    private const val RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // avoids 0/O/1/I ambiguity
    private const val STREAM_BUFFER_SIZE = 64 * 1024

    private val secureRandom = SecureRandom()

    fun generateDek(): ByteArray {
        val dek = ByteArray(KEY_LEN_BYTES)
        secureRandom.nextBytes(dek)
        return dek
    }

    /** Generates a 24-character recovery code formatted as XXXX-XXXX-XXXX-XXXX-XXXX-XXXX. */
    fun generateRecoveryCode(): String {
        val sb = StringBuilder(29)
        for (i in 0 until 24) {
            if (i > 0 && i % 4 == 0) sb.append('-')
            sb.append(RECOVERY_ALPHABET[secureRandom.nextInt(RECOVERY_ALPHABET.length)])
        }
        return sb.toString()
    }

    fun normalizeRecoveryInput(input: String): String =
        input.uppercase().replace("-", "").replace(" ", "").trim()

    fun normalizeSecurityAnswer(answer: String): String =
        answer.lowercase().trim().replace(Regex("\\s+"), " ")

    /** Derives a 256-bit AES key from a secret char sequence and salt using PBKDF2WithHmacSHA256. */
    fun deriveKey(secret: String, salt: ByteArray, iterations: Int = PBKDF2_ITERATIONS): SecretKey {
        val chars = secret.toCharArray()
        return try {
            val spec = PBEKeySpec(chars, salt, iterations, KEY_LEN_BYTES * 8)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val bytes = factory.generateSecret(spec).encoded
            spec.clearPassword()
            SecretKeySpec(bytes, "AES")
        } finally {
            chars.fill('\u0000')
        }
    }

    /**
     * Wraps (encrypts) the raw DEK with a key derived from [secret].
     * Format (Base64 NO_WRAP): "v1:<iters>:<saltB64>:<ivB64>:<ciphertextB64>"
     */
    fun wrapDekWithSecret(
        dek: ByteArray,
        secret: String,
        iterations: Int = PBKDF2_ITERATIONS
    ): String {
        require(secret.isNotEmpty()) { "Secret cannot be empty" }
        val salt = ByteArray(SALT_LEN_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(GCM_IV_LEN).also { secureRandom.nextBytes(it) }
        val kek = deriveKey(secret, salt, iterations)
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, kek, GCMParameterSpec(GCM_TAG_BITS, iv))
        val wrapped = cipher.doFinal(dek)
        return listOf(
            "v1",
            iterations.toString(),
            encodeB64(salt),
            encodeB64(iv),
            encodeB64(wrapped)
        ).joinToString(":")
    }

    /**
     * Unwraps the raw DEK using [secret]. Returns null if the password/code is incorrect
     * or if the envelope is tampered with (GCM tag verification fails).
     */
    fun unwrapDekWithSecret(envelope: String, secret: String): ByteArray? {
        if (envelope.isBlank() || secret.isEmpty()) return null
        return try {
            val parts = envelope.split(":")
            if (parts.size != 5 || parts[0] != "v1") return null
            val iterations = parts[1].toIntOrNull() ?: return null
            val salt = decodeB64(parts[2])
            val iv = decodeB64(parts[3])
            val wrapped = decodeB64(parts[4])
            val kek = deriveKey(secret, salt, iterations)
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.DECRYPT_MODE, kek, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(wrapped)
        } catch (_: Exception) {
            null
        }
    }

    /** Seals a string using an AndroidKeyStore AES-256-GCM key when available. */
    fun sealWithKeystoreIfAvailable(plainText: String): String {
        if (plainText.isBlank()) return ""
        return try {
            val key = getOrCreateKeystoreKey() ?: return plainText
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val ct = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            "ks1:${encodeB64(iv)}:${encodeB64(ct)}"
        } catch (_: Exception) {
            plainText
        }
    }

    /** Unseals a string previously sealed with AndroidKeyStore. Passes through unsealed v1 envelopes safely. */
    fun unsealWithKeystoreIfNeeded(value: String): String {
        if (!value.startsWith("ks1:")) return value
        return try {
            val parts = value.split(":")
            if (parts.size != 3) return ""
            val key = getOrCreateKeystoreKey() ?: return ""
            val iv = decodeB64(parts[1])
            val ct = decodeB64(parts[2])
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    private fun getOrCreateKeystoreKey(): SecretKey? {
        return try {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val existing = ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey
            if (existing != null) return existing
            val spec = KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
                .apply { init(spec) }
                .generateKey()
        } catch (_: Exception) {
            null
        }
    }

    /** Encrypts raw bytes with AES-256-GCM; returns [12-byte IV || ciphertext+tag]. */
    fun encryptBytes(plain: ByteArray, dek: ByteArray): ByteArray {
        val iv = ByteArray(GCM_IV_LEN).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(dek, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val ct = cipher.doFinal(plain)
        return iv + ct
    }

    /** Decrypts [12-byte IV || ciphertext+tag] with AES-256-GCM. Throws on tamper/wrong key. */
    fun decryptBytes(payload: ByteArray, dek: ByteArray): ByteArray {
        require(payload.size > GCM_IV_LEN) { "Encrypted data is corrupted or truncated" }
        val iv = payload.copyOfRange(0, GCM_IV_LEN)
        val ct = payload.copyOfRange(GCM_IV_LEN, payload.size)
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(dek, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ct)
    }

    /**
     * Stream-encrypts [input] into [output] using AES-256-GCM with a random 12-byte IV prepended.
     * Returns SHA-256 hex digest of the plaintext and total plaintext byte count.
     */
    fun encryptStream(input: InputStream, output: OutputStream, dek: ByteArray): Pair<String, Long> {
        val iv = ByteArray(GCM_IV_LEN).also { secureRandom.nextBytes(it) }
        output.write(iv)
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(dek, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(STREAM_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buf)
            if (read == -1) break
            total += read
            md.update(buf, 0, read)
            val encrypted = cipher.update(buf, 0, read)
            if (encrypted != null && encrypted.isNotEmpty()) {
                output.write(encrypted)
            }
        }
        val finalBlock = cipher.doFinal()
        if (finalBlock != null && finalBlock.isNotEmpty()) {
            output.write(finalBlock)
        }
        output.flush()
        return bytesToHex(md.digest()) to total
    }

    /**
     * Verifies an encrypted file by streaming through AES-GCM decryption and checking the plaintext SHA-256.
     * Never writes decrypted plaintext to disk.
     */
    fun verifyEncryptedFile(encryptedFile: File, dek: ByteArray, expectedSha256: String): Boolean {
        if (!encryptedFile.exists() || encryptedFile.length() <= GCM_IV_LEN) return false
        return try {
            encryptedFile.inputStream().use { input ->
                val iv = ByteArray(GCM_IV_LEN)
                if (input.read(iv) != GCM_IV_LEN) return false
                val cipher = Cipher.getInstance(AES_GCM)
                cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(dek, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
                val md = MessageDigest.getInstance("SHA-256")
                val buf = ByteArray(STREAM_BUFFER_SIZE)
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    val dec = cipher.update(buf, 0, read)
                    if (dec != null && dec.isNotEmpty()) md.update(dec)
                }
                val finalDec = cipher.doFinal()
                if (finalDec != null && finalDec.isNotEmpty()) md.update(finalDec)
                bytesToHex(md.digest()).equals(expectedSha256, ignoreCase = true)
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Stream-decrypts [input] into [output]. GCM auth tag is verified on [Cipher.doFinal].
     */
    fun decryptStream(input: InputStream, output: OutputStream, dek: ByteArray) {
        val iv = ByteArray(GCM_IV_LEN)
        val ivRead = input.read(iv)
        require(ivRead == GCM_IV_LEN) { "Encrypted file header is corrupted" }
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(dek, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val buf = ByteArray(STREAM_BUFFER_SIZE)
        while (true) {
            val read = input.read(buf)
            if (read == -1) break
            val dec = cipher.update(buf, 0, read)
            if (dec != null && dec.isNotEmpty()) output.write(dec)
        }
        val finalDec = cipher.doFinal()
        if (finalDec != null && finalDec.isNotEmpty()) output.write(finalDec)
        output.flush()
    }

    /** Overwrites file with zeroes (up to 4 MB cap for speed) and deletes it. */
    fun secureWipe(file: File) {
        if (!file.exists()) return
        try {
            val len = file.length().coerceAtMost(4L * 1024 * 1024)
            if (len > 0) {
                file.outputStream().use { out ->
                    val zeros = ByteArray(8192)
                    var remaining = len
                    while (remaining > 0) {
                        val chunk = remaining.coerceAtMost(zeros.size.toLong()).toInt()
                        out.write(zeros, 0, chunk)
                        remaining -= chunk
                    }
                    out.flush()
                }
            }
        } catch (_: Exception) {
            // proceed to delete
        } finally {
            file.delete()
        }
    }

    fun isKeystoreSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M

    private const val B64_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    private fun encodeB64(bytes: ByteArray): String {
        val sb = StringBuilder((bytes.size * 4 + 2) / 3)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i++].toInt() and 0xFF
            val has1 = i < bytes.size
            val b1 = if (has1) bytes[i++].toInt() and 0xFF else 0
            val has2 = i < bytes.size
            val b2 = if (has2) bytes[i++].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2
            sb.append(B64_CHARS[(triple ushr 18) and 0x3F])
            sb.append(B64_CHARS[(triple ushr 12) and 0x3F])
            if (has1) sb.append(B64_CHARS[(triple ushr 6) and 0x3F])
            if (has2) sb.append(B64_CHARS[triple and 0x3F])
        }
        return sb.toString()
    }

    private fun decodeB64(str: String): ByteArray {
        val clean = str.trimEnd('=')
        val out = ByteArray((clean.length * 3) / 4)
        var buf = 0
        var bits = 0
        var idx = 0
        for (c in clean) {
            val v = B64_CHARS.indexOf(c)
            if (v < 0) continue
            buf = (buf shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                if (idx < out.size) out[idx++] = ((buf ushr bits) and 0xFF).toByte()
            }
        }
        return if (idx == out.size) out else out.copyOf(idx)
    }

    private fun bytesToHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }
}
