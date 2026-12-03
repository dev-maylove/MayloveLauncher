package com.maylove.launcher.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Menghitung notifikasi aktif per aplikasi untuk titik penanda di launcher.
 * Hanya nama paket yang dihitung; judul/isi notifikasi tidak dibaca, disimpan, atau dikirim.
 * Aktif hanya setelah pengguna memberi akses di Settings Android.
 */
class LauncherNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() = refresh()

    override fun onListenerDisconnected() = NotificationCounts.update(emptyMap())

    override fun onNotificationPosted(sbn: StatusBarNotification?) = refresh()

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()

    private fun refresh() {
        val active: Array<StatusBarNotification>? = try {
            activeNotifications
        } catch (e: SecurityException) {
            null
        }
        if (active == null) return
        NotificationCounts.update(
            active.filter { !it.isOngoing }.groupingBy { it.packageName }.eachCount()
        )
    }
}
