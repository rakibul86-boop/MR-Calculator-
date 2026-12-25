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

data class AppMetadataConfig(
    val displayAppName: String = "MR Calculator",
    val brandingTagline: String = "Precision in Liquid Glass",
    val aboutContent: String = "Built with Kotlin, Jetpack Compose, Room, DataStore, and Android Keystore.",
    val developerName: String = "MR Calculator Team",
    val developerInfo: String = "Independent Android engineering focused on precision math tools, clean design, and on-device privacy.",
    val appDescription: String = "MR Calculator V2 Premium Edition combines a BigDecimal calculator, scientific math lab with graph plotting, 14-category unit and live currency converter, 11 everyday tools, privacy-first SAF file manager, and an AES-256-GCM encrypted file vault inside a White Liquid Glass interface.",
    val contactEmail: String = "support@mrcalculator.app",
    val officialWebsite: String = "",
    val copyrightText: String = "© 2026 MR Calculator. All rights reserved.",
    val supportInfo: String = "For bug reports or feedback, use Send Feedback or email support.",
    val releaseDate: String = "December 2026",
    val releaseNotes: String = "V2.0 Premium Edition: White Liquid Glass UI, About App, Open Source Licenses, Privacy Policy, App Permissions, System Information, Room v2 non-destructive migration, and Remote Web Admin sync with offline caching.",
    val latestVersionName: String = "2.0",
    val latestVersionCode: Int = 2,
    val minSupportedVersion: String = "1.0",
    val announcementTitle: String = "",
    val updateAnnouncement: String = "",
    val announcementActive: Boolean = false,
    val maintenanceMode: Boolean = false,
    val maintenanceTitle: String = "Scheduled Maintenance",
    val maintenanceMessage: String = "Online sync services are temporarily undergoing maintenance. Offline calculations and your encrypted File Vault remain fully available."
)

data class FeatureFlagsConfig(
    val scientificEnabled: Boolean = true,
    val converterEnabled: Boolean = true,
    val toolsEnabled: Boolean = true,
    val historyEnabled: Boolean = true,
    val vaultEnabled: Boolean = true,
    val liquidGlassControlEnabled: Boolean = true,
    val themeOptionsEnabled: Boolean = true
)

