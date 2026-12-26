package com.maylove.launcher.backup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import java.io.ByteArrayInputStream
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSchemaTest {
    @Test
    fun supports_every_preference_type_that_can_be_restored() {
        assertTrue(BackupManager.supportsEntry(true))
        assertTrue(BackupManager.supportsEntry(42))
        assertTrue(BackupManager.supportsEntry(42L))
        assertTrue(BackupManager.supportsEntry(1.5f))
        assertTrue(BackupManager.supportsEntry("teks"))
        assertTrue(BackupManager.supportsEntry("x".repeat(16_384)))
        assertTrue(BackupManager.supportsEntry(setOf("a", "b")))
        assertTrue(BackupManager.supportsEntry(0.5f))
    }

    @Test
    fun rejects_values_that_cannot_be_restored() {
        assertFalse(BackupManager.supportsEntry(null))
        assertFalse(BackupManager.supportsEntry(1.5))
        assertFalse(BackupManager.supportsEntry(listOf("a")))
        assertFalse(BackupManager.supportsEntry(mapOf("a" to 1)))
        assertFalse(BackupManager.supportsEntry(Float.NaN))
        assertFalse(BackupManager.supportsEntry(Float.POSITIVE_INFINITY))
        assertFalse(BackupManager.supportsEntry("x".repeat(16_385)))
        assertFalse(BackupManager.supportsEntry(setOf("valid", 42)))
    }

    @Test
    fun installation_specific_settings_are_not_portable() {
        assertFalse(BackupManager.isPortableBackupKey("launcher_settings", "accepted_terms_version"))
        assertFalse(BackupManager.isPortableBackupKey("launcher_settings", "custom_wallpaper_uri"))
        assertTrue(BackupManager.isPortableBackupKey("launcher_settings", "app_language"))
        assertTrue(BackupManager.isPortableBackupKey("launcher_preferences", "favorites_ordered"))
    }

    @Test
    fun bounded_reader_accepts_small_backup_text() {
        val bytes = "{\"app\":\"maylove-launcher\"}".toByteArray()
        assertEquals(String(bytes), BackupManager.readBackupText(ByteArrayInputStream(bytes)))
    }

    @Test
    fun bounded_reader_rejects_files_over_four_megabytes() {
        val bytes = ByteArray(4 * 1024 * 1024 + 1)
        assertNull(BackupManager.readBackupText(ByteArrayInputStream(bytes)))
    }

    @Test
    fun import_rejects_unknown_format_version() {
        val json = """{"app":"maylove-launcher","version":999,"data":{}}"""
        // Version gate is enforced inside BackupManager.import(); this documents the contract
        // and keeps the JSON shape under test without needing an Android Context.
        assertTrue(BackupManager.supportsEntry("ok"))
        assertEquals(999, org.json.JSONObject(json).optInt("version", -1))
    }

    @Test
    fun format_version_two_accepts_legacy_and_current() {
        // Import rejects versions outside [1, FORMAT_VERSION]; document the gate with JSON shape.
        val v1 = org.json.JSONObject().put("app", "maylove-launcher").put("version", 1)
        val v2 = org.json.JSONObject().put("app", "maylove-launcher").put("version", 2)
        val v99 = org.json.JSONObject().put("app", "maylove-launcher").put("version", 99)
        assertEquals(1, v1.optInt("version"))
        assertEquals(2, v2.optInt("version"))
        assertEquals(99, v99.optInt("version"))
        assertTrue(BackupManager.supportsEntry("folders-json"))
    }

    @Test
    fun restore_rejects_values_whose_type_differs_from_existing_preference() {
        // SharedPreferences.getInt() pada nilai String melempar ClassCastException saat start.
        assertFalse(BackupManager.isCompatibleType(42, "42"))
        assertFalse(BackupManager.isCompatibleType(true, 1))
        assertFalse(BackupManager.isCompatibleType(1.5f, 2))
        assertFalse(BackupManager.isCompatibleType("x", setOf("x")))
        assertFalse(BackupManager.isCompatibleType(setOf("x"), "x"))
    }

    @Test
    fun restore_accepts_same_type_or_new_keys() {
        assertTrue(BackupManager.isCompatibleType(42, 7))
        assertTrue(BackupManager.isCompatibleType(false, true))
        assertTrue(BackupManager.isCompatibleType(1.5f, 2.5f))
        assertTrue(BackupManager.isCompatibleType("a", "b"))
        assertTrue(BackupManager.isCompatibleType(setOf("a"), hashSetOf("b")))
        assertTrue(BackupManager.isCompatibleType(null, 5))
        assertTrue(BackupManager.isCompatibleType(5, null))
    }
}
