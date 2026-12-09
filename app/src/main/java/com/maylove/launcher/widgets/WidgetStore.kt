package com.maylove.launcher.widgets

import android.content.Context

/**
 * AppWidgetHost tidak menyediakan API publik untuk mendaftar ID widget milik host,
 * jadi launcher harus menyimpan sendiri ID widget yang sudah selesai di-setup.
 */
class WidgetStore(context: Context) {
    private val prefs = context.getSharedPreferences("launcher_widgets", Context.MODE_PRIVATE)

    fun load(): List<Int> =
        prefs.getString(KEY, "").orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it > 0 }.distinct()

    fun add(id: Int) {
        val current = load()
        if (id !in current) save(current + id)
    }

    fun remove(id: Int) = save(load() - id)

    private fun save(ids: List<Int>) {
        prefs.edit().putString(KEY, ids.joinToString(",")).apply()
    }

    private companion object { const val KEY = "widget_ids" }
}
