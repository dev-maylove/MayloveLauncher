package com.maylove.launcher.apps

import android.content.Context
import com.maylove.launcher.settings.newEntityId
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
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
 * The public methods are synchronous wrappers around DataStore for compatibility.
 * Call them from Dispatchers.IO, never directly during Compose composition or
 * from a main-thread click callback.
 */
class AppFolderStore(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.appFolderDataStore

    data class Folder(
        val id: String,
        val name: String,
        val packages: List<String>
    )

    init {
        migrateFromSharedPreferencesIfNeeded()
    }

    fun listFolders(): List<Folder> = runBlocking {
        dataStore.data.map { prefs ->
            decode(prefs[KEY_FOLDERS])
        }.first()
    }

    fun createFolder(name: String, initialPackages: List<String> = emptyList()): Folder {
        val folder = Folder(
            id = newEntityId("f"),
            name = name.trim().ifBlank { "Folder" }.take(32),
            packages = initialPackages.distinct()
        )
        mutate { folders ->
            val cleaned = folders.map { existing ->
                existing.copy(packages = existing.packages.filterNot { it in folder.packages })
            }.filter { it.packages.isNotEmpty() }
            cleaned + folder
        }
        return folder
    }

    fun renameFolder(id: String, name: String) {
        mutate { folders ->
            folders.map {
                if (it.id == id) it.copy(name = name.trim().ifBlank { it.name }.take(32)) else it
            }
        }
    }

    fun deleteFolder(id: String) {
        mutate { folders -> folders.filterNot { it.id == id } }
    }

    fun addToFolder(folderId: String, packageName: String) {
        mutate { current ->
            // A stale dialog must not remove the app from its current folder if the target
            // folder was deleted before the user confirmed the action.
            if (current.none { it.id == folderId }) return@mutate current
            current.map { folder ->
                val without = folder.packages.filterNot { it == packageName }
                if (folder.id == folderId) folder.copy(packages = (without + packageName).distinct())
                else folder.copy(packages = without)
            }.filter { it.packages.isNotEmpty() }
        }
    }

    fun removeFromFolder(folderId: String, packageName: String) {
        mutate { folders ->
            folders
                .map { folder ->
                    if (folder.id == folderId) {
                        folder.copy(packages = folder.packages.filterNot { it == packageName })
                    } else folder
                }
                .filter { it.packages.isNotEmpty() }
        }
    }

    fun folderIdForPackage(packageName: String): String? =
        listFolders().firstOrNull { packageName in it.packages }?.id

    /** Remove uninstalled packages from folders and discard folders that become empty. */
    fun pruneUninstalled(installedPackages: Set<String>) {
        mutate { folders -> pruneFolders(folders, installedPackages) }
    }

    /** Replace the entire folder list (used by backup restore). */
    fun replaceAll(folders: List<Folder>) {
        persist(folders)
    }

    /**
     * Read-modify-write dalam satu transaksi DataStore. Sebelumnya setiap operasi membaca daftar
     * lalu menulisnya di transaksi terpisah, sehingga prune dari refresh aplikasi dan aksi pengguna
     * yang berjalan bersamaan bisa saling menimpa.
     */
    private fun mutate(transform: (List<Folder>) -> List<Folder>) {
        runBlocking {
            dataStore.edit { prefs ->
                prefs[KEY_FOLDERS] = encode(transform(decode(prefs[KEY_FOLDERS])))
            }
        }
    }

    private fun persist(folders: List<Folder>) {
        val encoded = encode(folders)
        runBlocking {
            dataStore.edit { it[KEY_FOLDERS] = encoded }
        }
    }

    private fun migrateFromSharedPreferencesIfNeeded() {
        runBlocking {
            val current = dataStore.data.first()[KEY_FOLDERS]
            if (!current.isNullOrBlank()) return@runBlocking
            val legacy = appContext
                .getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
                .getString(LEGACY_KEY, null)
            if (legacy.isNullOrBlank()) return@runBlocking
            dataStore.edit { it[KEY_FOLDERS] = legacy }
            appContext.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(LEGACY_KEY)
                .apply()
        }
    }

    companion object {
        private val KEY_FOLDERS = stringPreferencesKey("folders_json")
        private const val LEGACY_PREFS = "launcher_preferences"
        private const val LEGACY_KEY = "app_folders_v1"

        internal fun pruneFolders(folders: List<Folder>, installedPackages: Set<String>): List<Folder> =
            folders.map { folder ->
                folder.copy(packages = folder.packages.filter { it in installedPackages })
            }.filter { it.packages.isNotEmpty() }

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
