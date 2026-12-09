package com.maylove.launcher.backup

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** Backup for launcher preferences. Host widget IDs are device-local and intentionally excluded. */
object BackupManager {
    private const val APP_ID = "maylove-launcher"
    private const val FORMAT_VERSION = 1
    private const val MAX_BACKUP_BYTES = 4 * 1024 * 1024
    private const val MAX_KEYS_PER_FILE = 5_000
    private val FILES = listOf("launcher_settings", "launcher_preferences")

    fun export(context: Context): String {
        val data = JSONObject()
        for (name in FILES) {
            val file = JSONObject()
            for ((key, value) in context.getSharedPreferences(name, Context.MODE_PRIVATE).all) {
                val entry = JSONObject()
                when (value) {
                    is Boolean -> entry.put("t", "b").put("v", value)
                    is Int -> entry.put("t", "i").put("v", value)
                    is Long -> entry.put("t", "l").put("v", value)
                    is Float -> if (value.isFinite()) entry.put("t", "f").put("v", value.toDouble()) else continue
                    is String -> entry.put("t", "s").put("v", value)
                    is Set<*> -> entry.put("t", "set").put("v", JSONArray(value.filterIsInstance<String>()))
                    else -> continue
                }
                file.put(key, entry)
            }
            data.put(name, file)
        }
        return JSONObject().put("app", APP_ID).put("version", FORMAT_VERSION).put("data", data).toString(2)
    }

    private data class Op(val file: String, val key: String, val type: String, val value: Any)

    /** Fully validates first, then applies. If a preference write fails, it attempts to restore snapshots. */
    fun import(context: Context, text: String): Boolean {
        if (text.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) return false
        val ops = mutableListOf<Op>()
        val presentFiles = linkedSetOf<String>()
        try {
            val root = JSONObject(text)
            if (root.optString("app") != APP_ID) return false
            if (root.optInt("version", 0) !in 1..FORMAT_VERSION) return false
            val data = root.optJSONObject("data") ?: return false
            for (name in FILES) {
                val file = data.optJSONObject(name) ?: continue
                if (file.length() > MAX_KEYS_PER_FILE) return false
                presentFiles += name
                val keys = file.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (key.isBlank() || key.length > 256) return false
                    val entry = file.optJSONObject(key) ?: return false
                    val type = entry.getString("t")
                    val value: Any = when (type) {
                        "b" -> entry.getBoolean("v")
                        "i" -> entry.getInt("v")
                        "l" -> entry.getLong("v")
                        "f" -> entry.getDouble("v").toFloat().also { if (!it.isFinite()) return false }
                        "s" -> entry.getString("v").also { if (it.length > MAX_BACKUP_BYTES) return false }
                        "set" -> {
                            val array = entry.getJSONArray("v")
                            if (array.length() > MAX_KEYS_PER_FILE) return false
                            buildSet {
                                for (i in 0 until array.length()) add(array.getString(i))
                            }
                        }
                        else -> return false
                    }
                    ops += Op(name, key, type, value)
                }
            }
            if (presentFiles.isEmpty()) return false
        } catch (_: Exception) {
            return false
        }

        val prefsByName = presentFiles.associateWith { context.getSharedPreferences(it, Context.MODE_PRIVATE) }
        val snapshots = prefsByName.mapValues { (_, prefs) ->
            prefs.all.mapValues { (_, value) -> if (value is Set<*>) value.filterIsInstance<String>().toSet() else value }
        }

        for (name in presentFiles) {
            val editor = prefsByName.getValue(name).edit().clear()
            for (op in ops) if (op.file == name) {
                when (op.type) {
                    "b" -> editor.putBoolean(op.key, op.value as Boolean)
                    "i" -> editor.putInt(op.key, op.value as Int)
                    "l" -> editor.putLong(op.key, op.value as Long)
                    "f" -> editor.putFloat(op.key, op.value as Float)
                    "s" -> editor.putString(op.key, op.value as String)
                    "set" -> editor.putStringSet(op.key, (op.value as Set<*>).filterIsInstance<String>().toSet())
                }
            }
            if (!editor.commit()) {
                // Best-effort rollback prevents a partially restored multi-file state.
                for ((rollbackName, snapshot) in snapshots) {
                    val rollback = prefsByName.getValue(rollbackName).edit().clear()
                    snapshot.forEach { (key, value) ->
                        when (value) {
                            is Boolean -> rollback.putBoolean(key, value)
                            is Int -> rollback.putInt(key, value)
                            is Long -> rollback.putLong(key, value)
                            is Float -> rollback.putFloat(key, value)
                            is String -> rollback.putString(key, value)
                            is Set<*> -> rollback.putStringSet(key, value.filterIsInstance<String>().toSet())
                        }
                    }
                    rollback.commit()
                }
                return false
            }
        }
        return true
    }
}
