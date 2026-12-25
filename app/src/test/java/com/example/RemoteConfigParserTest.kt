package com.example

import com.example.data.OpenSourceLibrary
import com.example.data.prefs.AppMetadataConfig
import com.example.data.prefs.FeatureFlagsConfig
import com.example.data.prefs.PolicyConfig
import com.example.data.prefs.ThemeMode
import com.example.data.remote.RemoteConfigParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemoteConfigParserTest {

    @Test
    fun sanitizeHttpsUrl_blocksUnsafeSchemes() {
        assertEquals("", RemoteConfigParser.sanitizeHttpsUrl("javascript:alert(1)"))
        assertEquals("", RemoteConfigParser.sanitizeHttpsUrl("http://insecure.example.com"))
        assertEquals("", RemoteConfigParser.sanitizeHttpsUrl("data:text/html,hi"))
        assertEquals("https://mrcalculator.app", RemoteConfigParser.sanitizeHttpsUrl("https://mrcalculator.app"))
    }

    @Test
    fun parseThemeModeOrDefault_handlesUnknownGracefully() {
        assertEquals(ThemeMode.DARK, RemoteConfigParser.parseThemeModeOrDefault("dark"))
        assertEquals(ThemeMode.SYSTEM, RemoteConfigParser.parseThemeModeOrDefault("SYSTEM"))
        assertEquals(ThemeMode.LIGHT, RemoteConfigParser.parseThemeModeOrDefault("UNKNOWN_THEME"))
    }

    @Test
    fun shouldApplyRemoteVersion_enforcesMonotonicity() {
        assertTrue(RemoteConfigParser.shouldApplyRemoteVersion(cachedVersion = 0, incomingVersion = 1))
        assertTrue(RemoteConfigParser.shouldApplyRemoteVersion(cachedVersion = 3, incomingVersion = 4))
        assertFalse(RemoteConfigParser.shouldApplyRemoteVersion(cachedVersion = 5, incomingVersion = 4))
        assertFalse(RemoteConfigParser.shouldApplyRemoteVersion(cachedVersion = 0, incomingVersion = 0))
    }

    @Test
    fun parseFromMap_coercesFirestoreLongNumbersAndSanitizesFields() {
        val raw = mapOf<String, Any?>(
            "configVersion" to 4L,
            "latestVersionCode" to 5L,
            "displayAppName" to "MR Calc Remote",
            "websiteUrl" to "javascript:evil()",
            "maintenanceMode" to true,
            "maintenanceTitle" to "Sync Window",
            "announcementActive" to true,
            "announcementMessage" to "New update available",
            "scientificEnabled" to false
        )
        val (payload, meta, pair) = RemoteConfigParser.parseFromMap(
            data = raw,
            fallbackMeta = AppMetadataConfig(),
            fallbackPolicy = PolicyConfig(),
            fallbackFlags = FeatureFlagsConfig()
        )
        assertEquals(4, payload.configVersion)
        assertEquals(5, payload.latestVersionCode)
        assertEquals("MR Calc Remote", meta.displayAppName)
        assertEquals("", meta.officialWebsite)
        assertTrue(meta.maintenanceMode)
        assertEquals("Sync Window", meta.maintenanceTitle)
        assertFalse(pair.second.scientificEnabled)
        assertTrue(pair.second.vaultEnabled)
    }

    @Test
    fun licensesJson_roundTripsCleanly() {
        val sample = listOf(
            OpenSourceLibrary(
                name = "Firebase BoM",
                version = "35.1.0",
                organization = "Google LLC",
                licenseType = "Apache License 2.0",
                copyrightNotice = "Copyright Google LLC",
                licenseText = "Apache 2.0"
            )
        )
        val encoded = RemoteConfigParser.encodeLicensesJson(sample)
        val decoded = RemoteConfigParser.decodeLicensesJson(encoded)
        assertEquals(1, decoded.size)
        assertEquals("Firebase BoM", decoded.first().name)
        assertEquals("35.1.0", decoded.first().version)
    }
}
