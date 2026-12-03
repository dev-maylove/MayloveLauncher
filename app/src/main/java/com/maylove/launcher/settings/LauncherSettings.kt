package com.maylove.launcher.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Preferensi tampilan; nilainya berupa Compose state sehingga UI langsung ikut berubah. */
class LauncherSettings(context: Context) {
    private val prefs = context.getSharedPreferences("launcher_settings", Context.MODE_PRIVATE)

    var alignEnd by mutableStateOf(prefs.getBoolean(KEY_ALIGN_END, false))
        private set
    var showIcons by mutableStateOf(prefs.getBoolean(KEY_SHOW_ICONS, false))
        private set
    var textScale by mutableFloatStateOf(prefs.getFloat(KEY_TEXT_SCALE, 1f))
        private set

    fun updateAlignEnd(value: Boolean) {
        alignEnd = value
        prefs.edit().putBoolean(KEY_ALIGN_END, value).apply()
    }

    fun updateShowIcons(value: Boolean) {
        showIcons = value
        prefs.edit().putBoolean(KEY_SHOW_ICONS, value).apply()
    }

    fun updateTextScale(value: Float) {
        textScale = value
        prefs.edit().putFloat(KEY_TEXT_SCALE, value).apply()
    }

    private companion object {
        const val KEY_ALIGN_END = "align_end"
        const val KEY_SHOW_ICONS = "show_icons"
        const val KEY_TEXT_SCALE = "text_scale"
    }
}
