package com.maylove.launcher.widgets

import android.content.Context

/**
 * AppWidgetHost tidak menyediakan API publik untuk mendaftar ID widget milik host,
 * jadi launcher harus menyimpan sendiri ID widget yang sudah selesai di-setup.
 */
class WidgetStore(context: Context) {
    private val prefs = context.getSharedPreferences("launcher_widgets", Context.MODE_PRIVATE)

    @Synchronized
    fun load(): List<Int> = parseWidgetIds(prefs.getString(KEY, ""))

    @Synchronized
    fun add(id: Int): Boolean {
        if (id <= 0) return false
        val current = load()
        return id in current || save(current + id)
    }

    @Synchronized
    fun remove(id: Int): Boolean = save(load() - id)

    // apply(): nilai langsung terlihat di memori dan ditulis ke disk di thread latar. commit() dulu
    // memblokir main thread (dipanggil dari callback Activity) hanya untuk berkas beberapa byte.
    @Synchronized
    private fun save(ids: List<Int>): Boolean {
        // Normalisasi sebelum persist: tidak ada ID invalid atau duplikat meskipun pemanggil
        // berasal dari callback lifecycle yang berbeda. apply() menjaga main thread tetap bebas.
        val normalized = ids.filter { it > 0 }.distinct()
        prefs.edit().putString(KEY, normalized.joinToString(",")).apply()
        return true
    }

    private companion object { const val KEY = "widget_ids" }
}

/**
 * Membaca daftar ID widget tersimpan ("1,2,3"). Entri bukan angka, kosong, nol/negatif, atau ganda
 * diabaikan agar data rusak tidak membuat widget host gagal.
 */
fun parseWidgetIds(raw: String?): List<Int> =
    raw.orEmpty()
        .split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it > 0 }
        .distinct()
