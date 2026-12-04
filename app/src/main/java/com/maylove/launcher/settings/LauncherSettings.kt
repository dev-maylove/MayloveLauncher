package com.maylove.launcher.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Preferensi launcher; state Compose agar UI reaktif. */
class LauncherSettings(context: Context) {
    private val prefs = context.getSharedPreferences("launcher_settings", Context.MODE_PRIVATE)

    // Tampilan
    var alignEnd by mutableStateOf(prefs.getBoolean(KEY_ALIGN_END, false))
        private set
    var showIcons by mutableStateOf(prefs.getBoolean(KEY_SHOW_ICONS, true))
        private set
    var textScale by mutableFloatStateOf(prefs.getFloat(KEY_TEXT_SCALE, 1f))
        private set

    // Productivity — Instant Access
    var homeScreenNotifications by mutableStateOf(prefs.getBoolean(KEY_HOME_NOTIF, false))
        private set
    var calendarPreview by mutableStateOf(prefs.getBoolean(KEY_CAL_PREVIEW, false))
        private set
    var weatherForecast by mutableStateOf(prefs.getBoolean(KEY_WEATHER, false))
        private set
    var mediaPlayer by mutableStateOf(prefs.getBoolean(KEY_MEDIA, false))
        private set
    var musicApps by mutableStateOf(prefs.getBoolean(KEY_MUSIC_APPS, false))
        private set

    // Digital Wellbeing
    var usageBreaker by mutableStateOf(prefs.getBoolean(KEY_USAGE_BREAKER, false))
        private set
    var notificationSummary by mutableStateOf(prefs.getBoolean(KEY_NOTIF_SUMMARY, false))
        private set

    // App Organization
    var suggestOftenUsed by mutableStateOf(prefs.getBoolean(KEY_SUGGEST_OFTEN, true))
        private set
    var sortByUsage by mutableStateOf(prefs.getBoolean(KEY_SORT_USAGE, false))
        private set

    // Shortcuts & Gestures
    var mayloveButton by mutableStateOf(prefs.getBoolean(KEY_MAYLOVE_BUTTON, false))
        private set
    var quickLock by mutableStateOf(prefs.getBoolean(KEY_QUICK_LOCK, false))
        private set

    // Advanced
    var showBatteryPercent by mutableStateOf(prefs.getBoolean(KEY_BATTERY_PCT, false))
        private set
    var allowHomeRotation by mutableStateOf(prefs.getBoolean(KEY_HOME_ROTATION, false))
        private set
    var allowHaptic by mutableStateOf(prefs.getBoolean(KEY_HAPTIC, true))
        private set

    fun updateAlignEnd(v: Boolean) { alignEnd = v; prefs.edit().putBoolean(KEY_ALIGN_END, v).apply() }
    fun updateShowIcons(v: Boolean) { showIcons = v; prefs.edit().putBoolean(KEY_SHOW_ICONS, v).apply() }
    fun updateTextScale(v: Float) { textScale = v; prefs.edit().putFloat(KEY_TEXT_SCALE, v).apply() }

    fun updateHomeScreenNotifications(v: Boolean) { homeScreenNotifications = v; prefs.edit().putBoolean(KEY_HOME_NOTIF, v).apply() }
    fun updateCalendarPreview(v: Boolean) { calendarPreview = v; prefs.edit().putBoolean(KEY_CAL_PREVIEW, v).apply() }
    fun updateWeatherForecast(v: Boolean) { weatherForecast = v; prefs.edit().putBoolean(KEY_WEATHER, v).apply() }
    fun updateMediaPlayer(v: Boolean) { mediaPlayer = v; prefs.edit().putBoolean(KEY_MEDIA, v).apply() }
    fun updateMusicApps(v: Boolean) { musicApps = v; prefs.edit().putBoolean(KEY_MUSIC_APPS, v).apply() }

    fun updateUsageBreaker(v: Boolean) { usageBreaker = v; prefs.edit().putBoolean(KEY_USAGE_BREAKER, v).apply() }
    fun updateNotificationSummary(v: Boolean) { notificationSummary = v; prefs.edit().putBoolean(KEY_NOTIF_SUMMARY, v).apply() }

    fun updateSuggestOftenUsed(v: Boolean) { suggestOftenUsed = v; prefs.edit().putBoolean(KEY_SUGGEST_OFTEN, v).apply() }
    fun updateSortByUsage(v: Boolean) { sortByUsage = v; prefs.edit().putBoolean(KEY_SORT_USAGE, v).apply() }

    fun updateMayloveButton(v: Boolean) { mayloveButton = v; prefs.edit().putBoolean(KEY_MAYLOVE_BUTTON, v).apply() }
    fun updateQuickLock(v: Boolean) { quickLock = v; prefs.edit().putBoolean(KEY_QUICK_LOCK, v).apply() }

    fun updateShowBatteryPercent(v: Boolean) { showBatteryPercent = v; prefs.edit().putBoolean(KEY_BATTERY_PCT, v).apply() }
    fun updateAllowHomeRotation(v: Boolean) { allowHomeRotation = v; prefs.edit().putBoolean(KEY_HOME_ROTATION, v).apply() }
    fun updateAllowHaptic(v: Boolean) { allowHaptic = v; prefs.edit().putBoolean(KEY_HAPTIC, v).apply() }

    private companion object {
        const val KEY_ALIGN_END = "align_end"
        const val KEY_SHOW_ICONS = "show_icons"
        const val KEY_TEXT_SCALE = "text_scale"
        const val KEY_HOME_NOTIF = "home_notif"
        const val KEY_CAL_PREVIEW = "cal_preview"
        const val KEY_WEATHER = "weather"
        const val KEY_MEDIA = "media"
        const val KEY_MUSIC_APPS = "music_apps"
        const val KEY_USAGE_BREAKER = "usage_breaker"
        const val KEY_NOTIF_SUMMARY = "notif_summary"
        const val KEY_SUGGEST_OFTEN = "suggest_often"
        const val KEY_SORT_USAGE = "sort_usage"
        const val KEY_MAYLOVE_BUTTON = "maylove_button"
        const val KEY_QUICK_LOCK = "quick_lock"
        const val KEY_BATTERY_PCT = "battery_pct"
        const val KEY_HOME_ROTATION = "home_rotation"
        const val KEY_HAPTIC = "haptic"
    }
}
