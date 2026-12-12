package com.maylove.launcher.notifications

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
        refresh()
        startMedia()
    }
    override fun onListenerDisconnected() {
        if (serviceInstance === this) serviceInstance = null
        NotificationCounts.update(emptyMap())
        HomeNotifications.update(emptyList())
        stopMedia()
    }
    override fun onNotificationPosted(sbn: StatusBarNotification?) = refresh()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()
    override fun onDestroy() {
        if (serviceInstance === this) serviceInstance = null
        stopMedia()
        super.onDestroy()
    }

    private fun refresh() {
        val active = try { activeNotifications } catch (_: SecurityException) { null } ?: return
        val visible = active.filter { !it.isOngoing && it.packageName != packageName }
        NotificationCounts.update(visible.groupingBy { it.packageName }.eachCount())
        val entries = visible.mapNotNull { sbn ->
            try {
                val extras = sbn.notification.extras
                val title = extras.getCharSequence("android.title")?.toString()?.trim().orEmpty()
                val message = extras.getCharSequence("android.bigText")?.toString()?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: extras.getCharSequence("android.text")?.toString()?.trim().orEmpty()
                val appName = try {
                    packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
                } catch (_: Exception) { sbn.packageName }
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
        val item = HomeNotifications.items.value.firstOrNull { it.key == key }
        try { item?.contentIntent?.send() } catch (_: Exception) { }
        dismissNotification(key)
    }
    fun dismissNotification(key: String) {
        HomeNotifications.remove(key)
        try { cancelNotification(key) } catch (_: Exception) { }
    }

    private fun startMedia() {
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

    companion object {
        @Volatile private var serviceInstance: LauncherNotificationListener? = null
        fun openFromHome(key: String) { serviceInstance?.openNotification(key) }
        fun dismissFromHome(key: String) { serviceInstance?.dismissNotification(key) }
    }
}
