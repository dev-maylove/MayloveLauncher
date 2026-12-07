package com.maylove.launcher.apps

import android.content.Context

/** Riwayat aplikasi yang dibuka dari launcher (terbaru di depan). Disimpan lokal, tanpa izin tambahan. */
class RecentAppsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): List<String> =
        prefs.getString(KEY, null)?.split('\n')?.filter { it.isNotBlank() }.orEmpty()

    fun record(packageName: String) {
        val normalized = packageName.trim()
        if (normalized.isEmpty()) return
        prefs.edit().putString(KEY, pushRecent(load(), normalized).joinToString("\n")).apply()
    }

    private companion object {
        const val PREFS = "recent_apps"
        const val KEY = "recent_order"
        const val MAX_RECENT = 30
    }
}

/** Tambahkan paket ke urutan Recent: terbaru di depan, tanpa duplikasi atau entri kosong. */
private fun pushRecent(current: List<String>, packageName: String): List<String> {
    val normalized = packageName.trim()
    if (normalized.isEmpty()) return current.filter { it.isNotBlank() }.distinct().take(30)
    return buildList {
        add(normalized)
        current.asSequence()
            .map(String::trim)
            .filter { it.isNotEmpty() && it != normalized }
            .distinct()
            .take(29)
            .forEach(::add)
    }
}
