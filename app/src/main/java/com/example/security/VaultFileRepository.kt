package com.example.security

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.data.db.VaultFileDao
import com.example.data.db.VaultFileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

sealed class VaultImportResult {
    data class Success(val file: VaultFileEntity, val originalDeleted: Boolean) : VaultImportResult()
    data class Failure(val message: String) : VaultImportResult()
}

/**
 * Manages encrypted vault file storage strictly inside private app storage (`filesDir/vault_encrypted`).
 * Never claims security by renaming — every byte is AES-256-GCM encrypted and SHA-256 verified
 * before committing metadata or optionally removing the original document.
 */
class VaultFileRepository(
    private val context: Context,
    private val vaultFileDao: VaultFileDao
) {
    private val vaultDir: File by lazy {
        File(context.filesDir, "vault_encrypted").apply { if (!exists()) mkdirs() }
    }

    private val tmpDir: File by lazy {
        File(context.cacheDir, "vault_tmp").apply { if (!exists()) mkdirs() }
    }

    val allFiles: Flow<List<VaultFileEntity>> = vaultFileDao.getAllFiles()

    fun getStorageUsedBytes(files: List<VaultFileEntity>): Long = files.sumOf { it.encryptedSizeBytes }

    suspend fun importFile(
        uri: Uri,
        dek: ByteArray,
        deleteOriginalAfterVerify: Boolean
    ): VaultImportResult = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(uri) ?: "vault_item_${System.currentTimeMillis()}"
        val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
        val category = classifyCategory(mimeType, displayName)
        val encFileName = "${UUID.randomUUID()}.enc"
        val tmpFile = File(vaultDir, "$encFileName.tmp")
        val finalFile = File(vaultDir, encFileName)

        try {
            val (sha256, plainSize) = context.contentResolver.openInputStream(uri)?.use { input ->
                tmpFile.outputStream().use { output ->
                    VaultCrypto.encryptStream(input, output, dek)
                }
            } ?: return@withContext VaultImportResult.Failure("Unable to open selected file")

            // Mandatory integrity verification BEFORE committing or deleting the original
            val verified = VaultCrypto.verifyEncryptedFile(tmpFile, dek, sha256)
            if (!verified) {
                VaultCrypto.secureWipe(tmpFile)
                return@withContext VaultImportResult.Failure("Encryption verification failed — original file was kept safe")
            }

            if (!tmpFile.renameTo(finalFile)) {
                VaultCrypto.secureWipe(tmpFile)
                return@withContext VaultImportResult.Failure("Failed to finalize encrypted vault file")
            }

            val entity = VaultFileEntity(
                originalName = displayName,
                encryptedFileName = encFileName,
                mimeType = mimeType,
                category = category,
                sizeBytes = plainSize,
                encryptedSizeBytes = finalFile.length(),
                sha256Hex = sha256
            )
            val id = vaultFileDao.insert(entity)

            var originalDeleted = false
            if (deleteOriginalAfterVerify) {
                originalDeleted = tryDeleteOriginal(uri)
            }

            VaultImportResult.Success(entity.copy(id = id), originalDeleted)
        } catch (e: Exception) {
            VaultCrypto.secureWipe(tmpFile)
            VaultCrypto.secureWipe(finalFile)
            VaultImportResult.Failure(e.message ?: "Failed to encrypt and import file")
        }
    }

    /** Decrypts a vault file completely into memory (suitable for images and small text docs). */
    suspend fun decryptToBytes(file: VaultFileEntity, dek: ByteArray): ByteArray? =
        withContext(Dispatchers.IO) {
            val encFile = safeResolve(vaultDir, file.encryptedFileName) ?: return@withContext null
            if (!encFile.exists()) return@withContext null
            try {
                encFile.inputStream().use { input ->
                    val out = ByteArrayOutputStream()
                    VaultCrypto.decryptStream(input, out, dek)
                    out.toByteArray()
                }
            } catch (_: Exception) {
                null
            }
        }

    /**
     * Decrypts a vault file to a short-lived temp file in `cacheDir/vault_tmp` for video/audio/PDF playback.
     * Caller MUST invoke [wipeTempFiles] when closing the viewer or locking the vault.
     */
    suspend fun decryptToTempFile(file: VaultFileEntity, dek: ByteArray): File? =
        withContext(Dispatchers.IO) {
            val encFile = safeResolve(vaultDir, file.encryptedFileName) ?: return@withContext null
            if (!encFile.exists()) return@withContext null
            val safeExt = file.originalName.substringAfterLast('.', "bin")
                .filter { it.isLetterOrDigit() }.take(8).ifEmpty { "bin" }
            val tempFile = File(tmpDir, "preview_${UUID.randomUUID()}.$safeExt")
            try {
                encFile.inputStream().use { input ->
                    tempFile.outputStream().use { output ->
                        VaultCrypto.decryptStream(input, output, dek)
                    }
                }
                tempFile
            } catch (_: Exception) {
                VaultCrypto.secureWipe(tempFile)
                null
            }
        }

    /** Exports a decrypted copy to a user-selected SAF destination Uri. */
    suspend fun exportFileToUri(file: VaultFileEntity, dek: ByteArray, destUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            val encFile = safeResolve(vaultDir, file.encryptedFileName) ?: return@withContext false
            if (!encFile.exists()) return@withContext false
            try {
                context.contentResolver.openOutputStream(destUri)?.use { output ->
                    encFile.inputStream().use { input ->
                        VaultCrypto.decryptStream(input, output, dek)
                    }
                } ?: return@withContext false
                true
            } catch (_: Exception) {
                false
            }
        }

    suspend fun renameFile(file: VaultFileEntity, newName: String) = withContext(Dispatchers.IO) {
        val clean = newName.trim().replace("/", "_").replace("\\", "_")
        if (clean.isNotEmpty()) {
            vaultFileDao.update(file.copy(originalName = clean))
        }
    }

    suspend fun deleteFiles(files: List<VaultFileEntity>) = withContext(Dispatchers.IO) {
        files.forEach { entity ->
            safeResolve(vaultDir, entity.encryptedFileName)?.let { VaultCrypto.secureWipe(it) }
        }
        vaultFileDao.deleteByIds(files.map { it.id })
    }

    suspend fun wipeAllTempFiles() = withContext(Dispatchers.IO) {
        tmpDir.listFiles()?.forEach { VaultCrypto.secureWipe(it) }
    }

    private fun safeResolve(baseDir: File, fileName: String): File? {
        val canonicalBase = baseDir.canonicalPath
        val target = File(baseDir, fileName)
        val canonicalTarget = target.canonicalPath
        return if (canonicalTarget.startsWith(canonicalBase + File.separator)) target else null
    }

    private fun tryDeleteOriginal(uri: Uri): Boolean {
        return try {
            if (DocumentsContract.isDocumentUri(context, uri)) {
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            } else {
                context.contentResolver.delete(uri, null, null) > 0
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun classifyCategory(mimeType: String, name: String): String {
        val lower = mimeType.lowercase()
        val ext = name.substringAfterLast('.', "").lowercase()
        return when {
            lower.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp") -> "IMAGE"
            lower.startsWith("video/") || ext in setOf("mp4", "mkv", "mov", "avi", "webm") -> "VIDEO"
            lower.startsWith("audio/") || ext in setOf("mp3", "wav", "m4a", "ogg", "flac", "aac") -> "AUDIO"
            lower == "application/pdf" || ext == "pdf" -> "PDF"
            lower.startsWith("text/") || ext in setOf("txt", "doc", "docx", "csv", "json", "xml", "md") -> "DOCUMENT"
            else -> "OTHER"
        }
    }
}
