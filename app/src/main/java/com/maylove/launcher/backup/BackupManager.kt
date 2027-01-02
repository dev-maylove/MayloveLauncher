package com.maylove.launcher.backup

import android.content.Context
import android.content.SharedPreferences
import java.io.ByteArrayOutputStream
import java.io.InputStream
import org.json.JSONArray
import org.json.JSONObject

/**
 * Cadangan pengaturan, favorit, aplikasi tersembunyi, dan tema ke satu berkas JSON.
 * ID widget sengaja tidak ikut: hanya valid di perangkat asalnya.
 */
object BackupManager {
    private const val APP_ID = "maylove-launcher"
    private const val FORMAT_VERSION = 2
    /** Oldest backup format still accepted on import. */
    private const val MIN_SUPPORTED_VERSION = 1
    private const val MAX_BACKUP_BYTES = 4 * 1024 * 1024
    private const val MAX_ENTRIES = 5_000
    private const val MAX_KEY_LENGTH = 256
    private const val MAX_STRING_LENGTH = 16_384
    private const val MAX_SET_ITEMS = 500
    private const val MAX_FLOAT_ABS = 1_000_000f
    private val FILES = listOf("launcher_settings", "launcher_preferences")

    /** Tipe SharedPreferences yang aman diekspor dan dapat dipulihkan. */
    fun supportsEntry(value: Any?): Boolean = when (value) {
        is Boolean, is Int, is Long -> true
        is String -> value.length <= MAX_STRING_LENGTH
        is Float -> value.isFinite() && kotlin.math.abs(value) <= MAX_FLOAT_ABS
        is Set<*> -> value.size <= MAX_SET_ITEMS && value.all { it is String && it.length <= MAX_STRING_LENGTH }
        else -> false
    }

    suspend fun export(context: Context): String {
        val data = JSONObject()
        var entryCount = 0
        var estimatedBytes = 128
        for (name in FILES) {
            val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val file = JSONObject()
            for ((key, value) in prefs.all) {
                if (key.length > MAX_KEY_LENGTH || !isPortableBackupKey(name, key) || !supportsEntry(value)) continue
                if (entryCount >= MAX_ENTRIES) {
                    throw IllegalStateException("Jumlah pengaturan melebihi batas cadangan")
                }
                val entry = JSONObject()
                when (value) {
                    is Boolean -> entry.put("t", "b").put("v", value)
                    is Int -> entry.put("t", "i").put("v", value)
                    is Long -> entry.put("t", "l").put("v", value)
                    is Float -> entry.put("t", "f").put("v", value.toDouble())
                    is String -> entry.put("t", "s").put("v", value)
                    is Set<*> -> entry.put("t", "set").put("v", JSONArray(value.toList()))
                }
                // Batasi pertumbuhan sebelum membangun seluruh JSON di memori.
                estimatedBytes += JSONObject.quote(key).toByteArray(Charsets.UTF_8).size +
                    entry.toString().toByteArray(Charsets.UTF_8).size + 16
                if (estimatedBytes > MAX_BACKUP_BYTES) {
                    throw IllegalStateException("Ukuran cadangan melebihi batas 4 MB")
                }
                file.put(key, entry)
                entryCount++
            }
            data.put(name, file)
        }
        // App folders live in DataStore; include them in the backup. Do not silently
        // omit them if the read fails, otherwise a successful backup would be incomplete.
        val foldersJson = com.maylove.launcher.apps.AppFolderStore.encode(
            com.maylove.launcher.apps.AppFolderStore(context).listFolders()
        )
        data.put(
            "app_folders",
            JSONObject()
                .put("t", "s")
                .put("v", foldersJson)
        )

        val result = JSONObject()
            .put("app", APP_ID)
            .put("version", FORMAT_VERSION)
            .put("data", data)
            .toString(2)
        if (result.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
            throw IllegalStateException("Ukuran cadangan melebihi batas 4 MB")
        }
        return result
    }

    /** Membaca file cadangan dengan batas ukuran sebelum mengalokasikan seluruh isinya. */
    fun readBackupText(input: InputStream): String? {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) {
                val single = input.read()
                if (single < 0) break
                total++
                if (total > MAX_BACKUP_BYTES) return null
                output.write(single)
                continue
            }
            total += count
            if (total > MAX_BACKUP_BYTES) return null
            output.write(buffer, 0, count)
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private data class Op(val file: String, val key: String, val value: Any?)

    /** Values that are installation/device-specific and must not travel in a backup. */
    internal fun isPortableBackupKey(file: String, key: String): Boolean =
        !(file == "launcher_settings" && key in NON_PORTABLE_SETTINGS_KEYS)

    private const val KEY_CUSTOM_WALLPAPER_URI = "custom_wallpaper_uri"
    private val NON_PORTABLE_SETTINGS_KEYS = setOf(
        "accepted_terms_version",
        KEY_CUSTOM_WALLPAPER_URI
    )

