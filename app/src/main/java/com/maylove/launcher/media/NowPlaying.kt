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
    data class Info(
        val title: String,
        val artist: String,
        val playing: Boolean,
        val packageName: String,
        val canPrevious: Boolean = true,
        val canNext: Boolean = true,
        val canToggle: Boolean = true
    )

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
        val playback = try { c.playbackState } catch (_: Exception) { null }
        val state = playback?.state
        val actions = playback?.actions ?: 0L
        _info.value = Info(
            title = title,
            artist = artist,
            playing = state == PlaybackState.STATE_PLAYING,
            packageName = c.packageName,
            canPrevious = (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L,
            canNext = (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L,
            canToggle = (actions and (PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE)) != 0L
        )
    }

    fun togglePlay() {
        val c = controller ?: return
        try {
            val state = c.playbackState
            val actions = state?.actions ?: 0L
            if (state?.state == PlaybackState.STATE_PLAYING) {
                if ((actions and PlaybackState.ACTION_PAUSE) != 0L || (actions and PlaybackState.ACTION_PLAY_PAUSE) != 0L) {
                    c.transportControls.pause()
                }
            } else if ((actions and PlaybackState.ACTION_PLAY) != 0L || (actions and PlaybackState.ACTION_PLAY_PAUSE) != 0L) {
                c.transportControls.play()
            }
        } catch (_: Exception) { }
    }

    fun next() {
        try {
            val c = controller ?: return
            if (((c.playbackState?.actions ?: 0L) and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L) {
                c.transportControls.skipToNext()
            }
        } catch (_: Exception) { }
    }

    fun previous() {
        try {
            val c = controller ?: return
            if (((c.playbackState?.actions ?: 0L) and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L) {
                c.transportControls.skipToPrevious()
            }
        } catch (_: Exception) { }
    }
}
