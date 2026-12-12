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
    fun bounded_reader_accepts_small_backup_text() {
        val bytes = "{\"app\":\"maylove-launcher\"}".toByteArray()
        assertEquals(String(bytes), BackupManager.readBackupText(ByteArrayInputStream(bytes)))
    }

    @Test
    fun bounded_reader_rejects_files_over_four_megabytes() {
        val bytes = ByteArray(4 * 1024 * 1024 + 1)
        assertNull(BackupManager.readBackupText(ByteArrayInputStream(bytes)))
    }
}