    /**
     * Validasi dilakukan sebelum SharedPreferences disentuh. Restore hanya menimpa key yang
     * tercantum di backup, sehingga key baru pada versi aplikasi yang lebih baru tetap aman.
     * Jika commit salah satu file gagal, snapshot kedua file dikembalikan.
     */
    suspend fun import(context: Context, text: String): Boolean {
        if (text.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) return false

        val ops = mutableListOf<Op>()
        val presentFiles = mutableSetOf<String>()
        var foldersPayload: String? = null
        try {
            val root = JSONObject(text)
            if (root.optString("app") != APP_ID) return false
            val version = root.optInt("version", -1)
            if (version < MIN_SUPPORTED_VERSION || version > FORMAT_VERSION) return false
            val data = root.getJSONObject("data")
            if (data.has("app_folders")) {
                // Data folder rusak/kosong harus menolak restore, bukan menimpa folder dengan daftar kosong.
                val raw = data.getJSONObject("app_folders").getString("v")
                JSONArray(raw)
                foldersPayload = raw
            }

            for (name in FILES) {
                if (!data.has(name)) continue
                val file = data.optJSONObject(name) ?: return false
                presentFiles.add(name)
                val keys = file.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (key.isBlank() || key.length > MAX_KEY_LENGTH) return false
                    // Terms consent is local to the installation. A custom content URI
                    // is not portable to another device and is cleared during restore.
                    if (!isPortableBackupKey(name, key)) continue
                    if (ops.size >= MAX_ENTRIES) return false
                    val entry = file.getJSONObject(key)
                    val value: Any = when (val type = entry.getString("t")) {
                        "b" -> entry.getBoolean("v")
                        "i" -> entry.getInt("v")
                        "l" -> entry.getLong("v")
                        "f" -> {
                            val number = entry.getDouble("v")
                            if (!number.isFinite() || kotlin.math.abs(number) > MAX_FLOAT_ABS) return false
                            number.toFloat()
                        }
                        "s" -> {
                            val stringValue = entry.getString("v")
                            if (stringValue.length > MAX_STRING_LENGTH) return false
                            stringValue
                        }
                        "set" -> {
                            val array = entry.getJSONArray("v")
                            if (array.length() > MAX_SET_ITEMS) return false
                            val values = mutableSetOf<String>()
                            for (index in 0 until array.length()) {
                                val item = array.getString(index)
                                if (item.length > MAX_STRING_LENGTH) return false
                                values.add(item)
                            }
                            values
                        }
                        else -> throw IllegalArgumentException("tipe tidak dikenal: $type")
                    }
                    ops.add(Op(name, key, value))
                }
                if (name == "launcher_settings") {
                    // Avoid retaining a stale custom wallpaper URI from the destination device.
                    ops.add(Op(name, KEY_CUSTOM_WALLPAPER_URI, null))
                }
            }
            if (presentFiles.isEmpty()) return false
        } catch (_: Exception) {
            return false
        }

        val preferences = presentFiles.associateWith { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE)
        }
        val snapshots = preferences.mapValues { (_, prefs) -> prefs.all.toMap() }
        // Jangan timpa nilai yang sudah ada dengan tipe berbeda: pembacaan berikutnya
        // (getInt/getBoolean/...) akan melempar ClassCastException dan membuat launcher crash.
        val applied = ops.filter { op ->
            op.value == null || isCompatibleType(snapshots[op.file]?.get(op.key), op.value)
        }

        try {
            for ((name, prefs) in preferences) {
                val edit = prefs.edit()
                for (op in applied) {
                    if (op.file == name) putValue(edit, op.key, op.value)
                }
                if (!edit.commit()) throw IllegalStateException("Gagal menyimpan preferensi $name")
            }
            // Restore app folders snapshot when present (format v2+; ignored on v1 backups).
            foldersPayload?.let { raw ->
                val folders = com.maylove.launcher.apps.AppFolderStore.decode(raw)
                com.maylove.launcher.apps.AppFolderStore(context).replaceAll(folders)
            }
            return true
        } catch (_: Exception) {
            // Pulihkan hanya key yang disentuh. Jangan clear() seluruh file karena itu
            // dapat menghapus preferensi lain/versi baru yang tidak ada di backup.
            for ((name, prefs) in preferences) {
                val edit = prefs.edit()
                val before = snapshots[name].orEmpty()
                for (op in applied) {
                    if (op.file != name) continue
                    val oldValue = before[op.key]
                    if (oldValue != null && isRestorablePreference(oldValue)) {
                        putValue(edit, op.key, oldValue)
                    } else {
                        edit.remove(op.key)
                    }
                }
                edit.commit()
            }
            return false
        }
    }

    /** True bila [existing] belum ada, atau bertipe sama dengan [incoming] pada SharedPreferences. */
    internal fun isCompatibleType(existing: Any?, incoming: Any?): Boolean = when {
        existing == null || incoming == null -> true
        existing is Boolean -> incoming is Boolean
        existing is Int -> incoming is Int
        existing is Long -> incoming is Long
        existing is Float -> incoming is Float
        existing is String -> incoming is String
        existing is Set<*> -> incoming is Set<*>
        else -> false
    }

    private fun isRestorablePreference(value: Any?): Boolean = when (value) {
        is Boolean, is Int, is Long, is Float, is String -> true
        is Set<*> -> value.all { it is String }
        else -> false
    }

    private fun putValue(edit: SharedPreferences.Editor, key: String, value: Any?) {
        when (value) {
            null -> edit.remove(key)
            is Boolean -> edit.putBoolean(key, value)
            is Int -> edit.putInt(key, value)
            is Long -> edit.putLong(key, value)
            is Float -> edit.putFloat(key, value)
            is String -> edit.putString(key, value)
            is Set<*> -> edit.putStringSet(key, value.filterIsInstance<String>().toSet())
        }
    }
}
