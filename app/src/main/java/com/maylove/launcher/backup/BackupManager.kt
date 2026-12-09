package com.maylove.launcher.backup

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream
import org.json.JSONArray
import org.json.JSONObject

/**
 * Cadangan pengaturan, favorit, aplikasi tersembunyi, dan tema ke satu berkas JSON.
 * ID widget sengaja tidak ikut: hanya valid di perangkat asalnya.
 */
object BackupManager {
    private const val APP_ID = "maylove-launcher"
    private const val FORMAT_VERSION = 1
    private const val MAX_BACKUP_CHARS = 1_000_000
    private const val MAX_BACKUP_BYTES = 1_000_000
    private const val MAX_ENTRIES = 2_000
    private const val MAX_KEY_CHARS = 256
    private const val MAX_STRING_CHARS = 16_384
    private const val MAX_SET_ITEMS = 500
    private const val MAX_SET_ITEM_CHARS = 512
    private const val MAX_FLOAT_ABS = 1.0e9
    private val FILES = listOf("launcher_settings", "launcher_preferences")

    // Whitelist key + tipe untuk mencegah backup yang dimodifikasi mengubah tipe prefensi
    // internal (misalnya hidden_apps dari StringSet menjadi String) lalu menyebabkan crash.
    private val SCHEMA: Map<String, Map<String, String>> = mapOf(
        "launcher_settings" to mapOf(
            "custom_wallpaper_uri" to "s", "wallpaper_preset" to "i",
            "wallpaper_blur" to "f", "wallpaper_brightness" to "f",
            "wallpaper_parallax" to "b", "wallpaper_motion" to "b",
            "icon_opacity" to "f", "themed_icons" to "b",
            "theme_accent" to "i", "theme_top" to "i", "theme_bottom" to "i",
            "theme_dim" to "f", "my_themes" to "s", "smart_search" to "b",
            "align_end" to "b", "show_icons" to "b", "text_scale" to "f",
            "home_notif" to "b", "cal_preview" to "b", "weather" to "b",
            "media" to "b", "music_apps" to "b", "usage_breaker" to "b",
            "notif_summary" to "b", "suggest_often" to "b", "sort_usage" to "b",
            "maylove_button" to "b", "quick_lock" to "b", "battery_pct" to "b",
            "home_rotation" to "b", "haptic" to "b", "petal_style" to "i",
            "petal_speed" to "f", "petal_stagger" to "f", "petal_fold" to "b",
            "petal_sway" to "b", "petal_ripple" to "b", "petal_auto" to "b",
            "drawer_tile_scale" to "f"
        ),
        "launcher_preferences" to mapOf(
            "favorites_ordered" to "s", "favorites" to "set",
            "hidden_apps" to "set", "app_drawer_order" to "s"
        )
    )

    internal fun supportsEntry(file: String, key: String, type: String): Boolean =
        SCHEMA[file]?.get(key) == type

