package com.maylove.launcher.notifications

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/**
 * Whether the user has granted Notification Listener access to MaYlove.
 *
 * Uses both the public Compatibility API and a direct read of
 * Settings.Secure.ENABLED_NOTIFICATION_LISTENERS. Some OEM builds update only
 * one of these immediately after the toggle is flipped, so either positive
 * signal is treated as granted.
 */
object NotificationAccess {
    fun isGranted(context: Context): Boolean {
        val packageName = context.packageName
        if (NotificationManagerCompat.getEnabledListenerPackages(context).contains(packageName)) {
            return true
        }
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_NOTIFICATION_LISTENERS
        ).orEmpty()
        if (enabled.isEmpty()) return false

        val expected = ComponentName(context, LauncherNotificationListener::class.java)
        return enabled.split(':').any { entry ->
            val component = ComponentName.unflattenFromString(entry.trim()) ?: return@any false
            component == expected ||
                (component.packageName == packageName &&
                    component.className.endsWith("LauncherNotificationListener"))
        }
    }
}
