package com.maylove.launcher.notifications

import android.app.PendingIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Ringkasan jumlah notifikasi aktif per aplikasi. */
object NotificationCounts {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: StateFlow<Map<String, Int>> = _counts
    fun update(newCounts: Map<String, Int>) { _counts.value = newCounts }
}

data class HomeNotification(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val message: String,
    val postedAt: Long,
    val contentIntent: PendingIntent?
)

/** Notifikasi aktif untuk Home; hanya disimpan sementara di memori perangkat. */
object HomeNotifications {
    /** Cap so flood of chat notifications does not hold hundreds of rows + PendingIntents. */
    private const val MAX_ITEMS = 12
    private val _items = MutableStateFlow<List<HomeNotification>>(emptyList())
    val items: StateFlow<List<HomeNotification>> = _items
    fun update(items: List<HomeNotification>) {
        _items.value = items.sortedByDescending { it.postedAt }.take(MAX_ITEMS)
    }
    fun remove(key: String) { _items.value = _items.value.filterNot { it.key == key } }
}

/** A notification is considered read only after its destination was successfully opened. */
internal fun canDismissAfterOpen(contentIntentExists: Boolean, openSucceeded: Boolean): Boolean =
    contentIntentExists && openSucceeded
