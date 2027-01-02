package com.maylove.launcher.notifications

import android.os.Build
import android.app.Notification
import android.app.NotificationManager
import android.app.ActivityOptions
import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.maylove.launcher.media.NowPlaying

/** Menampilkan notifikasi aktif aplikasi di Home; isi hanya disimpan sementara di perangkat. */
class LauncherNotificationListener : NotificationListenerService() {
    private var sessionManager: MediaSessionManager? = null
    private var current: MediaController? = null
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers -> bind(controllers) }
    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = NowPlaying.refresh()
        override fun onMetadataChanged(metadata: MediaMetadata?) = NowPlaying.refresh()
        override fun onSessionDestroyed() = NowPlaying.refresh()
    }

    override fun onListenerConnected() {
        serviceInstance = this
        refreshNow()
        startMedia()
    }
    override fun onListenerDisconnected() {
        mainHandler.removeCallbacks(refreshRunnable)
        if (serviceInstance === this) serviceInstance = null
        NotificationCounts.update(emptyMap())
        HomeNotifications.update(emptyList())
        stopMedia()
    }
    // Notifikasi progres/unduhan/chat ramai memanggil callback ini puluhan kali per detik, dan tiap
    // refreshNow() melakukan panggilan binder activeNotifications. Gabungkan dalam jendela singkat.
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val refreshRunnable = Runnable { refreshNow() }

    private fun scheduleRefresh() {
        mainHandler.removeCallbacks(refreshRunnable)
        mainHandler.postDelayed(refreshRunnable, REFRESH_DEBOUNCE_MS)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        scheduleRefresh()
        if (sbn != null) try { popupIfAllowed(sbn) } catch (_: Exception) { }
    }

    private fun popupIfAllowed(sbn: StatusBarNotification) {
        val prefs = getSharedPreferences("launcher_settings", MODE_PRIVATE)
        if (!prefs.getBoolean("notification_popup", false)) return
        val n = sbn.notification
        if (sbn.isOngoing || sbn.packageName == packageName) return
        if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if (n.visibility == Notification.VISIBILITY_SECRET) return
        // Hormati notifikasi senyap dan mode Jangan Ganggu.
        val ranking = Ranking()
        if (!currentRanking.getRanking(sbn.key, ranking)) return
        if (ranking.importance < NotificationManager.IMPORTANCE_DEFAULT || !ranking.matchesInterruptionFilter()) return
        // Pembaruan notifikasi yang sama (mis. progres) tidak perlu muncul lagi.
        val now = android.os.SystemClock.elapsedRealtime()
        if (sbn.key == lastPopupKey && now - lastPopupAt < 10_000L) return
        lastPopupKey = sbn.key
        lastPopupAt = now
        val appName = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        } catch (_: Exception) { sbn.packageName }
        val preview = isPreviewEnabled()
        val title = if (preview) n.extras.getCharSequence("android.title")?.toString().orEmpty() else ""
        val text = if (preview) n.extras.getCharSequence("android.text")?.toString().orEmpty() else ""
        PopupOverlayService.post(
            if (title.isBlank()) appName else "$appName · $title", text, n.contentIntent
        )
    }

    private var lastPopupKey: String? = null
    private var lastPopupAt = 0L
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = scheduleRefresh()
    override fun onDestroy() {
        mainHandler.removeCallbacks(refreshRunnable)
        if (serviceInstance === this) serviceInstance = null
        stopMedia()
        super.onDestroy()
    }

    internal fun refreshNow() {
        // Service ini berjalan di proses launcher; exception yang lolos dari callback sistem
        // (mis. data notifikasi aneh dari aplikasi lain) akan mematikan launcher.
        try {
            refreshNowUnsafe()
        } catch (_: Exception) {
            NotificationCounts.update(emptyMap())
            HomeNotifications.update(emptyList())
        }
    }

    private fun refreshNowUnsafe() {
        val active = try { activeNotifications } catch (_: SecurityException) { null }
        if (active == null) {
            // Permission/service state may change between callbacks. Never leave stale previews visible.
            NotificationCounts.update(emptyMap())
            HomeNotifications.update(emptyList())
            return
        }
        val candidates = active.filter { !it.isOngoing && it.packageName != packageName }
        // Ringkasan grup yang sudah punya anak tidak dihitung dua kali.
        val childGroups = candidates
            .filter { (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 }
            .mapTo(HashSet()) { it.groupKey }
        val visible = candidates.filter {
            (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 || it.groupKey !in childGroups
        }
        NotificationCounts.update(visible.groupingBy { it.packageName }.eachCount())
        // Privacy-first default: keep package counts only. Read title/body only after explicit opt-in.
        val previewEnabled = isPreviewEnabled()
        // Satu nama aplikasi bisa muncul pada banyak notifikasi. Cache lokal per refresh
        // mencegah query PackageManager berulang untuk paket yang sama.
        val appNames = HashMap<String, String>()
        val entries = visible.mapNotNull { sbn ->
            try {
                val extras = sbn.notification.extras
                // Mode privat: judul dan isi tidak dibaca sama sekali.
                val title = if (previewEnabled) extras.getCharSequence("android.title")?.toString()?.trim().orEmpty() else ""
                val message = if (!previewEnabled) "" else extras.getCharSequence("android.bigText")?.toString()?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: extras.getCharSequence("android.text")?.toString()?.trim().orEmpty()
                val appName = appNames.getOrPut(sbn.packageName) {
                    try {
                        packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
                    } catch (_: Exception) { sbn.packageName }
                }
                if (previewEnabled && title.isBlank() && message.isBlank()) null else HomeNotification(
                    key = sbn.key, packageName = sbn.packageName, appName = appName,
                    title = if (previewEnabled) title.ifBlank { appName }
                        else com.maylove.launcher.ui.localizedUiText("New notification"),
                    message = message,
                    postedAt = sbn.postTime, contentIntent = sbn.notification.contentIntent
                )
            } catch (_: Exception) { null }
        }
        HomeNotifications.update(entries)
    }

    /** Ketuk notifikasi: buka tujuan aplikasi, lalu hapus sebagai notifikasi yang telah dibaca. */
    fun openNotification(key: String) {
        val item = HomeNotifications.items.value.firstOrNull { it.key == key } ?: return
        // Some notifications are informational and intentionally have no contentIntent.
        // Do not treat a tap as "read" by silently dismissing them from the system tray.
        val intent = item.contentIntent
        val sent = if (intent == null) false else try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                // Android 14+: pengirim harus mengizinkan activity dibuka dari PendingIntent.
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                intent.send(this, 0, null, null, null, null, options.toBundle())
            } else intent.send()
            true
        } catch (_: Exception) { false }
        // Keep the notification if it has no destination or Android rejects the launch.
        if (!canDismissAfterOpen(intent != null, sent)) return
        dismissNotification(key)
    }
    fun dismissNotification(key: String) {
        HomeNotifications.remove(key)
        try { cancelNotification(key) } catch (_: Exception) { }
    }

    private fun startMedia() {
        // Be defensive if Android reconnects the listener without a matching destroy callback.
        stopMedia()
        try {
            val manager = getSystemService(MediaSessionManager::class.java) ?: return
            sessionManager = manager
            val component = ComponentName(this, LauncherNotificationListener::class.java)
            manager.addOnActiveSessionsChangedListener(sessionsListener, component)
            bind(manager.getActiveSessions(component))
        } catch (_: SecurityException) { }
    }
    private fun stopMedia() {
        try { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) } catch (_: Exception) { }
        current?.unregisterCallback(callback)
        current = null
        sessionManager = null
        NowPlaying.setController(null)
    }
    private fun bind(controllers: List<MediaController>?) {
        current?.unregisterCallback(callback)
        val pick = controllers?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers?.firstOrNull()
        current = pick
        pick?.registerCallback(callback)
        NowPlaying.setController(pick)
    }

    // SharedPreferences sudah di-cache di memori oleh Android, jadi aman dibaca tiap refresh.
    private fun isPreviewEnabled(): Boolean = try {
        getSharedPreferences("launcher_settings", MODE_PRIVATE)
            .getBoolean("notification_preview", false)
    } catch (_: ClassCastException) {
        false
    }

    companion object {
        private const val REFRESH_DEBOUNCE_MS = 150L
        @Volatile private var serviceInstance: LauncherNotificationListener? = null
        fun openFromHome(key: String) { serviceInstance?.openNotification(key) }
        fun dismissFromHome(key: String) { serviceInstance?.dismissNotification(key) }
        fun refreshFromHome() { serviceInstance?.refreshNow() }

        /** Izin sudah ada tetapi Android belum menyambungkan service (mis. setelah update/crash). */
        fun ensureConnected(context: android.content.Context) {
            if (serviceInstance != null) return
            try {
                requestRebind(ComponentName(context, LauncherNotificationListener::class.java))
            } catch (_: Exception) { }
        }
    }
}
