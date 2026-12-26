package com.maylove.launcher.settings

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationPrivacySettingsTest {
    @Test fun notificationPreviewIsOptInAndPersistsAcrossSettingsInstances() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("launcher_settings", 0)
        prefs.edit().remove("notification_preview").commit()
        try {
            assertFalse(LauncherSettings(context).notificationPreview)
            LauncherSettings(context).updateNotificationPreview(true)
            assertTrue(LauncherSettings(context).notificationPreview)
            LauncherSettings(context).updateNotificationPreview(false)
            assertFalse(LauncherSettings(context).notificationPreview)
        } finally {
            prefs.edit().remove("notification_preview").commit()
        }
    }
}