data class PolicyConfig(
    val policyVersion: String = "2.0",
    val lastUpdatedDate: String = "December 25, 2026",
    val policyIntro: String = "MR Calculator is built to keep your calculations, settings, and encrypted vault files on your device.",
    val dataCollectedNote: String = "No personal account profile, analytics telemetry, advertising ID, or vault content is collected or transmitted by MR Calculator. Exchange rate requests send only a standard HTTPS GET request to open.er-api.com.",
    val termsSummary: String = "By using MR Calculator, you agree that calculations and financial estimates are provided as informational tools and that you are solely responsible for safeguarding your File Vault password and recovery code.",
    val acceptedVersion: String = "",
    val acceptedAtMs: Long = 0L
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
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
    val vaultAutoDeleteAfterImport: Boolean = false,
    // V2 Local Admin authentication metadata (no hardcoded password, PBKDF2-SHA256 hash only)
    val adminConfigured: Boolean = false,
    val adminEmail: String = "",
    val adminPasswordHash: String = "",
    val adminFailedAttempts: Int = 0,
    val adminLockoutUntilMs: Long = 0L,
    // V2 Editable metadata, feature flags & policy
    val appMeta: AppMetadataConfig = AppMetadataConfig(),
    val features: FeatureFlagsConfig = FeatureFlagsConfig(),
    val policy: PolicyConfig = PolicyConfig(),
    // V2 Remote config offline cache metadata
    val remoteConfigVersion: Int = 0,
    val remoteLastSyncMs: Long = 0L,
    val cachedLicensesJson: String = "",
    val dismissedAnnouncementKey: String = ""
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

        // V2 Admin auth
        val ADMIN_CONFIGURED = booleanPreferencesKey("admin_configured")
        val ADMIN_EMAIL = stringPreferencesKey("admin_email")
        val ADMIN_PWD_HASH = stringPreferencesKey("admin_pwd_hash")
        val ADMIN_FAILED = intPreferencesKey("admin_failed_attempts")
        val ADMIN_LOCKOUT = longPreferencesKey("admin_lockout_until_ms")

        // V2 App Metadata
        val META_DISPLAY_NAME = stringPreferencesKey("meta_display_name")
        val META_TAGLINE = stringPreferencesKey("meta_tagline")
        val META_ABOUT = stringPreferencesKey("meta_about_content")
        val META_DEV_NAME = stringPreferencesKey("meta_dev_name")
        val META_DEV_INFO = stringPreferencesKey("meta_dev_info")
        val META_DESC = stringPreferencesKey("meta_desc")
        val META_EMAIL = stringPreferencesKey("meta_email")
        val META_WEBSITE = stringPreferencesKey("meta_website")
        val META_COPYRIGHT = stringPreferencesKey("meta_copyright")
        val META_SUPPORT = stringPreferencesKey("meta_support")
        val META_RELEASE_DATE = stringPreferencesKey("meta_release_date")
        val META_RELEASE_NOTES = stringPreferencesKey("meta_release_notes")
        val META_LATEST_VER_NAME = stringPreferencesKey("meta_latest_ver_name")
        val META_LATEST_VER_CODE = intPreferencesKey("meta_latest_ver_code")
        val META_MIN_VER = stringPreferencesKey("meta_min_ver")
        val META_ANN_TITLE = stringPreferencesKey("meta_ann_title")
        val META_UPDATE_ANN = stringPreferencesKey("meta_update_ann")
        val META_ANN_ACTIVE = booleanPreferencesKey("meta_ann_active")
        val META_MAINT_MODE = booleanPreferencesKey("meta_maint_mode")
        val META_MAINT_TITLE = stringPreferencesKey("meta_maint_title")
        val META_MAINT_MSG = stringPreferencesKey("meta_maint_msg")

        // V2 Feature Flags
        val FEAT_SCI = booleanPreferencesKey("feat_sci")
        val FEAT_CONV = booleanPreferencesKey("feat_conv")
        val FEAT_TOOLS = booleanPreferencesKey("feat_tools")
        val FEAT_HIST = booleanPreferencesKey("feat_hist")
        val FEAT_VAULT = booleanPreferencesKey("feat_vault")
        val FEAT_GLASS = booleanPreferencesKey("feat_glass")
        val FEAT_THEME = booleanPreferencesKey("feat_theme")

        // V2 Policy
        val POL_VER = stringPreferencesKey("pol_ver")
        val POL_UPDATED = stringPreferencesKey("pol_updated")
        val POL_INTRO = stringPreferencesKey("pol_intro")
        val POL_DATA = stringPreferencesKey("pol_data")
        val POL_TERMS = stringPreferencesKey("pol_terms")
        val POL_ACC_VER = stringPreferencesKey("pol_acc_ver")
        val POL_ACC_AT = longPreferencesKey("pol_acc_at")

        // V2 Remote Sync Cache
        val REMOTE_CONFIG_VER = intPreferencesKey("remote_config_version")
        val REMOTE_LAST_SYNC_MS = longPreferencesKey("remote_last_sync_ms")
        val REMOTE_LICENSES_JSON = stringPreferencesKey("remote_licenses_json")
        val DISMISSED_ANN_KEY = stringPreferencesKey("dismissed_announcement_key")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { p ->
        val dMeta = AppMetadataConfig()
        val dPol = PolicyConfig()
        UserPreferences(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "LIGHT") }
                .getOrDefault(ThemeMode.LIGHT),
            liquidGlassEnabled = p[Keys.LIQUID_GLASS] ?: true,
            vibrationEnabled = p[Keys.VIBRATION] ?: true,
            soundEnabled = p[Keys.SOUND] ?: false,
            decimalPrecision = (p[Keys.PRECISION] ?: 10).coerceIn(2, 16),
            thousandsSeparator = p[Keys.THOUSANDS_SEP] ?: true,
            angleUnit = runCatching { AngleUnit.valueOf(p[Keys.ANGLE_UNIT] ?: "DEG") }
                .getOrDefault(AngleUnit.DEG),
            appLockEnabled = p[Keys.APP_LOCK] ?: false,
            biometricEnabled = p[Keys.BIOMETRIC] ?: false,
            lockTimeout = runCatching { LockTimeout.valueOf(p[Keys.LOCK_TIMEOUT] ?: "IMMEDIATE") }
                .getOrDefault(LockTimeout.IMMEDIATE),
            languageCode = p[Keys.LANGUAGE] ?: "en",
            memoryValue = p[Keys.MEMORY_VALUE] ?: "0",
            vaultConfigured = p[Keys.VAULT_CONFIGURED] ?: false,
            vaultUsePinMode = p[Keys.VAULT_PIN_MODE] ?: false,
            vaultWrappedDekPassword = p[Keys.VAULT_DEK_PWD] ?: "",
            vaultWrappedDekRecovery = p[Keys.VAULT_DEK_REC] ?: "",
            vaultWrappedDekSecurityQ = p[Keys.VAULT_DEK_SQ] ?: "",
            vaultSecurityQuestion = p[Keys.VAULT_SQ_TEXT] ?: "",
            vaultFailedAttempts = p[Keys.VAULT_FAILED] ?: 0,
            vaultLockoutUntilMs = p[Keys.VAULT_LOCKOUT] ?: 0L,
            vaultLastCurrencyUpdateMs = p[Keys.CURRENCY_UPDATED] ?: 0L,
            vaultAutoDeleteAfterImport = p[Keys.VAULT_AUTO_DELETE] ?: false,
            adminConfigured = p[Keys.ADMIN_CONFIGURED] ?: false,
            adminEmail = p[Keys.ADMIN_EMAIL] ?: "",
            adminPasswordHash = p[Keys.ADMIN_PWD_HASH] ?: "",
            adminFailedAttempts = p[Keys.ADMIN_FAILED] ?: 0,
            adminLockoutUntilMs = p[Keys.ADMIN_LOCKOUT] ?: 0L,
            appMeta = AppMetadataConfig(
                displayAppName = p[Keys.META_DISPLAY_NAME] ?: dMeta.displayAppName,
                brandingTagline = p[Keys.META_TAGLINE] ?: dMeta.brandingTagline,
                aboutContent = p[Keys.META_ABOUT] ?: dMeta.aboutContent,
                developerName = p[Keys.META_DEV_NAME] ?: dMeta.developerName,
                developerInfo = p[Keys.META_DEV_INFO] ?: dMeta.developerInfo,
                appDescription = p[Keys.META_DESC] ?: dMeta.appDescription,
                contactEmail = p[Keys.META_EMAIL] ?: dMeta.contactEmail,
                officialWebsite = p[Keys.META_WEBSITE] ?: dMeta.officialWebsite,
                copyrightText = p[Keys.META_COPYRIGHT] ?: dMeta.copyrightText,
                supportInfo = p[Keys.META_SUPPORT] ?: dMeta.supportInfo,
                releaseDate = p[Keys.META_RELEASE_DATE] ?: dMeta.releaseDate,
                releaseNotes = p[Keys.META_RELEASE_NOTES] ?: dMeta.releaseNotes,
                latestVersionName = p[Keys.META_LATEST_VER_NAME] ?: dMeta.latestVersionName,
                latestVersionCode = p[Keys.META_LATEST_VER_CODE] ?: dMeta.latestVersionCode,
                minSupportedVersion = p[Keys.META_MIN_VER] ?: dMeta.minSupportedVersion,
                announcementTitle = p[Keys.META_ANN_TITLE] ?: dMeta.announcementTitle,
                updateAnnouncement = p[Keys.META_UPDATE_ANN] ?: dMeta.updateAnnouncement,
                announcementActive = p[Keys.META_ANN_ACTIVE] ?: dMeta.announcementActive,
                maintenanceMode = p[Keys.META_MAINT_MODE] ?: dMeta.maintenanceMode,
                maintenanceTitle = p[Keys.META_MAINT_TITLE] ?: dMeta.maintenanceTitle,
                maintenanceMessage = p[Keys.META_MAINT_MSG] ?: dMeta.maintenanceMessage
            ),
            features = FeatureFlagsConfig(
                scientificEnabled = p[Keys.FEAT_SCI] ?: true,
                converterEnabled = p[Keys.FEAT_CONV] ?: true,
                toolsEnabled = p[Keys.FEAT_TOOLS] ?: true,
                historyEnabled = p[Keys.FEAT_HIST] ?: true,
                vaultEnabled = p[Keys.FEAT_VAULT] ?: true,
                liquidGlassControlEnabled = p[Keys.FEAT_GLASS] ?: true,
                themeOptionsEnabled = p[Keys.FEAT_THEME] ?: true
            ),
            policy = PolicyConfig(
                policyVersion = p[Keys.POL_VER] ?: dPol.policyVersion,
                lastUpdatedDate = p[Keys.POL_UPDATED] ?: dPol.lastUpdatedDate,
                policyIntro = p[Keys.POL_INTRO] ?: dPol.policyIntro,
                dataCollectedNote = p[Keys.POL_DATA] ?: dPol.dataCollectedNote,
                termsSummary = p[Keys.POL_TERMS] ?: dPol.termsSummary,
                acceptedVersion = p[Keys.POL_ACC_VER] ?: "",
                acceptedAtMs = p[Keys.POL_ACC_AT] ?: 0L
            ),
            remoteConfigVersion = p[Keys.REMOTE_CONFIG_VER] ?: 0,
            remoteLastSyncMs = p[Keys.REMOTE_LAST_SYNC_MS] ?: 0L,
            cachedLicensesJson = p[Keys.REMOTE_LICENSES_JSON] ?: "",
            dismissedAnnouncementKey = p[Keys.DISMISSED_ANN_KEY] ?: ""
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

    // ---- V2 Admin & Metadata ----

    suspend fun saveAdminSetup(email: String, passwordHash: String) = context.dataStore.edit {
        it[Keys.ADMIN_CONFIGURED] = true
        it[Keys.ADMIN_EMAIL] = email.trim()
        it[Keys.ADMIN_PWD_HASH] = passwordHash
        it[Keys.ADMIN_FAILED] = 0
        it[Keys.ADMIN_LOCKOUT] = 0L
    }

    suspend fun updateAdminPasswordHash(passwordHash: String) = context.dataStore.edit {
        it[Keys.ADMIN_PWD_HASH] = passwordHash
        it[Keys.ADMIN_FAILED] = 0
        it[Keys.ADMIN_LOCKOUT] = 0L
    }

    suspend fun updateAdminFailedAttempts(attempts: Int, lockoutUntilMs: Long) = context.dataStore.edit {
        it[Keys.ADMIN_FAILED] = attempts
        it[Keys.ADMIN_LOCKOUT] = lockoutUntilMs
    }

    suspend fun saveAppMeta(meta: AppMetadataConfig) = context.dataStore.edit {
        it[Keys.META_DISPLAY_NAME] = meta.displayAppName
        it[Keys.META_TAGLINE] = meta.brandingTagline
        it[Keys.META_ABOUT] = meta.aboutContent
        it[Keys.META_DEV_NAME] = meta.developerName
        it[Keys.META_DEV_INFO] = meta.developerInfo
        it[Keys.META_DESC] = meta.appDescription
        it[Keys.META_EMAIL] = meta.contactEmail
        it[Keys.META_WEBSITE] = meta.officialWebsite
        it[Keys.META_COPYRIGHT] = meta.copyrightText
        it[Keys.META_SUPPORT] = meta.supportInfo
        it[Keys.META_RELEASE_DATE] = meta.releaseDate
        it[Keys.META_RELEASE_NOTES] = meta.releaseNotes
        it[Keys.META_LATEST_VER_NAME] = meta.latestVersionName
        it[Keys.META_LATEST_VER_CODE] = meta.latestVersionCode
        it[Keys.META_MIN_VER] = meta.minSupportedVersion
        it[Keys.META_ANN_TITLE] = meta.announcementTitle
        it[Keys.META_UPDATE_ANN] = meta.updateAnnouncement
        it[Keys.META_ANN_ACTIVE] = meta.announcementActive
        it[Keys.META_MAINT_MODE] = meta.maintenanceMode
        it[Keys.META_MAINT_TITLE] = meta.maintenanceTitle
        it[Keys.META_MAINT_MSG] = meta.maintenanceMessage
    }

    suspend fun saveFeatureFlags(flags: FeatureFlagsConfig) = context.dataStore.edit {
        it[Keys.FEAT_SCI] = flags.scientificEnabled
        it[Keys.FEAT_CONV] = flags.converterEnabled
        it[Keys.FEAT_TOOLS] = flags.toolsEnabled
        it[Keys.FEAT_HIST] = flags.historyEnabled
        it[Keys.FEAT_VAULT] = flags.vaultEnabled
        it[Keys.FEAT_GLASS] = flags.liquidGlassControlEnabled
        it[Keys.FEAT_THEME] = flags.themeOptionsEnabled
    }

    suspend fun savePolicyConfig(policy: PolicyConfig) = context.dataStore.edit {
        it[Keys.POL_VER] = policy.policyVersion
        it[Keys.POL_UPDATED] = policy.lastUpdatedDate
        it[Keys.POL_INTRO] = policy.policyIntro
        it[Keys.POL_DATA] = policy.dataCollectedNote
        it[Keys.POL_TERMS] = policy.termsSummary
    }

    suspend fun applyRemoteConfig(
        meta: AppMetadataConfig,
        policy: PolicyConfig,
        flags: FeatureFlagsConfig,
        configVersion: Int,
        syncedAtMs: Long
    ) = context.dataStore.edit {
        it[Keys.META_DISPLAY_NAME] = meta.displayAppName
        it[Keys.META_TAGLINE] = meta.brandingTagline
        it[Keys.META_ABOUT] = meta.aboutContent
        it[Keys.META_DEV_NAME] = meta.developerName
        it[Keys.META_DEV_INFO] = meta.developerInfo
        it[Keys.META_DESC] = meta.appDescription
        it[Keys.META_EMAIL] = meta.contactEmail
        it[Keys.META_WEBSITE] = meta.officialWebsite
        it[Keys.META_COPYRIGHT] = meta.copyrightText
        it[Keys.META_SUPPORT] = meta.supportInfo
        it[Keys.META_RELEASE_DATE] = meta.releaseDate
        it[Keys.META_RELEASE_NOTES] = meta.releaseNotes
        it[Keys.META_LATEST_VER_NAME] = meta.latestVersionName
        it[Keys.META_LATEST_VER_CODE] = meta.latestVersionCode
        it[Keys.META_MIN_VER] = meta.minSupportedVersion
        it[Keys.META_ANN_TITLE] = meta.announcementTitle
        it[Keys.META_UPDATE_ANN] = meta.updateAnnouncement
        it[Keys.META_ANN_ACTIVE] = meta.announcementActive
        it[Keys.META_MAINT_MODE] = meta.maintenanceMode
        it[Keys.META_MAINT_TITLE] = meta.maintenanceTitle
        it[Keys.META_MAINT_MSG] = meta.maintenanceMessage
        it[Keys.POL_VER] = policy.policyVersion
        it[Keys.POL_UPDATED] = policy.lastUpdatedDate
        it[Keys.POL_INTRO] = policy.policyIntro
        it[Keys.POL_DATA] = policy.dataCollectedNote
        it[Keys.POL_TERMS] = policy.termsSummary
        it[Keys.FEAT_SCI] = flags.scientificEnabled
        it[Keys.FEAT_CONV] = flags.converterEnabled
        it[Keys.FEAT_TOOLS] = flags.toolsEnabled
        it[Keys.FEAT_HIST] = flags.historyEnabled
        it[Keys.FEAT_VAULT] = flags.vaultEnabled
        it[Keys.FEAT_GLASS] = flags.liquidGlassControlEnabled
        it[Keys.FEAT_THEME] = flags.themeOptionsEnabled
        it[Keys.REMOTE_CONFIG_VER] = configVersion
        it[Keys.REMOTE_LAST_SYNC_MS] = syncedAtMs
    }

    suspend fun updateRemoteSyncMeta(configVersion: Int, syncedAtMs: Long) = context.dataStore.edit {
        it[Keys.REMOTE_CONFIG_VER] = configVersion
        it[Keys.REMOTE_LAST_SYNC_MS] = syncedAtMs
    }

    suspend fun saveCachedLicensesJson(json: String) = context.dataStore.edit {
        it[Keys.REMOTE_LICENSES_JSON] = json
    }

    suspend fun dismissAnnouncement(key: String) = context.dataStore.edit {
        it[Keys.DISMISSED_ANN_KEY] = key
    }

    suspend fun acceptPrivacyPolicy(version: String) = context.dataStore.edit {
        it[Keys.POL_ACC_VER] = version
        it[Keys.POL_ACC_AT] = System.currentTimeMillis()
    }
}
