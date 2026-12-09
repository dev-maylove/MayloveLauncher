package com.maylove.launcher.notifications

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.maylove.launcher.media.NowPlaying

/**
 * Menghitung notifikasi aktif per aplikasi untuk titik penanda di launcher, dan (opsional, hanya
 * jika Media Player diaktifkan) mengikuti sesi media untuk kartu "sedang diputar".
 * Judul/isi notifikasi tidak dibaca, disimpan, atau dikirim ke mana pun.
 * Aktif hanya setelah pengguna memberi akses di Settings Android.
 */
class LauncherNotificationListener : NotificationListenerService() {
    private var sessionManager: MediaSessionManager? = null
    private var current: MediaController? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bind(controllers)
    }

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = NowPlaying.refresh()
        override fun onMetadataChanged(metadata: MediaMetadata?) = NowPlaying.refresh()
        override fun onSessionDestroyed() = NowPlaying.refresh()
    }

    override fun onListenerConnected() {
        refresh()
        startMedia()
    }

    override fun onListenerDisconnected() {
        NotificationCounts.update(emptyMap())
        stopMedia()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = refresh()

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()

    override fun onDestroy() {
        stopMedia()
        super.onDestroy()
    }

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

    private fun startMedia() {
        try {
            val manager = getSystemService(MediaSessionManager::class.java) ?: return
            sessionManager = manager
            val component = ComponentName(this, LauncherNotificationListener::class.java)
            manager.addOnActiveSessionsChangedListener(sessionsListener, component)
            bind(manager.getActiveSessions(component))
        } catch (_: SecurityException) {
            // Akses notifikasi belum diberikan.
        }
    }

    private fun stopMedia() {
        try { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) } catch (_: Exception) { }
        runCatching { current?.unregisterCallback(callback) }
        current = null
        sessionManager = null
        NowPlaying.setController(null)
    }

    private fun bind(controllers: List<MediaController>?) {
        runCatching { current?.unregisterCallback(callback) }
        val pick = controllers?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers?.firstOrNull()
        current = pick
        runCatching { pick?.registerCallback(callback) }
        NowPlaying.setController(pick)
    }
}
