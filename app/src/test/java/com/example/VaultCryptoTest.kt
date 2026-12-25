package com.example

import com.example.security.VaultCrypto
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

class VaultCryptoTest {

    @Test
    fun encryptDecryptBytes_roundTripAndTamperDetection() {
        val dek = VaultCrypto.generateDek()
        val secretPayload = "MR Calculator AES-256-GCM test data 12345!".toByteArray(Charsets.UTF_8)

        val encrypted = VaultCrypto.encryptBytes(secretPayload, dek)
        assertFalse(encrypted.contentEquals(secretPayload))

        val decrypted = VaultCrypto.decryptBytes(encrypted, dek)
        assertArrayEquals(secretPayload, decrypted)

        // Tamper with ciphertext byte — GCM tag MUST reject decryption
        val tampered = encrypted.copyOf()
        tampered[tampered.lastIndex] = (tampered.last().toInt() xor 0xFF).toByte()
        var failed = false
        try {
            VaultCrypto.decryptBytes(tampered, dek)
        } catch (_: Exception) {
            failed = true
        }
        assertTrue("Tampered ciphertext must fail GCM authentication", failed)

        // Wrong key MUST fail decryption
        val wrongDek = VaultCrypto.generateDek()
        var wrongKeyFailed = false
        try {
            VaultCrypto.decryptBytes(encrypted, wrongDek)
        } catch (_: Exception) {
            wrongKeyFailed = true
        }
        assertTrue("Wrong DEK must fail GCM authentication", wrongKeyFailed)
    }

    @Test
    fun passwordEnvelopeAndGenuineRecovery_preservesEncryptedFiles() {
        val dek = VaultCrypto.generateDek()
        val originalFileData = "Confidential document content inside vault.".toByteArray(Charsets.UTF_8)
        val encryptedFileBytes = VaultCrypto.encryptBytes(originalFileData, dek)

        // Use lower iteration count only in unit test for speed while testing exact PBKDF2-HMAC-SHA256 + GCM logic
        val oldPassword = "OldStrongPassword#1"
        val newPassword = "NewStrongPassword#2"
        val recoveryCode = VaultCrypto.generateRecoveryCode()
        val normRec = VaultCrypto.normalizeRecoveryInput(recoveryCode)
        val secAnswer = VaultCrypto.normalizeSecurityAnswer("  Dhaka ")

        val envPwd = VaultCrypto.wrapDekWithSecret(dek, oldPassword, iterations = 10_000)
        val envRec = VaultCrypto.wrapDekWithSecret(dek, normRec, iterations = 10_000)
        val envSq = VaultCrypto.wrapDekWithSecret(dek, secAnswer, iterations = 10_000)

        // Wrong password fails
        assertNull(VaultCrypto.unwrapDekWithSecret(envPwd, "WrongPassword"))

        // Recover via recovery code
        val recoveredViaCode = VaultCrypto.unwrapDekWithSecret(envRec, normRec)
        assertNotNull(recoveredViaCode)
        assertArrayEquals(dek, recoveredViaCode)

        // Recover via security question answer (case/whitespace normalized)
        val recoveredViaSq = VaultCrypto.unwrapDekWithSecret(envSq, VaultCrypto.normalizeSecurityAnswer("dhaka"))
        assertNotNull(recoveredViaSq)
        assertArrayEquals(dek, recoveredViaSq)

        // Re-wrap same DEK under new password
        val envNewPwd = VaultCrypto.wrapDekWithSecret(recoveredViaCode!!, newPassword, iterations = 10_000)
        assertNull(VaultCrypto.unwrapDekWithSecret(envNewPwd, oldPassword))
        val unlockedNew = VaultCrypto.unwrapDekWithSecret(envNewPwd, newPassword)
        assertNotNull(unlockedNew)

        // Original encrypted file still decrypts identically with new password's unwrapped DEK
        assertArrayEquals(originalFileData, VaultCrypto.decryptBytes(encryptedFileBytes, unlockedNew!!))
    }

    @Test
    fun streamEncryptVerifyDecrypt_integrityCheck() {
        val dek = VaultCrypto.generateDek()
        val payload = ByteArray(150_000) { (it % 251).toByte() }
        val tmpFile = File.createTempFile("vault_test_", ".enc")
        try {
            val (sha, len) = tmpFile.outputStream().use { out ->
                VaultCrypto.encryptStream(ByteArrayInputStream(payload), out, dek)
            }
            assertEquals(payload.size.toLong(), len)
            assertTrue(VaultCrypto.verifyEncryptedFile(tmpFile, dek, sha))
            assertFalse(VaultCrypto.verifyEncryptedFile(tmpFile, VaultCrypto.generateDek(), sha))

            val outBytes = ByteArrayOutputStream()
            tmpFile.inputStream().use { inp ->
                VaultCrypto.decryptStream(inp, outBytes, dek)
            }
            assertArrayEquals(payload, outBytes.toByteArray())
        } finally {
            VaultCrypto.secureWipe(tmpFile)
            assertFalse(tmpFile.exists())
        }
    }
}
