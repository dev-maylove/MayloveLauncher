package com.maylove.launcher.apps

import android.content.Context

/** Riwayat aplikasi yang dibuka dari launcher (terbaru di depan). Disimpan lokal, tanpa izin tambahan. */
class RecentAppsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): List<String> =
        prefs.getString(KEY, null)?.split('\n')?.filter { it.isNotBlank() }.orEmpty()

    fun record(packageName: String) {
        prefs.edit().putString(KEY, pushRecent(load(), packageName).joinToString("\n")).apply()
    }

    private companion object {
        const val PREFS = "recent_apps"
        const val KEY = "recent_order"
    }
}
