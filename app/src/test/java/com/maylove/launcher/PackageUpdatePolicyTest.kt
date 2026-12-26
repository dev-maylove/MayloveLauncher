package com.maylove.launcher

import android.content.Intent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageUpdatePolicyTest {
    @Test
    fun package_update_does_not_prune_saved_launcher_data_during_removal_phase() {
        assertFalse(shouldPruneAfterPackageBroadcast(Intent.ACTION_PACKAGE_REMOVED, replacing = true))
    }

    @Test
    fun real_uninstall_prunes_saved_launcher_data() {
        assertTrue(shouldPruneAfterPackageBroadcast(Intent.ACTION_PACKAGE_REMOVED, replacing = false))
    }

    @Test
    fun add_change_and_replace_events_only_refresh_without_pruning() {
        assertFalse(shouldPruneAfterPackageBroadcast(Intent.ACTION_PACKAGE_ADDED, replacing = false))
        assertFalse(shouldPruneAfterPackageBroadcast(Intent.ACTION_PACKAGE_ADDED, replacing = true))
        assertFalse(shouldPruneAfterPackageBroadcast(Intent.ACTION_PACKAGE_CHANGED, replacing = false))
        assertFalse(shouldPruneAfterPackageBroadcast(Intent.ACTION_PACKAGE_REPLACED, replacing = false))
    }

    @Test
    fun unknown_or_missing_broadcast_does_not_prune_saved_data() {
        assertFalse(shouldPruneAfterPackageBroadcast(null, replacing = false))
        assertFalse(shouldPruneAfterPackageBroadcast("unknown", replacing = false))
    }
}
