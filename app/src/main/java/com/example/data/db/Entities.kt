package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calculation_history")
data class CalculationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expression: String,
    val result: String,
    val mode: String = "BASIC",
    val isFavorite: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_files")
data class VaultFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val originalName: String,
    val encryptedFileName: String,
    val mimeType: String,
    val category: String, // IMAGE, VIDEO, DOCUMENT, PDF, AUDIO, OTHER
    val sizeBytes: Long,
    val encryptedSizeBytes: Long,
    val sha256Hex: String,
    val importedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "currency_rates")
data class CurrencyRateEntity(
    @PrimaryKey val code: String,
    val rateFromUsd: Double,
    val updatedAt: Long
)

@Entity(tableName = "admin_audit_logs")
data class AdminAuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String,
    val detail: String,
    val actor: String,
    val timestamp: Long = System.currentTimeMillis()
)
