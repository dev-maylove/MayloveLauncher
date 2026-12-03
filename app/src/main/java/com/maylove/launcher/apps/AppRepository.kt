package com.maylove.launcher.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build

class AppRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("launcher_preferences", Context.MODE_PRIVATE)

    @Suppress("DEPRECATION")
    fun loadApps(): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        // Flag 0: hanya komponen yang aktif (MATCH_ALL ikut memuat aplikasi yang dinonaktifkan).
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            pm.queryIntentActivities(intent, 0)
        }
        return resolved
            .mapNotNull { resolve ->
                val info = resolve.activityInfo.applicationInfo
                val label = resolve.loadLabel(pm).toString().trim()
                if (label.isBlank() || info.packageName == context.packageName) null
                else AppInfo(
                    label = label,
                    packageName = info.packageName,
                    isSystemApp = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                )
            }
            .distinctBy { it.packageName }
            .sortedWith { a, b -> a.label.compareTo(b.label, ignoreCase = true) }
    }

    /** Urutan favorit sesuai pilihan pengguna. Mengimpor data lama (Set tanpa urutan) bila ada. */
    fun loadFavoriteOrder(): List<String> {
        val stored = prefs.getString(KEY_ORDER, null)
        if (stored != null) return stored.split('\n').filter { it.isNotBlank() }
        return prefs.getStringSet(KEY_LEGACY, emptySet()).orEmpty().sorted()
    }

    /** Favorit berurutan (urutan = urutan tampil di home). */
    fun loadFavorites(): List<String> {
        val ordered = prefs.getString(KEY_ORDERED, null)
        if (ordered != null) return ordered.split('\n').filter { it.isNotBlank() }
        // Migrasi dari versi lama yang menyimpan StringSet tanpa urutan.
        return prefs.getStringSet("favorites", emptySet())?.sorted() ?: emptyList()
    }

    fun toggleFavorite(packageName: String) {
        val current = loadFavorites()
        saveFavorites(if (packageName in current) current - packageName else current + packageName)
    }

    fun moveFavorite(packageName: String, delta: Int) {
        val list = loadFavorites().toMutableList()
        val from = list.indexOf(packageName)
        val to = from + delta
        if (from < 0 || to !in list.indices) return
        list.removeAt(from)
        list.add(to, packageName)
        saveFavorites(list)
    }

    private fun saveFavorites(list: List<String>) {
        prefs.edit().putString(KEY_ORDERED, list.joinToString("\n")).apply()
    }

    private companion object { const val KEY_ORDERED = "favorites_ordered" }
}
