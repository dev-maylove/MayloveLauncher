package com.maylove.launcher.apps

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight app folders stored in SharedPreferences.
 *
 * Folders are a list of named groups of package names. Membership is exclusive:
 * an app belongs to at most one folder.
 */
class AppFolderStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    data class Folder(
        val id: String,
        val name: String,
        val packages: List<String>
    )

    fun listFolders(): List<Folder> = decode(prefs.getString(KEY, null))

    fun createFolder(name: String, initialPackages: List<String> = emptyList()): Folder {
        val folders = listFolders().toMutableList()
        val folder = Folder(
            id = "f_${System.currentTimeMillis()}",
            name = name.trim().ifBlank { "Folder" }.take(32),
            packages = initialPackages.distinct()
        )
        // Remove packages from other folders so membership stays exclusive.
        val cleaned = folders.map { existing ->
            existing.copy(packages = existing.packages.filterNot { it in folder.packages })
        }.filter { it.packages.isNotEmpty() || it.id == folder.id }
        val next = cleaned + folder
        persist(next)
        return folder
    }

    fun renameFolder(id: String, name: String) {
        val next = listFolders().map {
            if (it.id == id) it.copy(name = name.trim().ifBlank { it.name }.take(32)) else it
        }
        persist(next)
    }

    fun deleteFolder(id: String) {
        persist(listFolders().filterNot { it.id == id })
    }

    fun addToFolder(folderId: String, packageName: String) {
        val folders = listFolders().map { folder ->
            val without = folder.packages.filterNot { it == packageName }
            if (folder.id == folderId) folder.copy(packages = (without + packageName).distinct())
            else folder.copy(packages = without)
        }
        persist(folders.filter { it.packages.isNotEmpty() })
    }

    fun removeFromFolder(folderId: String, packageName: String) {
        val folders = listFolders().map { folder ->
            if (folder.id == folderId) folder.copy(packages = folder.packages.filterNot { it == packageName })
            else folder
        }
        persist(folders.filter { it.packages.isNotEmpty() })
    }

    fun folderIdForPackage(packageName: String): String? =
        listFolders().firstOrNull { packageName in it.packages }?.id

    private fun persist(folders: List<Folder>) {
        prefs.edit().putString(KEY, encode(folders)).apply()
    }

    companion object {
        private const val PREFS = "launcher_preferences"
        private const val KEY = "app_folders_v1"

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
