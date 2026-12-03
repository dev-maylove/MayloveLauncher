package com.maylove.launcher.notifications

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Jumlah notifikasi aktif per paket. Hanya angka; isi notifikasi tidak pernah dibaca atau disimpan. */
object NotificationCounts {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: StateFlow<Map<String, Int>> = _counts

    fun update(newCounts: Map<String, Int>) {
        _counts.value = newCounts
    }
}
