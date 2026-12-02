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

    fun loadFavorites(): Set<String> =
        prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()

    fun toggleFavorite(packageName: String) {
        val updated = loadFavorites().toMutableSet()
        if (!updated.add(packageName)) updated.remove(packageName)
        prefs.edit().putStringSet("favorites", updated).apply()
    }
}
