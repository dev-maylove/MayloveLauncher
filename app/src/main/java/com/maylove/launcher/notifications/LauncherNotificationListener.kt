package com.maylove.launcher.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Kerangka listener opsional (belum ada fungsinya). Tidak menyimpan atau mengirim
 * konten notifikasi. Pengguna harus mengaktifkannya sendiri di Settings Android.
 */
class LauncherNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // Integrasikan badge/notifikasi lokal di sini bila dibutuhkan.
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // Bersihkan badge lokal bila implementasi badge ditambahkan.
    }
}