    /** Membaca backup dengan batas byte sebelum memuat seluruh berkas ke memori. */
    fun readImportText(context: Context, uri: Uri): String? {
        return try {
            val output = ByteArrayOutputStream()
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { stream ->
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_BACKUP_BYTES) return null
                    output.write(buffer, 0, count)
                }
            }
            output.toString(Charsets.UTF_8.name())
        } catch (_: Exception) {
            null
        }
    }

    fun export(context: Context): String {
        val data = JSONObject()
        for (name in FILES) {
            val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val file = JSONObject()
            for ((key, value) in prefs.all) {
                val entry = JSONObject()
                when (value) {
                    is Boolean -> entry.put("t", "b").put("v", value)
                    is Int -> entry.put("t", "i").put("v", value)
                    is Long -> entry.put("t", "l").put("v", value)
                    is Float -> entry.put("t", "f").put("v", value.toDouble())
                    is String -> entry.put("t", "s").put("v", value)
                    is Set<*> -> entry.put("t", "set").put("v", JSONArray(value.map { it.toString() }))
                    else -> continue
                }
                file.put(key, entry)
            }
            data.put(name, file)
        }
        return JSONObject()
            .put("app", APP_ID)
            .put("version", FORMAT_VERSION)
            .put("data", data)
            .toString(2)
    }

    private class Op(val file: String, val key: String, val type: String, val value: Any)

    /** Memulihkan cadangan. Berkas divalidasi penuh dulu agar pengaturan lama tidak rusak bila berkas buruk. */
    @Suppress("UNCHECKED_CAST")
    fun import(context: Context, text: String): Boolean {
        // Batasi input sebelum parsing agar berkas cadangan rusak/tidak wajar tidak
        // menghabiskan memori. Batas ini jauh di atas ukuran cadangan normal launcher.
        if (text.length > MAX_BACKUP_CHARS) return false

        val ops = mutableListOf<Op>()
        // Hanya berkas dan kunci yang tercantum dalam cadangan yang akan diperbarui.
        // Jangan clear() seluruh SharedPreferences: cadangan versi lama tidak boleh
        // menghapus preferensi baru yang belum dikenal saat cadangan dibuat.
        val presentFiles = mutableSetOf<String>()
        try {
            val root = JSONObject(text)
            if (root.optString("app") != APP_ID) return false
            val version = root.optInt("version", 0)
            if (version !in 1..FORMAT_VERSION) return false
            val data = root.getJSONObject("data")
            for (name in FILES) {
                val file = data.optJSONObject(name) ?: continue
                presentFiles.add(name)
                for (key in file.keys()) {
                    if (ops.size >= MAX_ENTRIES || key.length > MAX_KEY_CHARS) return false
                    val entry = file.getJSONObject(key)
                    val type = entry.getString("t")
                    if (!supportsEntry(name, key, type)) return false
                    val value: Any = when (type) {
                        "b" -> entry.getBoolean("v")
                        "i" -> entry.getInt("v")
                        "l" -> entry.getLong("v")
                        "f" -> {
                            val number = entry.getDouble("v")
                            if (!number.isFinite() || number < -MAX_FLOAT_ABS || number > MAX_FLOAT_ABS) return false
                            number.toFloat()
                        }
                        "s" -> entry.getString("v").also {
                            if (it.length > MAX_STRING_CHARS) return false
                        }
                        "set" -> {
                            val arr = entry.getJSONArray("v")
                            if (arr.length() > MAX_SET_ITEMS) return false
                            (0 until arr.length()).map {
                                arr.getString(it).also { item ->
                                    if (item.length > MAX_SET_ITEM_CHARS) return false
                                }
                            }.toSet()
                        }
                        else -> throw IllegalArgumentException("tipe tidak dikenal: $type")
                    }
                    ops.add(Op(name, key, type, value))
                }
            }
        } catch (_: Exception) {
            return false
        }

        if (presentFiles.isEmpty()) return false

        val orderedFiles = FILES.filter { it in presentFiles }
        val snapshots = orderedFiles.associateWith { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).all.mapValues { (_, value) ->
                if (value is Set<*>) value.toSet() else value
            }
        }
        val committed = mutableListOf<String>()
        for (name in orderedFiles) {
            val edit = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
            for (op in ops.filter { it.file == name }) {
                when (op.type) {
                    "b" -> edit.putBoolean(op.key, op.value as Boolean)
                    "i" -> edit.putInt(op.key, op.value as Int)
                    "l" -> edit.putLong(op.key, op.value as Long)
                    "f" -> edit.putFloat(op.key, op.value as Float)
                    "s" -> edit.putString(op.key, op.value as String)
                    "set" -> edit.putStringSet(op.key, (op.value as Set<String>).toSet())
                }
            }
            if (!edit.commit()) {
                // Dua file SharedPreferences tidak punya transaksi lintas-file; pulihkan
                // snapshot file yang sudah berhasil ditulis agar restore tidak parsial.
                committed.forEach { committedName ->
                    restoreSnapshot(context, committedName, snapshots[committedName].orEmpty())
                }
                return false
            }
            committed += name
        }
        return true
    }

    private fun restoreSnapshot(context: Context, name: String, values: Map<String, *>) {
        val edit = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
        values.forEach { (key, value) ->
            when (value) {
                is Boolean -> edit.putBoolean(key, value)
                is Int -> edit.putInt(key, value)
                is Long -> edit.putLong(key, value)
                is Float -> edit.putFloat(key, value)
                is String -> edit.putString(key, value)
                is Set<*> -> edit.putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
        edit.commit()
    }
}
