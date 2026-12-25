package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.OpenSourceLibrary
import com.example.data.prefs.AppMetadataConfig
import com.example.data.prefs.FeatureFlagsConfig
import com.example.data.prefs.PolicyConfig
import com.example.data.prefs.ThemeMode
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

@Keep
@IgnoreExtraProperties
data class RemoteAppConfigPayload(
    val configVersion: Int = 1,
    val displayAppName: String = "MR Calculator",
    val appDescription: String = "",
    val developerName: String = "MR Calculator Team",
    val developerInfo: String = "",
    val contactEmail: String = "support@mrcalculator.app",
    val websiteUrl: String = "",
    val aboutContent: String = "",
    val supportInfo: String = "",
    val copyrightText: String = "",
    val brandingTagline: String = "",
    val latestVersionName: String = "2.0",
    val latestVersionCode: Int = 2,
    val minSupportedVersion: String = "1.0",
    val releaseDate: String = "December 2026",
    val releaseNotes: String = "",
    val privacyPolicyVersion: String = "2.0",
    val privacyPolicyUpdated: String = "December 25, 2026",
    val privacyPolicyIntro: String = "",
    val privacyDataNote: String = "",
    val termsSummary: String = "",
    val announcementTitle: String = "",
    val announcementMessage: String = "",
    val announcementActive: Boolean = false,
    val maintenanceMode: Boolean = false,
    val maintenanceTitle: String = "Scheduled Maintenance",
    val maintenanceMessage: String = "",
    val defaultThemeMode: String = "LIGHT",
    val scientificEnabled: Boolean = true,
    val converterEnabled: Boolean = true,
    val toolsEnabled: Boolean = true,
    val historyEnabled: Boolean = true,
    val vaultEnabled: Boolean = true,
    val liquidGlassControlEnabled: Boolean = true,
    val themeOptionsEnabled: Boolean = true,
    val updatedBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudActivityLogItem(
    @DocumentId val id: String = "",
    val action: String = "",
    val detail: String = "",
    val actorEmail: String = "",
    val actorUid: String = "",
    val source: String = "WEB_ADMIN",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudConfigHistoryItem(
    @DocumentId val id: String = "",
    val versionNumber: Long = 0L,
    val changeSummary: String = "",
    val actorEmail: String = "",
    val createdAt: Timestamp? = null
)

data class RemoteSyncState(
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    val hasCachedRemoteConfig: Boolean = false,
    val configVersion: Int = 0,
    val lastSyncTimestampMs: Long = 0L,
    val statusLabel: String = "Offline (Cached)",
    val lastError: String? = null
)

/**
 * Pure-Kotlin validation and parsing helpers so remote config parsing & safety checks
 * are fully unit-testable on the JVM without requiring Android framework classes.
 */
object RemoteConfigParser {
    const val AUTHORIZED_ADMIN_EMAIL = "rakibul866988747@gmail.com"

    fun sanitizeHttpsUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            val uri = URI(trimmed)
            if (uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) trimmed else ""
        }.getOrDefault("")
    }

    fun parseThemeModeOrDefault(raw: String, fallback: ThemeMode = ThemeMode.LIGHT): ThemeMode {
        return ThemeMode.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: fallback
    }

    fun shouldApplyRemoteVersion(cachedVersion: Int, incomingVersion: Int): Boolean {
        return incomingVersion >= 1 && incomingVersion >= cachedVersion
    }

    fun parseFromMap(data: Map<String, Any?>, fallbackMeta: AppMetadataConfig, fallbackPolicy: PolicyConfig, fallbackFlags: FeatureFlagsConfig): Triple<RemoteAppConfigPayload, AppMetadataConfig, Pair<PolicyConfig, FeatureFlagsConfig>> {
        fun str(key: String, default: String, maxLen: Int): String =
            (data[key] as? String)?.trim()?.take(maxLen) ?: default

        fun bool(key: String, default: Boolean): Boolean =
            (data[key] as? Boolean) ?: default

        fun numInt(key: String, default: Int, minVal: Int = 1): Int =
            ((data[key] as? Number)?.toInt() ?: default).coerceAtLeast(minVal)

        val payload = RemoteAppConfigPayload(
            configVersion = numInt("configVersion", 1, 1),
            displayAppName = str("displayAppName", fallbackMeta.displayAppName, 60).ifBlank { "MR Calculator" },
            appDescription = str("appDescription", fallbackMeta.appDescription, 1000),
            developerName = str("developerName", fallbackMeta.developerName, 120),
            developerInfo = str("developerInfo", fallbackMeta.developerInfo, 500),
            contactEmail = str("contactEmail", fallbackMeta.contactEmail, 160),
            websiteUrl = sanitizeHttpsUrl(str("websiteUrl", fallbackMeta.officialWebsite, 300)),
            aboutContent = str("aboutContent", fallbackMeta.aboutContent, 2000),
            supportInfo = str("supportInfo", fallbackMeta.supportInfo, 500),
            copyrightText = str("copyrightText", fallbackMeta.copyrightText, 200),
            brandingTagline = str("brandingTagline", fallbackMeta.brandingTagline, 120),
            latestVersionName = str("latestVersionName", fallbackMeta.latestVersionName, 40),
            latestVersionCode = numInt("latestVersionCode", fallbackMeta.latestVersionCode, 1),
            minSupportedVersion = str("minSupportedVersion", fallbackMeta.minSupportedVersion, 40),
            releaseDate = str("releaseDate", fallbackMeta.releaseDate, 60),
            releaseNotes = str("releaseNotes", fallbackMeta.releaseNotes, 4000),
            privacyPolicyVersion = str("privacyPolicyVersion", fallbackPolicy.policyVersion, 30),
            privacyPolicyUpdated = str("privacyPolicyUpdated", fallbackPolicy.lastUpdatedDate, 60),
            privacyPolicyIntro = str("privacyPolicyIntro", fallbackPolicy.policyIntro, 1500),
            privacyDataNote = str("privacyDataNote", fallbackPolicy.dataCollectedNote, 2000),
            termsSummary = str("termsSummary", fallbackPolicy.termsSummary, 4000),
            announcementTitle = str("announcementTitle", fallbackMeta.announcementTitle, 120),
            announcementMessage = str("announcementMessage", fallbackMeta.updateAnnouncement, 1000),
            announcementActive = bool("announcementActive", fallbackMeta.announcementActive),
            maintenanceMode = bool("maintenanceMode", fallbackMeta.maintenanceMode),
            maintenanceTitle = str("maintenanceTitle", fallbackMeta.maintenanceTitle, 120).ifBlank { "Scheduled Maintenance" },
            maintenanceMessage = str("maintenanceMessage", fallbackMeta.maintenanceMessage, 1000),
            defaultThemeMode = parseThemeModeOrDefault(str("defaultThemeMode", "LIGHT", 12)).name,
            scientificEnabled = bool("scientificEnabled", fallbackFlags.scientificEnabled),
            converterEnabled = bool("converterEnabled", fallbackFlags.converterEnabled),
            toolsEnabled = bool("toolsEnabled", fallbackFlags.toolsEnabled),
            historyEnabled = bool("historyEnabled", fallbackFlags.historyEnabled),
            vaultEnabled = bool("vaultEnabled", fallbackFlags.vaultEnabled),
            liquidGlassControlEnabled = bool("liquidGlassControlEnabled", fallbackFlags.liquidGlassControlEnabled),
            themeOptionsEnabled = bool("themeOptionsEnabled", fallbackFlags.themeOptionsEnabled),
            updatedBy = str("updatedBy", "", 160),
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp
        )

        val meta = fallbackMeta.copy(
            displayAppName = payload.displayAppName,
            brandingTagline = payload.brandingTagline,
            aboutContent = payload.aboutContent,
            developerName = payload.developerName,
            developerInfo = payload.developerInfo,
            appDescription = payload.appDescription,
            contactEmail = payload.contactEmail,
            officialWebsite = payload.websiteUrl,
            copyrightText = payload.copyrightText,
            supportInfo = payload.supportInfo,
            releaseDate = payload.releaseDate,
            releaseNotes = payload.releaseNotes,
            latestVersionName = payload.latestVersionName,
            latestVersionCode = payload.latestVersionCode,
            minSupportedVersion = payload.minSupportedVersion,
            announcementTitle = payload.announcementTitle,
            updateAnnouncement = payload.announcementMessage,
            announcementActive = payload.announcementActive,
            maintenanceMode = payload.maintenanceMode,
            maintenanceTitle = payload.maintenanceTitle,
            maintenanceMessage = payload.maintenanceMessage
        )

        val policy = fallbackPolicy.copy(
            policyVersion = payload.privacyPolicyVersion,
            lastUpdatedDate = payload.privacyPolicyUpdated,
            policyIntro = payload.privacyPolicyIntro,
            dataCollectedNote = payload.privacyDataNote,
            termsSummary = payload.termsSummary
        )

        val flags = fallbackFlags.copy(
            scientificEnabled = payload.scientificEnabled,
            converterEnabled = payload.converterEnabled,
            toolsEnabled = payload.toolsEnabled,
            historyEnabled = payload.historyEnabled,
            vaultEnabled = payload.vaultEnabled,
            liquidGlassControlEnabled = payload.liquidGlassControlEnabled,
            themeOptionsEnabled = payload.themeOptionsEnabled
        )

        return Triple(payload, meta, policy to flags)
    }

    fun encodeLicensesJson(libs: List<OpenSourceLibrary>): String {
        val arr = JSONArray()
        libs.forEach { lib ->
            arr.put(
                JSONObject().apply {
                    put("name", lib.name)
                    put("version", lib.version)
                    put("organization", lib.organization)
                    put("licenseType", lib.licenseType)
                    put("copyrightNotice", lib.copyrightNotice)
                    put("licenseText", lib.licenseText)
                }
            )
        }
        return arr.toString()
    }

    fun decodeLicensesJson(rawJson: String): List<OpenSourceLibrary> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").trim()
                    if (name.isEmpty()) continue
                    add(
                        OpenSourceLibrary(
                            name = name,
                            version = o.optString("version", ""),
                            organization = o.optString("organization", ""),
                            licenseType = o.optString("licenseType", ""),
                            copyrightNotice = o.optString("copyrightNotice", ""),
                            licenseText = o.optString("licenseText", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
