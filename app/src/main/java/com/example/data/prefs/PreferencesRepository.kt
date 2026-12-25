package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mr_calculator_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AngleUnit { DEG, RAD }
enum class LockTimeout(val seconds: Long, val label: String) {
    IMMEDIATE(0L, "Immediately"),
    THIRTY_SEC(30L, "30 seconds"),
    ONE_MIN(60L, "1 minute"),
    FIVE_MIN(300L, "5 minutes")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val liquidGlassEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val decimalPrecision: Int = 10,
    val thousandsSeparator: Boolean = true,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val appLockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val lockTimeout: LockTimeout = LockTimeout.IMMEDIATE,
    val languageCode: String = "en",
    val memoryValue: String = "0",
    // Vault envelope crypto metadata (no plaintext passwords ever stored!)
    val vaultConfigured: Boolean = false,
    val vaultUsePinMode: Boolean = false,
    val vaultWrappedDekPassword: String = "",
    val vaultWrappedDekRecovery: String = "",
    val vaultWrappedDekSecurityQ: String = "",
    val vaultSecurityQuestion: String = "",
    val vaultFailedAttempts: Int = 0,
    val vaultLockoutUntilMs: Long = 0L,
    val vaultLastCurrencyUpdateMs: Long = 0L,
    val vaultAutoDeleteAfterImport: Boolean = false
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LIQUID_GLASS = booleanPreferencesKey("liquid_glass_enabled")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val PRECISION = intPreferencesKey("decimal_precision")
        val THOUSANDS_SEP = booleanPreferencesKey("thousands_separator")
        val ANGLE_UNIT = stringPreferencesKey("angle_unit")
        val APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC = booleanPreferencesKey("biometric_enabled")
        val LOCK_TIMEOUT = stringPreferencesKey("lock_timeout")
        val LANGUAGE = stringPreferencesKey("language_code")
        val MEMORY_VALUE = stringPreferencesKey("memory_value")
        val VAULT_CONFIGURED = booleanPreferencesKey("vault_configured")
        val VAULT_PIN_MODE = booleanPreferencesKey("vault_pin_mode")
        val VAULT_DEK_PWD = stringPreferencesKey("vault_dek_pwd")
        val VAULT_DEK_REC = stringPreferencesKey("vault_dek_rec")
        val VAULT_DEK_SQ = stringPreferencesKey("vault_dek_sq")
        val VAULT_SQ_TEXT = stringPreferencesKey("vault_sq_text")
        val VAULT_FAILED = intPreferencesKey("vault_failed_attempts")
        val VAULT_LOCKOUT = longPreferencesKey("vault_lockout_until_ms")
        val CURRENCY_UPDATED = longPreferencesKey("currency_updated_ms")
        val VAULT_AUTO_DELETE = booleanPreferencesKey("vault_auto_delete_after_import")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: "SYSTEM") }
                .getOrDefault(ThemeMode.SYSTEM),
            liquidGlassEnabled = prefs[Keys.LIQUID_GLASS] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            soundEnabled = prefs[Keys.SOUND] ?: false,
            decimalPrecision = (prefs[Keys.PRECISION] ?: 10).coerceIn(2, 16),
            thousandsSeparator = prefs[Keys.THOUSANDS_SEP] ?: true,
            angleUnit = runCatching { AngleUnit.valueOf(prefs[Keys.ANGLE_UNIT] ?: "DEG") }
                .getOrDefault(AngleUnit.DEG),
            appLockEnabled = prefs[Keys.APP_LOCK] ?: false,
            biometricEnabled = prefs[Keys.BIOMETRIC] ?: false,
            lockTimeout = runCatching { LockTimeout.valueOf(prefs[Keys.LOCK_TIMEOUT] ?: "IMMEDIATE") }
                .getOrDefault(LockTimeout.IMMEDIATE),
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            memoryValue = prefs[Keys.MEMORY_VALUE] ?: "0",
            vaultConfigured = prefs[Keys.VAULT_CONFIGURED] ?: false,
            vaultUsePinMode = prefs[Keys.VAULT_PIN_MODE] ?: false,
            vaultWrappedDekPassword = prefs[Keys.VAULT_DEK_PWD] ?: "",
            vaultWrappedDekRecovery = prefs[Keys.VAULT_DEK_REC] ?: "",
            vaultWrappedDekSecurityQ = prefs[Keys.VAULT_DEK_SQ] ?: "",
            vaultSecurityQuestion = prefs[Keys.VAULT_SQ_TEXT] ?: "",
            vaultFailedAttempts = prefs[Keys.VAULT_FAILED] ?: 0,
            vaultLockoutUntilMs = prefs[Keys.VAULT_LOCKOUT] ?: 0L,
            vaultLastCurrencyUpdateMs = prefs[Keys.CURRENCY_UPDATED] ?: 0L,
            vaultAutoDeleteAfterImport = prefs[Keys.VAULT_AUTO_DELETE] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setLiquidGlass(enabled: Boolean) = context.dataStore.edit { it[Keys.LIQUID_GLASS] = enabled }
    suspend fun setVibration(enabled: Boolean) = context.dataStore.edit { it[Keys.VIBRATION] = enabled }
    suspend fun setSound(enabled: Boolean) = context.dataStore.edit { it[Keys.SOUND] = enabled }
    suspend fun setDecimalPrecision(precision: Int) = context.dataStore.edit { it[Keys.PRECISION] = precision.coerceIn(2, 16) }
    suspend fun setThousandsSeparator(enabled: Boolean) = context.dataStore.edit { it[Keys.THOUSANDS_SEP] = enabled }
    suspend fun setAngleUnit(unit: AngleUnit) = context.dataStore.edit { it[Keys.ANGLE_UNIT] = unit.name }
    suspend fun setAppLock(enabled: Boolean) = context.dataStore.edit { it[Keys.APP_LOCK] = enabled }
    suspend fun setBiometric(enabled: Boolean) = context.dataStore.edit { it[Keys.BIOMETRIC] = enabled }
    suspend fun setLockTimeout(timeout: LockTimeout) = context.dataStore.edit { it[Keys.LOCK_TIMEOUT] = timeout.name }
    suspend fun setLanguage(code: String) = context.dataStore.edit { it[Keys.LANGUAGE] = code }
    suspend fun setMemoryValue(value: String) = context.dataStore.edit { it[Keys.MEMORY_VALUE] = value }
    suspend fun setVaultAutoDelete(enabled: Boolean) = context.dataStore.edit { it[Keys.VAULT_AUTO_DELETE] = enabled }
    suspend fun setCurrencyUpdated(ts: Long) = context.dataStore.edit { it[Keys.CURRENCY_UPDATED] = ts }

    suspend fun saveVaultSetup(
        usePinMode: Boolean,
        wrappedDekPassword: String,
        wrappedDekRecovery: String,
        wrappedDekSecurityQ: String,
        securityQuestion: String
    ) = context.dataStore.edit {
        it[Keys.VAULT_CONFIGURED] = true
        it[Keys.VAULT_PIN_MODE] = usePinMode
        it[Keys.VAULT_DEK_PWD] = wrappedDekPassword
        it[Keys.VAULT_DEK_REC] = wrappedDekRecovery
        it[Keys.VAULT_DEK_SQ] = wrappedDekSecurityQ
        it[Keys.VAULT_SQ_TEXT] = securityQuestion
        it[Keys.VAULT_FAILED] = 0
        it[Keys.VAULT_LOCKOUT] = 0L
    }

    suspend fun updatePasswordEnvelope(wrappedDekPassword: String, usePinMode: Boolean) =
        context.dataStore.edit {
            it[Keys.VAULT_DEK_PWD] = wrappedDekPassword
            it[Keys.VAULT_PIN_MODE] = usePinMode
            it[Keys.VAULT_FAILED] = 0
            it[Keys.VAULT_LOCKOUT] = 0L
        }

    suspend fun updateFailedAttempts(attempts: Int, lockoutUntilMs: Long) =
        context.dataStore.edit {
            it[Keys.VAULT_FAILED] = attempts
            it[Keys.VAULT_LOCKOUT] = lockoutUntilMs
        }

    suspend fun resetVaultMetadata() = context.dataStore.edit {
        it[Keys.VAULT_CONFIGURED] = false
        it[Keys.VAULT_PIN_MODE] = false
        it[Keys.VAULT_DEK_PWD] = ""
        it[Keys.VAULT_DEK_REC] = ""
        it[Keys.VAULT_DEK_SQ] = ""
        it[Keys.VAULT_SQ_TEXT] = ""
        it[Keys.VAULT_FAILED] = 0
        it[Keys.VAULT_LOCKOUT] = 0L
    }
}
