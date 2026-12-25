package com.example

import com.example.data.VERIFIED_OPEN_SOURCE_LIBRARIES
import com.example.data.db.AppDatabase
import com.example.security.AdminAuthManager
import org.junit.Assert.*
import org.junit.Test

class AdminSecurityAndV2Test {

    @Test
    fun adminPasswordHash_saltedVerifyAndRejectsWrongPassword() {
        val hash1 = AdminAuthManager.hashPassword("StrongAdmin#2026", iterations = 10_000)
        val hash2 = AdminAuthManager.hashPassword("StrongAdmin#2026", iterations = 10_000)
        // Unique random salt guarantees different hashes for same password
        assertNotEquals(hash1, hash2)
        assertTrue(AdminAuthManager.verifyPassword("StrongAdmin#2026", hash1))
        assertTrue(AdminAuthManager.verifyPassword("StrongAdmin#2026", hash2))
        assertFalse(AdminAuthManager.verifyPassword("WrongPassword1", hash1))
        assertFalse(AdminAuthManager.verifyPassword("", hash1))
        assertFalse(AdminAuthManager.verifyPassword("StrongAdmin#2026", "corrupt"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun adminPasswordHash_enforcesMinLength() {
        AdminAuthManager.hashPassword("short", iterations = 10_000)
    }

    @Test
    fun rateLimitBackoff_scalesExponentiallyAfterThreshold() {
        assertEquals(0L, AdminAuthManager.computeLockoutSeconds(0))
        assertEquals(0L, AdminAuthManager.computeLockoutSeconds(4))
        assertEquals(30L, AdminAuthManager.computeLockoutSeconds(5))
        assertEquals(60L, AdminAuthManager.computeLockoutSeconds(6))
        assertEquals(120L, AdminAuthManager.computeLockoutSeconds(7))
    }

    @Test
    fun openSourceLicenses_allEntriesCompleteAndNonEmpty() {
        assertTrue(VERIFIED_OPEN_SOURCE_LIBRARIES.size >= 10)
        VERIFIED_OPEN_SOURCE_LIBRARIES.forEach { lib ->
            assertTrue(lib.name.isNotBlank())
            assertTrue(lib.version.isNotBlank())
            assertTrue(lib.organization.isNotBlank())
            assertTrue(lib.licenseType.isNotBlank())
            assertTrue(lib.copyrightNotice.isNotBlank())
            assertTrue(lib.licenseText.length > 50)
        }
    }

    @Test
    fun roomMigration1To2_isConfigured() {
        assertEquals(1, AppDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, AppDatabase.MIGRATION_1_2.endVersion)
    }
}
