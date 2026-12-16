package com.maylove.launcher.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build

class AppRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    @Suppress("DEPRECATION")
    fun loadApps(): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        // Flag 0 hanya memuat komponen aktif.
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            pm.queryIntentActivities(intent, 0)
        }

        val discovered = resolved
            .mapNotNull { resolve ->
                // Paket dapat dihapus ketika query sedang berlangsung; abaikan entri usang
                // alih-alih membatalkan seluruh refresh daftar aplikasi.
                val activity = resolve.activityInfo ?: return@mapNotNull null
                val info = activity.applicationInfo ?: return@mapNotNull null
                val label = runCatching { resolve.loadLabel(pm).toString().trim() }.getOrNull().orEmpty()
                if (label.isBlank() || info.packageName == context.packageName) null
                else AppInfo(
                    label = label,
                    packageName = info.packageName,
                    isSystemApp = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    activityName = activity.name
                )
            }
            .distinctBy { it.packageName }
            .sortedWith { a, b -> a.label.compareTo(b.label, ignoreCase = true) }
        return applyAppOrder(discovered, loadAppOrder())
    }

    /** Simpan urutan global aplikasi yang dipilih pengguna di App Drawer. */
    fun moveApp(packageName: String, delta: Int, visibleOrder: List<String>? = null) {
        // Query PackageManager hanya sekali; sebelumnya default argument dan body sama-sama
        // memanggil loadApps(), sehingga satu aksi memindahkan aplikasi melakukan dua query.
        val current = loadApps().map { it.packageName }
        // Gunakan urutan yang terlihat di drawer, tanpa menghilangkan paket tersembunyi.
        val visible = (visibleOrder ?: current).distinct().filter { it in current }
        if (packageName !in visible) return
        val moved = movePackageInOrder(visible, packageName, delta)
        if (moved == visible) return
        // Ganti hanya slot aplikasi yang terlihat; slot aplikasi tersembunyi tetap.
        val reordered = replaceVisibleOrder(current, moved)
        prefs.edit().putString(KEY_APP_ORDER, reordered.distinct().joinToString("\n")).apply()
    }

    private fun loadAppOrder(): List<String> = prefs.getString(KEY_APP_ORDER, null)
        ?.split('\n')?.filter { it.isNotBlank() }.orEmpty()

    /**
     * Membaca urutan favorit baru. Jika belum ada, impor format lama berupa StringSet.
     * StringSet lama tidak menyimpan urutan, sehingga diurutkan berdasarkan nama paket.
     */
    fun loadFavoriteOrder(): List<String> {
        val storedOrder = prefs.getString(KEY_ORDERED, null)
        if (storedOrder != null) {
            // File preferences may be edited/migrated externally; never expose duplicate
            // package names to the UI because that would render the same favorite twice.
            return storedOrder.split('\n').filter { it.isNotBlank() }.distinct()
        }
        // StringSet lama tidak memiliki urutan yang terjamin. Urutkan agar migrasi deterministik.
        return prefs.getStringSet(KEY_LEGACY, emptySet()).orEmpty().distinct().sorted()
    }

    /** Favorit dalam urutan tampilan yang dipilih pengguna. */
    fun loadFavorites(): List<String> = loadFavoriteOrder()

    fun toggleFavorite(packageName: String) {
        val current = loadFavorites()
        saveFavorites(if (packageName in current) current - packageName else current + packageName)
    }

    fun moveFavorite(packageName: String, delta: Int) {
        val stored = loadFavorites()
        // Posisi drag dihitung dari Favorit yang benar-benar tampil. Paket yang sudah
        // dihapus/uninstall tidak boleh menggeser indeks visual dan merusak target drop.
        val installedPackages = loadApps().mapTo(HashSet()) { it.packageName }
        val visible = stored.filter { it in installedPackages }
        val moved = movePackageInOrder(visible, packageName, delta)
        if (moved == visible) return
        // Pertahankan slot paket lama yang tidak sedang tampil, sambil mengurutkan
        // ulang hanya slot Favorit yang terlihat oleh pengguna.
        saveFavorites(replaceVisibleOrder(stored, moved))
    }

    /**
     * Hapus paket yang sudah tidak terpasang dari favorit, hidden, dan urutan drawer.
     * Dipanggil setelah broadcast PACKAGE_REMOVED / PACKAGE_CHANGED.
     */
    fun pruneUninstalled(installedPackages: Set<String> = loadApps().mapTo(HashSet()) { it.packageName }) {
        val favs = loadFavorites()
        val prunedFavs = favs.filter { it in installedPackages }
        if (prunedFavs.size != favs.size) saveFavorites(prunedFavs)

        val hidden = loadHidden()
        val prunedHidden = hidden.filter { it in installedPackages }.toSet()
        if (prunedHidden.size != hidden.size) {
            prefs.edit().putStringSet(KEY_HIDDEN, HashSet(prunedHidden)).apply()
        }

        val order = loadAppOrder()
        val prunedOrder = order.filter { it in installedPackages }
        if (prunedOrder.size != order.size) {
            prefs.edit().putString(KEY_APP_ORDER, prunedOrder.joinToString("\n")).apply()
        }
    }

    /** Aplikasi yang disembunyikan pengguna dari Home dan All Apps. */
    fun loadHidden(): Set<String> = prefs.getStringSet(KEY_HIDDEN, emptySet()).orEmpty().toSet()

    fun setHidden(packageName: String, hidden: Boolean) {
        val next = loadHidden().toMutableSet()
        if (hidden) next.add(packageName) else next.remove(packageName)
        // StringSet harus disimpan sebagai salinan baru, bukan objek yang dikembalikan getStringSet.
        prefs.edit().putStringSet(KEY_HIDDEN, next).apply()
    }

    private fun saveFavorites(list: List<String>) {
        prefs.edit().putString(KEY_ORDERED, list.filter { it.isNotBlank() }.distinct().joinToString("\n")).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "launcher_preferences"
        const val KEY_ORDERED = "favorites_ordered"
        const val KEY_LEGACY = "favorites"
        const val KEY_HIDDEN = "hidden_apps"
        const val KEY_APP_ORDER = "app_drawer_order"
    }
}
