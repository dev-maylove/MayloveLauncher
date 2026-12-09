package com.maylove.launcher.backup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSchemaTest {
    @Test
    fun accepts_known_preferences_with_their_expected_types() {
        assertTrue(BackupManager.supportsEntry("launcher_preferences", "hidden_apps", "set"))
        assertTrue(BackupManager.supportsEntry("launcher_settings", "drawer_tile_scale", "f"))
        assertTrue(BackupManager.supportsEntry("launcher_settings", "quick_lock", "b"))
    }

    @Test
    fun rejects_unknown_keys_and_type_confusion() {
        assertFalse(BackupManager.supportsEntry("launcher_preferences", "hidden_apps", "s"))
        assertFalse(BackupManager.supportsEntry("launcher_preferences", "not_a_setting", "b"))
        assertFalse(BackupManager.supportsEntry("unknown_file", "hidden_apps", "set"))
    }
}
