package com.maylove.launcher.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.maylove.launcher.media.NowPlaying
import com.maylove.launcher.ui.AppLocale
import java.util.Locale

/** Preferensi launcher; state Compose agar UI reaktif. */
class LauncherSettings(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("launcher_settings", Context.MODE_PRIVATE)

    // Bahasa antarmuka aplikasi: "en" atau "id".
    var appLanguage by mutableStateOf(
        safeString(KEY_APP_LANGUAGE, null)
            ?.takeIf { it == "id" || it == "en" }
            ?: if (Locale.getDefault().language == "id") "id" else "en"
    )
        private set

    fun updateAppLanguage(value: String) {
        appLanguage = if (value == "id") "id" else "en"
        AppLocale.current = appLanguage
        prefs.edit().putString(KEY_APP_LANGUAGE, appLanguage).apply()
        SettingsDataStoreMirror.mirrorAppLanguage(appContext, appLanguage)
    }

    // Terms acceptance is versioned so material Terms updates can request consent again.
    var acceptedTermsVersion: String
        get() = safeString(KEY_ACCEPTED_TERMS_VERSION, null) ?: ""
        private set(value) { prefs.edit().putString(KEY_ACCEPTED_TERMS_VERSION, value).apply() }
    val termsAccepted: Boolean get() = acceptedTermsVersion == TERMS_REVISION
    fun acceptCurrentTerms() { acceptedTermsVersion = TERMS_REVISION }

    // Nama pemilik perangkat untuk sapaan di Home; kosong berarti tanpa nama.
    var ownerName by mutableStateOf(safeString(KEY_OWNER_NAME, "")?.take(40) ?: "")
        private set

    fun updateOwnerName(value: String) {
        ownerName = value.trim().take(40)
        prefs.edit().putString(KEY_OWNER_NAME, ownerName).apply()
    }

    // Tampilan
    var alignEnd by mutableStateOf(safeBoolean(KEY_ALIGN_END, false))
        private set
    var showIcons by mutableStateOf(safeBoolean(KEY_SHOW_ICONS, true))
        private set
    var textScale by mutableFloatStateOf(readFloat(KEY_TEXT_SCALE, 1f, 0.9f, 1.15f))
        private set

    // Wallpaper pilihan pengguna; null berarti memakai artwork bawaan MaYLove.
    var customWallpaperUri by mutableStateOf(safeString(KEY_WALLPAPER_URI, null))
        private set
    var wallpaperPreset by mutableIntStateOf(readInt(KEY_WALLPAPER_PRESET, -1, -1, 15))
        private set
    var wallpaperBlur by mutableFloatStateOf(readFloat(KEY_WALLPAPER_BLUR, 0f, 0f, 24f))
        private set
    var wallpaperBrightness by mutableFloatStateOf(readFloat(KEY_WALLPAPER_BRIGHTNESS, 1f, 0.35f, 1.5f))
        private set
    var wallpaperParallax by mutableStateOf(safeBoolean(KEY_WALLPAPER_PARALLAX, false))
        private set
    var wallpaperMotion by mutableStateOf(safeBoolean(KEY_WALLPAPER_MOTION, false))
        private set
    /** User override: force lower motion budget (disables parallax/3D and shortens animations). */
    var reduceMotion by mutableStateOf(safeBoolean(KEY_REDUCE_MOTION, false))
        private set
    var iconOpacity by mutableFloatStateOf(readFloat(KEY_ICON_OPACITY, 1f, 0.25f, 1f))
        private set
    // Ikon tema: warnai layer monochrome ikon aplikasi (Android 13+).
    var themedIcons by mutableStateOf(safeBoolean(KEY_THEMED_ICONS, false))
        private set

    // Tema aktif
    var themeAccent by mutableIntStateOf(safeInt(KEY_THEME_ACCENT, DEFAULT_ACCENT))
        private set
    var themeTop by mutableIntStateOf(safeInt(KEY_THEME_TOP, DEFAULT_TOP))
        private set
    var themeBottom by mutableIntStateOf(safeInt(KEY_THEME_BOTTOM, DEFAULT_BOTTOM))
        private set
    var themeDim by mutableFloatStateOf(readFloat(KEY_THEME_DIM, DEFAULT_DIM, 0f, 0.9f))
        private set
    var myThemes by mutableStateOf(decodeThemes(safeString(KEY_MY_THEMES, null)))
        private set

    // Pencarian
    var smartSearch by mutableStateOf(safeBoolean(KEY_SMART_SEARCH, true))
        private set

    // Productivity — Instant Access
    var homeScreenNotifications by mutableStateOf(safeBoolean(KEY_HOME_NOTIF, true))
        private set
    /** false = tampilkan jumlah saja; isi notifikasi tidak dibaca/ditampilkan di Home. */
    var notificationPreview by mutableStateOf(safeBoolean(KEY_NOTIFICATION_PREVIEW, false))
        private set
    var notificationPopup by mutableStateOf(safeBoolean(KEY_NOTIFICATION_POPUP, false))
        private set
    fun updateNotificationPopup(v: Boolean) { notificationPopup = v; prefs.edit().putBoolean(KEY_NOTIFICATION_POPUP, v).apply() }
    var calendarPreview by mutableStateOf(safeBoolean(KEY_CAL_PREVIEW, false))
        private set
    var weatherForecast by mutableStateOf(safeBoolean(KEY_WEATHER, false))
        private set
    var mediaPlayer by mutableStateOf(safeBoolean(KEY_MEDIA, false))
        private set
    var musicApps by mutableStateOf(safeBoolean(KEY_MUSIC_APPS, false))
        private set

    // Digital Wellbeing
    var usageBreaker by mutableStateOf(safeBoolean(KEY_USAGE_BREAKER, false))
        private set
    var notificationSummary by mutableStateOf(safeBoolean(KEY_NOTIF_SUMMARY, false))
        private set

    // App Organization
    var suggestOftenUsed by mutableStateOf(safeBoolean(KEY_SUGGEST_OFTEN, true))
        private set
    var sortByUsage by mutableStateOf(safeBoolean(KEY_SORT_USAGE, false))
        private set

    // Shortcuts & Gestures
    var mayloveButton by mutableStateOf(safeBoolean(KEY_MAYLOVE_BUTTON, true))
        private set
    var quickLock by mutableStateOf(safeBoolean(KEY_QUICK_LOCK, false))
        private set

    // Advanced
    var showBatteryPercent by mutableStateOf(safeBoolean(KEY_BATTERY_PCT, false))
        private set
    var allowHomeRotation by mutableStateOf(safeBoolean(KEY_HOME_ROTATION, false))
        private set
    var allowHaptic by mutableStateOf(safeBoolean(KEY_HAPTIC, true))
        private set

    // Flower Petal animation customization
    /** 0=Gentle, 1=Bouncy, 2=Snappy, 3=Dramatic */
    var petalStyle by mutableIntStateOf(readInt(KEY_PETAL_STYLE, 1, 0, 3))
        private set
    /** 0.5 = lambat, 1.0 = normal, 1.6 = cepat */
    var petalSpeed by mutableFloatStateOf(readFloat(KEY_PETAL_SPEED, 1f, 0.5f, 1.6f))
        private set
    /** 0 = serempak, 1 = stagger penuh antar ring */
    var petalStagger by mutableFloatStateOf(readFloat(KEY_PETAL_STAGGER, 0.7f, 0f, 1f))
        private set
    var petalFold by mutableStateOf(safeBoolean(KEY_PETAL_FOLD, true))
        private set
    var petalSway by mutableStateOf(safeBoolean(KEY_PETAL_SWAY, true))
        private set
    var petalRipple by mutableStateOf(safeBoolean(KEY_PETAL_RIPPLE, true))
        private set
    var petalAutoBloom by mutableStateOf(safeBoolean(KEY_PETAL_AUTO, true))
        private set

    fun updateSmartSearch(v: Boolean) { smartSearch = v; prefs.edit().putBoolean(KEY_SMART_SEARCH, v).apply() }

    fun updateWallpaperUri(uri: String?) {
        customWallpaperUri = uri
        if (uri != null) wallpaperPreset = -1
        prefs.edit().apply {
            putString(KEY_WALLPAPER_URI, uri)
            if (uri != null) putInt(KEY_WALLPAPER_PRESET, -1)
        }.apply()
    }
    fun updateWallpaperPreset(v: Int) { wallpaperPreset = v.coerceIn(-1, 15); customWallpaperUri = null; prefs.edit().putInt(KEY_WALLPAPER_PRESET, wallpaperPreset).remove(KEY_WALLPAPER_URI).apply() }
    fun updateWallpaperBlur(v: Float) { wallpaperBlur = v.coerceIn(0f, 24f); prefs.edit().putFloat(KEY_WALLPAPER_BLUR, wallpaperBlur).apply() }
    fun updateWallpaperBrightness(v: Float) { wallpaperBrightness = v.coerceIn(0.35f, 1.5f); prefs.edit().putFloat(KEY_WALLPAPER_BRIGHTNESS, wallpaperBrightness).apply() }
    fun updateWallpaperParallax(v: Boolean) { wallpaperParallax = v; prefs.edit().putBoolean(KEY_WALLPAPER_PARALLAX, v).apply() }
    fun updateWallpaperMotion(v: Boolean) { wallpaperMotion = v; prefs.edit().putBoolean(KEY_WALLPAPER_MOTION, v).apply() }
    fun updateReduceMotion(v: Boolean) {
        reduceMotion = v
        prefs.edit().putBoolean(KEY_REDUCE_MOTION, v).apply()
        SettingsDataStoreMirror.mirrorReduceMotion(appContext, v)
        if (v) {
            // Keep heavy effects off when the user asks for reduced motion.
            wallpaperParallax = false
            wallpaperMotion = false
            prefs.edit()
                .putBoolean(KEY_WALLPAPER_PARALLAX, false)
                .putBoolean(KEY_WALLPAPER_MOTION, false)
                .apply()
        }
    }
    fun updateThemedIcons(v: Boolean) { themedIcons = v; prefs.edit().putBoolean(KEY_THEMED_ICONS, v).apply() }
    fun updateIconOpacity(v: Float) { iconOpacity = v.coerceIn(0.25f, 1f); prefs.edit().putFloat(KEY_ICON_OPACITY, iconOpacity).apply() }

    fun updateThemeAccent(v: Int) { themeAccent = v; persistTheme() }
    fun updateThemeDim(v: Float) { themeDim = v.coerceIn(0f, 0.9f); persistTheme() }
    fun updateThemeBackground(top: Int, bottom: Int) { themeTop = top; themeBottom = bottom; persistTheme() }

    /** Last theme id applied from My Themes or Ready-Made (for ordering / “applied” badge). */
    var lastAppliedThemeId by mutableStateOf(safeString(KEY_LAST_APPLIED_THEME, null) ?: "")
        private set

    /** Menerapkan tema sebagai tampilan aktif. */
    fun applyTheme(t: ThemeSpec) {
        themeAccent = t.accent; themeTop = t.top; themeBottom = t.bottom; themeDim = t.dim
        lastAppliedThemeId = t.id
        prefs.edit()
            .putInt(KEY_THEME_ACCENT, themeAccent)
            .putInt(KEY_THEME_TOP, themeTop)
            .putInt(KEY_THEME_BOTTOM, themeBottom)
            .putFloat(KEY_THEME_DIM, themeDim)
            .putString(KEY_LAST_APPLIED_THEME, t.id)
            .apply()
    }

    /** Reset accent / background / dim to factory Maylove Pink defaults. */
    fun resetThemeToDefault() {
        applyTheme(
            ThemeSpec(
                id = "ready_maylove",
                name = "Maylove Pink",
                accent = DEFAULT_ACCENT,
                top = DEFAULT_TOP,
                bottom = DEFAULT_BOTTOM,
                dim = DEFAULT_DIM
            )
        )
    }

    /** Menyimpan tampilan aktif sebagai tema baru di My Themes. */
    fun saveCurrentThemeAs(name: String): ThemeSpec {
        val spec = ThemeSpec(
            id = newEntityId("t"),
            name = name.trim().ifBlank { "Tema saya" },
            accent = themeAccent, top = themeTop, bottom = themeBottom, dim = themeDim
        )
        addTheme(spec)
        return spec
    }

    fun addTheme(spec: ThemeSpec) {
        myThemes = trimThemes(myThemes + spec)
        prefs.edit().putString(KEY_MY_THEMES, encodeThemes(myThemes)).apply()
    }

    fun deleteTheme(id: String) {
        myThemes = myThemes.filterNot { it.id == id }
        prefs.edit().putString(KEY_MY_THEMES, encodeThemes(myThemes)).apply()
    }

    /** Duplicate a saved theme with a new id and “ (copy)” name suffix. */
    fun duplicateTheme(id: String): ThemeSpec? {
        val src = myThemes.find { it.id == id } ?: return null
        val base = src.name.removeSuffix(" (copy)").take(32)
        val copy = src.copy(
            id = newEntityId("t"),
            name = "$base (copy)".take(40),
            pinned = false
        )
        addTheme(copy)
        return copy
    }

    /** Toggle pin — pinned themes sort first in [orderedMyThemes]. */
    fun togglePinTheme(id: String) {
        myThemes = myThemes.map { if (it.id == id) it.copy(pinned = !it.pinned) else it }
        prefs.edit().putString(KEY_MY_THEMES, encodeThemes(myThemes)).apply()
    }

    /**
     * My Themes ordered for UI: pinned first, then last-applied, then newest last.
     * (Storage order is chronological; we reverse non-pinned for “newest first”.)
     */
    fun orderedMyThemes(): List<ThemeSpec> {
        val pinned = myThemes.filter { it.pinned }
        val rest = myThemes.filterNot { it.pinned }.asReversed()
        val lastId = lastAppliedThemeId
        if (lastId.isBlank()) return pinned + rest
        val (hit, miss) = rest.partition { it.id == lastId }
        return pinned + hit + miss
    }

    /** Tema aktif sebagai objek, untuk dibagikan atau disimpan. */
    fun currentTheme(name: String = "Tema saya"): ThemeSpec = ThemeSpec(
        id = "current", name = name, accent = themeAccent, top = themeTop, bottom = themeBottom, dim = themeDim
    )

    private fun persistTheme() {
        prefs.edit()
            .putInt(KEY_THEME_ACCENT, themeAccent)
            .putInt(KEY_THEME_TOP, themeTop)
            .putInt(KEY_THEME_BOTTOM, themeBottom)
            .putFloat(KEY_THEME_DIM, themeDim)
            .apply()
    }

    fun updateAlignEnd(v: Boolean) { alignEnd = v; prefs.edit().putBoolean(KEY_ALIGN_END, v).apply() }
    fun updateShowIcons(v: Boolean) { showIcons = v; prefs.edit().putBoolean(KEY_SHOW_ICONS, v).apply() }
    fun updateTextScale(v: Float) {
        textScale = if (v.isFinite()) v.coerceIn(0.9f, 1.15f) else 1f
        prefs.edit().putFloat(KEY_TEXT_SCALE, textScale).apply()
    }

    fun updateHomeScreenNotifications(v: Boolean) { homeScreenNotifications = v; prefs.edit().putBoolean(KEY_HOME_NOTIF, v).apply() }
    fun updateNotificationPreview(v: Boolean) { notificationPreview = v; prefs.edit().putBoolean(KEY_NOTIFICATION_PREVIEW, v).apply() }
    fun updateCalendarPreview(v: Boolean) { calendarPreview = v; prefs.edit().putBoolean(KEY_CAL_PREVIEW, v).apply() }
    fun updateWeatherForecast(v: Boolean) { weatherForecast = v; prefs.edit().putBoolean(KEY_WEATHER, v).apply() }
    fun updateMediaPlayer(v: Boolean) {
        mediaPlayer = v
        prefs.edit().putBoolean(KEY_MEDIA, v).apply()
        NowPlaying.setEnabled(v)
    }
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

    fun updatePetalStyle(v: Int) {
        petalStyle = v.coerceIn(0, 3)
        prefs.edit().putInt(KEY_PETAL_STYLE, petalStyle).apply()
    }
    fun updatePetalSpeed(v: Float) {
        petalSpeed = v.coerceIn(0.5f, 1.6f)
        prefs.edit().putFloat(KEY_PETAL_SPEED, petalSpeed).apply()
    }
    fun updatePetalStagger(v: Float) {
        petalStagger = v.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_PETAL_STAGGER, petalStagger).apply()
    }
    fun updatePetalFold(v: Boolean) { petalFold = v; prefs.edit().putBoolean(KEY_PETAL_FOLD, v).apply() }
    fun updatePetalSway(v: Boolean) { petalSway = v; prefs.edit().putBoolean(KEY_PETAL_SWAY, v).apply() }
    fun updatePetalRipple(v: Boolean) { petalRipple = v; prefs.edit().putBoolean(KEY_PETAL_RIPPLE, v).apply() }
    fun updatePetalAutoBloom(v: Boolean) { petalAutoBloom = v; prefs.edit().putBoolean(KEY_PETAL_AUTO, v).apply() }

    init {
        AppLocale.current = appLanguage
        // Metadata media hanya dibaca saat pengguna mengaktifkan Media Player.
        NowPlaying.setEnabled(mediaPlayer)
    }

    // Cadangan yang dipulihkan dari versi lain (atau berkas yang diedit manual) bisa menyimpan tipe
    // nilai yang salah. SharedPreferences melempar ClassCastException saat dibaca, dan karena launcher
    // membaca semua key di konstruktor, itu berarti crash berulang pada setiap peluncuran Home.
    private fun safeBoolean(key: String, fallback: Boolean): Boolean =
        try { prefs.getBoolean(key, fallback) } catch (_: ClassCastException) { fallback }

    private fun safeInt(key: String, fallback: Int): Int =
        try { prefs.getInt(key, fallback) } catch (_: ClassCastException) { fallback }

    private fun safeFloat(key: String, fallback: Float): Float =
        try { prefs.getFloat(key, fallback) } catch (_: ClassCastException) { fallback }

    private fun safeString(key: String, fallback: String?): String? =
        try { prefs.getString(key, fallback) } catch (_: ClassCastException) { fallback }

    /** Clamp nilai tersimpan agar backup lama/rusak tidak menghasilkan state UI ekstrem. */
    private fun readFloat(key: String, fallback: Float, min: Float, max: Float): Float {
        val value = safeFloat(key, fallback)
        return if (value.isFinite()) value.coerceIn(min, max) else fallback
    }

    private fun readInt(key: String, fallback: Int, min: Int, max: Int): Int =
        safeInt(key, fallback).coerceIn(min, max)

    private companion object {
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_OWNER_NAME = "owner_name"
        private const val KEY_ACCEPTED_TERMS_VERSION = "accepted_terms_version"
        private const val TERMS_REVISION = "2026-12-12"

        const val KEY_WALLPAPER_URI = "custom_wallpaper_uri"
        const val KEY_WALLPAPER_PRESET = "wallpaper_preset"
        const val KEY_WALLPAPER_BLUR = "wallpaper_blur"
        const val KEY_WALLPAPER_BRIGHTNESS = "wallpaper_brightness"
        const val KEY_WALLPAPER_PARALLAX = "wallpaper_parallax"
        const val KEY_WALLPAPER_MOTION = "wallpaper_motion"
        const val KEY_REDUCE_MOTION = "reduce_motion"
        const val KEY_ICON_OPACITY = "icon_opacity"
        const val KEY_THEMED_ICONS = "themed_icons"
        const val KEY_THEME_ACCENT = "theme_accent"
        const val KEY_THEME_TOP = "theme_top"
        const val KEY_THEME_BOTTOM = "theme_bottom"
        const val KEY_THEME_DIM = "theme_dim"
        const val KEY_MY_THEMES = "my_themes"
        const val KEY_LAST_APPLIED_THEME = "last_applied_theme_id"
        const val KEY_SMART_SEARCH = "smart_search"

        const val KEY_ALIGN_END = "align_end"
        const val KEY_SHOW_ICONS = "show_icons"
        const val KEY_TEXT_SCALE = "text_scale"
        const val KEY_HOME_NOTIF = "home_notif"
        const val KEY_NOTIFICATION_PREVIEW = "notification_preview"
        const val KEY_CAL_PREVIEW = "cal_preview"
        const val KEY_WEATHER = "weather"
        const val KEY_NOTIFICATION_POPUP = "notification_popup"
        const val KEY_MEDIA = "media"
        const val KEY_MUSIC_APPS = "music_apps"
        const val KEY_USAGE_BREAKER = "usage_breaker"
        const val KEY_NOTIF_SUMMARY = "notif_summary"
        const val KEY_SUGGEST_OFTEN = "suggest_often"
        const val KEY_SORT_USAGE = "sort_usage"
        // Kunci baru (v2) agar nilai lama "false" tidak menyembunyikan tombol bunga setelah pembaruan.
        const val KEY_MAYLOVE_BUTTON = "maylove_button_v2"
        const val KEY_QUICK_LOCK = "quick_lock"
        const val KEY_BATTERY_PCT = "battery_pct"
        const val KEY_HOME_ROTATION = "home_rotation"
        const val KEY_HAPTIC = "haptic"
        const val KEY_PETAL_STYLE = "petal_style"
        const val KEY_PETAL_SPEED = "petal_speed"
        const val KEY_PETAL_STAGGER = "petal_stagger"
        const val KEY_PETAL_FOLD = "petal_fold"
        const val KEY_PETAL_SWAY = "petal_sway"
        const val KEY_PETAL_RIPPLE = "petal_ripple"
        const val KEY_PETAL_AUTO = "petal_auto"
    }
}
