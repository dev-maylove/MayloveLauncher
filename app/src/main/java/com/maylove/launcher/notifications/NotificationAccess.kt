package com.maylove.launcher.notifications

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.delay

/**
 * Whether the user has granted Notification Listener access to MaYlove.
 *
 * Uses both the public Compatibility API and a direct read of the secure
 * setting "enabled_notification_listeners". Some OEM builds update only one
 * of these immediately after the toggle is flipped, so either positive
 * signal is treated as granted.
 *
 * Note: Settings.Secure.ENABLED_NOTIFICATION_LISTENERS is @hide and is no
 * longer present in the public SDK (compileSdk 34+). Use the string key.
 */
object NotificationAccess {
    /** Secure settings key for the list of enabled notification listeners. */
    private const val ENABLED_NOTIFICATION_LISTENERS = "enabled_notification_listeners"

    /**
     * Selalu baca status terbaru. Tidak di-cache: cache membuat tombol tetap "Diberikan"
     * sesaat setelah izin dicabut.
     */
    fun isGranted(context: Context): Boolean = readGranted(context)

    /**
     * Re-check access several times after returning from the system Settings UI.
     * Some OEMs write the secure setting a few hundred milliseconds after the
     * activity result is delivered.
     */
    suspend fun settleGranted(
        context: Context,
        attempts: Int = 4,
        delayMs: Long = 350L
    ): Boolean {
        repeat(attempts.coerceAtLeast(1)) { index ->
            if (isGranted(context)) return true
            if (index < attempts - 1) delay(delayMs)
        }
        return isGranted(context)
    }

    private fun readGranted(context: Context): Boolean {
        val packageName = context.packageName
        if (NotificationManagerCompat.getEnabledListenerPackages(context).contains(packageName)) {
            return true
        }
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            ENABLED_NOTIFICATION_LISTENERS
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
