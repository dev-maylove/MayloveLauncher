package com.maylove.launcher.widgets

import android.content.Context

/** Persistent registry for widget IDs allocated by this AppWidgetHost. */
class WidgetStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("launcher_widgets", Context.MODE_PRIVATE)

    fun load(): List<Int> = parseWidgetIds(prefs.getString(KEY, ""))

    fun add(id: Int): Boolean {
        if (id <= 0) return false
        val current = load()
        return if (id in current) true else save(current + id)
    }

    fun remove(id: Int): Boolean = save(load().filterNot { it == id })

    private fun save(ids: List<Int>): Boolean = prefs.edit()
        .putString(KEY, ids.filter { it > 0 }.distinct().joinToString(","))
        .commit()

    private companion object { const val KEY = "widget_ids" }
}

/** Pure parser kept separate so malformed persisted values can be regression-tested. */
internal fun parseWidgetIds(raw: String?): List<Int> = raw.orEmpty()
    .split(',')
    .mapNotNull { it.trim().toIntOrNull()?.takeIf { id -> id > 0 } }
    .distinct()
