package com.maylove.launcher.notifications

import android.os.Build
import android.app.Notification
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

    override fun onNotificationPosted(sbn: StatusBarNotification?) = scheduleRefresh()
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
            .filter { it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 }
            .mapTo(HashSet()) { it.groupKey }
        val visible = candidates.filter {
            it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 || it.groupKey !in childGroups
        }
        NotificationCounts.update(visible.groupingBy { it.packageName }.eachCount())
        // Privacy-first default: keep package counts only. Read title/body only after explicit opt-in.
        // Cache the preference for a short window so binder/SharedPreferences is not hit on every
        // debounced refresh when chat apps flood the tray.
        val previewEnabled = isPreviewEnabledCached()
        if (!previewEnabled) {
            HomeNotifications.update(emptyList())
            return
        }
        // Satu nama aplikasi bisa muncul pada banyak notifikasi. Cache lokal per refresh
        // mencegah query PackageManager berulang untuk paket yang sama.
        val appNames = HashMap<String, String>()
        val entries = visible.mapNotNull { sbn ->
            try {
                val extras = sbn.notification.extras
                val title = extras.getCharSequence("android.title")?.toString()?.trim().orEmpty()
                val message = extras.getCharSequence("android.bigText")?.toString()?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: extras.getCharSequence("android.text")?.toString()?.trim().orEmpty()
                val appName = appNames.getOrPut(sbn.packageName) {
                    try {
                        packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
                    } catch (_: Exception) { sbn.packageName }
                }
                if (title.isBlank() && message.isBlank()) null else HomeNotification(
                    key = sbn.key, packageName = sbn.packageName, appName = appName,
                    title = title.ifBlank { appName }, message = message,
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

    private fun isPreviewEnabledCached(): Boolean {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - previewPrefAt < PREVIEW_PREF_TTL_MS) return previewPrefValue
        val value = try {
            getSharedPreferences("launcher_settings", MODE_PRIVATE)
                .getBoolean("notification_preview", false)
        } catch (_: ClassCastException) {
            false
        }
        previewPrefValue = value
        previewPrefAt = now
        return value
    }

    companion object {
        private const val REFRESH_DEBOUNCE_MS = 150L
        private const val PREVIEW_PREF_TTL_MS = 5_000L
        @Volatile private var serviceInstance: LauncherNotificationListener? = null
        @Volatile private var previewPrefValue: Boolean = false
        @Volatile private var previewPrefAt: Long = 0L
        fun openFromHome(key: String) { serviceInstance?.openNotification(key) }
        fun dismissFromHome(key: String) { serviceInstance?.dismissNotification(key) }
        fun refreshFromHome() { serviceInstance?.refreshNow() }
    }
}
