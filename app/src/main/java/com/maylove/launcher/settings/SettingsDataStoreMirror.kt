package com.maylove.launcher.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject

private val Context.settingsMirrorStore: DataStore<Preferences> by preferencesDataStore(
    name = "maylove_settings_mirror"
)

/**
 * Phase-1 dual-write of critical launcher settings into DataStore.
 *
 * SharedPreferences remains the source of truth for UI. This mirror enables a
 * safer future migration and gives backup/diagnostics a second copy of key flags.
 */
object SettingsDataStoreMirror {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val KEY_REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
    private val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
    private val KEY_SNAPSHOT = stringPreferencesKey("settings_snapshot_json")

    fun mirrorReduceMotion(context: Context, value: Boolean) {
        val app = context.applicationContext
        scope.launch {
            app.settingsMirrorStore.edit { it[KEY_REDUCE_MOTION] = value }
        }
    }

    fun mirrorAppLanguage(context: Context, value: String) {
        val app = context.applicationContext
        scope.launch {
            app.settingsMirrorStore.edit { it[KEY_APP_LANGUAGE] = value }
        }
    }

    /** Best-effort snapshot of portable boolean/string prefs for diagnostics. */
    fun mirrorSnapshot(context: Context, snapshot: Map<String, Any?>) {
        val app = context.applicationContext
        scope.launch {
            val json = JSONObject()
            snapshot.forEach { (k, v) ->
                when (v) {
                    is Boolean, is Int, is Long, is String -> json.put(k, v)
                    is Float -> json.put(k, v.toDouble())
                }
            }
            app.settingsMirrorStore.edit { it[KEY_SNAPSHOT] = json.toString() }
        }
    }
}
