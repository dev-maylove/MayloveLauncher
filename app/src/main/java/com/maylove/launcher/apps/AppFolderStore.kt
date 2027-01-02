package com.maylove.launcher.apps

import android.content.Context
import com.maylove.launcher.settings.newEntityId
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.appFolderDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "maylove_app_folders"
)

/**
 * App folders backed by DataStore Preferences.
 *
 * One-time migration copies legacy SharedPreferences (`launcher_preferences` /
 * `app_folders_v1`) into DataStore, then clears the old key.
 *
 * All persistence operations are suspending and execute on Dispatchers.IO.
 * DataStore edit provides atomic read-modify-write transactions.
 */
class AppFolderStore(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.appFolderDataStore

    data class Folder(
        val id: String,
        val name: String,
        val packages: List<String>
    )

    private suspend fun ensureMigrated() {
        if (migrationComplete) return
        migrationMutex.withLock {
            if (migrationComplete) return
            withContext(Dispatchers.IO) { migrateFromSharedPreferencesIfNeeded() }
            migrationComplete = true
        }
    }

    suspend fun listFolders(): List<Folder> {
        ensureMigrated()
        return withContext(Dispatchers.IO) {
        dataStore.data.map { prefs ->
            decode(prefs[KEY_FOLDERS])
        }.first()
        }
    }

    suspend fun createFolder(name: String, initialPackages: List<String> = emptyList()): Folder {
        val folder = Folder(
            id = newEntityId("f"),
            name = name.trim().ifBlank { "Folder" }.take(32),
            packages = initialPackages.distinct()
        )
        mutate { folders ->
            removePackages(folders) { it in folder.packages } + folder
        }
        return folder
    }

    suspend fun renameFolder(id: String, name: String) {
        mutate { folders ->
            folders.map {
                if (it.id == id) it.copy(name = name.trim().ifBlank { it.name }.take(32)) else it
            }
        }
    }

    suspend fun deleteFolder(id: String) {
        mutate { folders -> folders.filterNot { it.id == id } }
    }

    suspend fun addToFolder(folderId: String, packageName: String) {
        mutate { current ->
            // A stale dialog must not remove the app from its current folder if the target
            // folder was deleted before the user confirmed the action.
            if (current.none { it.id == folderId }) return@mutate current
            current.mapNotNull { folder ->
                val without = folder.packages.filterNot { it == packageName }
                when {
                    folder.id == folderId -> folder.copy(packages = (without + packageName).distinct())
                    // Buang hanya folder yang menjadi kosong karena pemindahan ini.
                    without.isEmpty() && folder.packages.isNotEmpty() -> null
                    else -> folder.copy(packages = without)
                }
            }
        }
    }

    suspend fun removeFromFolder(folderId: String, packageName: String) {
        mutate { folders ->
            folders.mapNotNull { folder ->
                if (folder.id != folderId) return@mapNotNull folder
                removePackages(listOf(folder)) { it == packageName }.firstOrNull()
            }
        }
    }

    suspend fun folderIdForPackage(packageName: String): String? =
        listFolders().firstOrNull { packageName in it.packages }?.id

    /** Remove uninstalled packages from folders and discard folders that become empty. */
    suspend fun pruneUninstalled(installedPackages: Set<String>) {
        mutate { folders -> pruneFolders(folders, installedPackages) }
    }

    /** Buang hanya paket yang benar-benar di-uninstall. */
    suspend fun pruneRemoved(removed: Set<String>) {
        mutate { folders -> removePackages(folders) { it in removed } }
    }

    /** Replace the entire folder list (used by backup restore). */
    suspend fun replaceAll(folders: List<Folder>) {
        persist(folders)
    }

    /**
     * Read-modify-write dalam satu transaksi DataStore. Sebelumnya setiap operasi membaca daftar
     * lalu menulisnya di transaksi terpisah, sehingga prune dari refresh aplikasi dan aksi pengguna
     * yang berjalan bersamaan bisa saling menimpa.
     */
    private suspend fun mutate(transform: (List<Folder>) -> List<Folder>) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            dataStore.edit { prefs ->
                prefs[KEY_FOLDERS] = encode(transform(decode(prefs[KEY_FOLDERS])))
            }
        }
    }

    private suspend fun persist(folders: List<Folder>) {
        ensureMigrated()
        val encoded = encode(folders)
        withContext(Dispatchers.IO) { dataStore.edit { it[KEY_FOLDERS] = encoded } }
    }

    private suspend fun migrateFromSharedPreferencesIfNeeded() {
        val current = dataStore.data.first()[KEY_FOLDERS]
        if (!current.isNullOrBlank()) return
        val legacy = appContext.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
            .getString(LEGACY_KEY, null)
        if (legacy.isNullOrBlank()) return
        dataStore.edit { it[KEY_FOLDERS] = legacy }
        appContext.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
            .edit().remove(LEGACY_KEY).apply()
    }

    companion object {
        // Shared across store instances so simultaneous Activity/backup access cannot race migration.
        private val migrationMutex = Mutex()
        @Volatile private var migrationComplete = false
        private val KEY_FOLDERS = stringPreferencesKey("folders_json")
        private const val LEGACY_PREFS = "launcher_preferences"
        private const val LEGACY_KEY = "app_folders_v1"

        internal fun pruneFolders(folders: List<Folder>, installedPackages: Set<String>): List<Folder> =
            removePackages(folders) { it !in installedPackages }

        /**
         * Hapus paket dari folder. Folder dibuang hanya bila menjadi kosong akibat penghapusan ini;
         * folder baru yang memang masih kosong dipertahankan.
         */
        internal fun removePackages(folders: List<Folder>, remove: (String) -> Boolean): List<Folder> =
            folders.mapNotNull { folder ->
                val kept = folder.packages.filterNot(remove)
                if (kept.isEmpty() && folder.packages.isNotEmpty()) null else folder.copy(packages = kept)
            }

        internal fun encode(folders: List<Folder>): String {
            val array = JSONArray()
            folders.forEach { folder ->
                array.put(
                    JSONObject()
                        .put("id", folder.id)
                        .put("name", folder.name)
                        .put("packages", JSONArray(folder.packages))
                )
            }
            return array.toString()
        }

        internal fun decode(raw: String?): List<Folder> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val id = obj.optString("id")
                        if (id.isBlank()) continue
                        val name = obj.optString("name").ifBlank { "Folder" }
                        val packagesJson = obj.optJSONArray("packages") ?: JSONArray()
                        val packages = buildList {
                            for (j in 0 until packagesJson.length()) {
                                val pkg = packagesJson.optString(j)
                                if (pkg.isNotBlank()) add(pkg)
                            }
                        }
                        add(Folder(id = id, name = name, packages = packages))
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
