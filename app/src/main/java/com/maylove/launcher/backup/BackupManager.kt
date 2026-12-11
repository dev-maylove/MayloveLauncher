package com.maylove.launcher.backup

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Cadangan pengaturan, favorit, aplikasi tersembunyi, dan tema ke satu berkas JSON.
 * ID widget sengaja tidak ikut: hanya valid di perangkat asalnya.
 */
object BackupManager {
    private const val APP_ID = "maylove-launcher"
    private const val FORMAT_VERSION = 1
    private val FILES = listOf("launcher_settings", "launcher_preferences")

    /** Tipe nilai SharedPreferences yang bisa ditulis ke cadangan (sama dengan tipe yang dipulihkan di [import]). */
    fun supportsEntry(value: Any?): Boolean =
        value is Boolean || value is Int || value is Long || value is Float || value is String || value is Set<*>

    fun export(context: Context): String {
        val data = JSONObject()
        for (name in FILES) {
            val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val file = JSONObject()
            for ((key, value) in prefs.all) {
                if (!supportsEntry(value)) continue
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
        val ops = mutableListOf<Op>()
        // Hanya berkas yang benar-benar ada di cadangan yang boleh ditimpa; sisanya dibiarkan utuh.
        val presentFiles = mutableSetOf<String>()
        try {
            val root = JSONObject(text)
            if (root.optString("app") != APP_ID) return false
            if (root.optInt("version", 0) > FORMAT_VERSION) return false
            val data = root.getJSONObject("data")
            for (name in FILES) {
                val file = data.optJSONObject(name) ?: continue
                presentFiles.add(name)
                for (key in file.keys()) {
                    val entry = file.getJSONObject(key)
                    val value: Any = when (val type = entry.getString("t")) {
                        "b" -> entry.getBoolean("v")
                        "i" -> entry.getInt("v")
                        "l" -> entry.getLong("v")
                        "f" -> entry.getDouble("v").toFloat()
                        "s" -> entry.getString("v")
                        "set" -> {
                            val arr = entry.getJSONArray("v")
                            (0 until arr.length()).map { arr.getString(it) }.toSet()
                        }
                        else -> throw IllegalArgumentException("tipe tidak dikenal: $type")
                    }
                    ops.add(Op(name, key, entry.getString("t"), value))
                }
            }
        } catch (_: Exception) {
            return false
        }

        for (name in FILES.filter { it in presentFiles }) {
            val edit = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
            for (op in ops.filter { it.file == name }) {
                when (op.type) {
                    "b" -> edit.putBoolean(op.key, op.value as Boolean)
                    "i" -> edit.putInt(op.key, op.value as Int)
                    "l" -> edit.putLong(op.key, op.value as Long)
                    "f" -> edit.putFloat(op.key, op.value as Float)
                    "s" -> edit.putString(op.key, op.value as String)
                    "set" -> edit.putStringSet(op.key, op.value as Set<String>)
                }
            }
            edit.commit()
        }
        return true
    }
}
