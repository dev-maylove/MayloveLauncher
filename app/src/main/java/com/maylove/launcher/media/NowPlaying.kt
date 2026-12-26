package com.maylove.launcher.media

import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Lagu yang sedang diputar, hanya di memori. Metadata dibaca HANYA jika pengguna mengaktifkan
 * Media Player; selain itu [info] selalu null dan tidak ada judul/artis yang disentuh.
 */
object NowPlaying {
    data class Info(val title: String, val artist: String, val playing: Boolean, val packageName: String)

    private val _info = MutableStateFlow<Info?>(null)
    val info: StateFlow<Info?> = _info

    @Volatile private var controller: MediaController? = null
    @Volatile private var enabled = false

    fun setEnabled(value: Boolean) {
        enabled = value
        refresh()
    }

    fun setController(value: MediaController?) {
        controller = value
        refresh()
    }

    fun refresh() {
        try {
            refreshUnsafe()
        } catch (_: Exception) {
            _info.value = null
        }
    }

    private fun refreshUnsafe() {
        val c = controller
        if (!enabled || c == null) {
            _info.value = null
            return
        }
        val meta = try { c.metadata } catch (_: Exception) { null }
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
        if (title.isNullOrBlank()) {
            _info.value = null
            return
        }
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val state = try { c.playbackState?.state } catch (_: Exception) { null }
        _info.value = Info(title, artist, state == PlaybackState.STATE_PLAYING, c.packageName)
    }

    fun togglePlay() {
        val c = controller ?: return
        try {
            if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
            else c.transportControls.play()
        } catch (_: Exception) {
        }
    }

    fun next() {
        try { controller?.transportControls?.skipToNext() } catch (_: Exception) { }
    }

    fun previous() {
        try { controller?.transportControls?.skipToPrevious() } catch (_: Exception) { }
    }
}
