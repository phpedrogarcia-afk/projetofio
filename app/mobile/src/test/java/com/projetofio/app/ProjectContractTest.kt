package com.projetofio.app

import com.projetofio.app.domain.CURRENT_RECORD_SCHEMA_VERSION
import com.projetofio.app.domain.ContentFormat
import com.projetofio.app.domain.RECENTLY_DELETED_RETENTION_DAYS
import com.projetofio.app.domain.ReturnAlgorithm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectContractTest {
    @Test
    fun approvedApplicationIdIsStable() {
        assertEquals("com.projetofio.app", MainActivity::class.java.packageName)
    }

    @Test
    fun timeReturnsActivationIsRestrictedToValidationBuild() {
        if (BuildConfig.BUILD_TYPE == "validation") {
            assertTrue(BuildConfig.TIME_RETURNS_ENGINEERING_ENABLED)
        } else {
            assertFalse(BuildConfig.TIME_RETURNS_ENGINEERING_ENABLED)
        }
    }

    @Test
    fun localImportActivationIsRestrictedToValidationBuild() {
        if (BuildConfig.BUILD_TYPE == "validation") {
            assertTrue(BuildConfig.LOCAL_IMPORT_ENGINEERING_ENABLED)
        } else {
            assertFalse(BuildConfig.LOCAL_IMPORT_ENGINEERING_ENABLED)
        }
    }

    @Test
    fun recordSchemaVersionIsStableAtVersionFive() {
        // Enforces that schema version stays at 5 unless an explicit ADR and migration are approved
        assertEquals(5, CURRENT_RECORD_SCHEMA_VERSION)
    }

    @Test
    fun recentlyDeletedRetentionIsExactlyThirtyDays() {
        // Invariants I-33 / I-34: 30-day retention window before permanent purge
        assertEquals(30L, RECENTLY_DELETED_RETENTION_DAYS)
    }

    @Test
    fun onlyTimeReturnAlgorithmIsApprovedForProduction() {
        // ADR-041 invariant: V0 Time-only with no semantic model selected
        assertEquals(1, ReturnAlgorithm.entries.size)
        assertEquals(ReturnAlgorithm.TIME, ReturnAlgorithm.entries.first())
    }

    @Test
    fun contentFormatIsRestrictedToPlainText() {
        // Invariants I-01 / I-02: User exact words preserved without rich formatting
        assertEquals(1, ContentFormat.entries.size)
        assertEquals(ContentFormat.PLAIN_TEXT, ContentFormat.entries.first())
    }
}

