package com.maylove.launcher.settings

import org.json.JSONArray
import org.json.JSONObject

/**
 * Satu tema: warna aksen (indeks huruf, titik notifikasi), gradien latar Home/All Apps, dan tingkat redup.
 * Warna disimpan sebagai ARGB Int agar mudah diserialisasi.
 * [pinned] menempatkan tema di atas daftar My Themes.
 */
data class ThemeSpec(
    val id: String,
    val name: String,
    val accent: Int,
    val top: Int,
    val bottom: Int,
    val dim: Float,
    val pinned: Boolean = false
)

val DEFAULT_ACCENT: Int = 0xFFFF8AB4.toInt()
val DEFAULT_TOP: Int = 0xFF000000.toInt()
val DEFAULT_BOTTOM: Int = 0xFF000000.toInt()
const val DEFAULT_DIM: Float = 0.13f

/** Tema siap pakai. */
val ReadyThemes: List<ThemeSpec> = listOf(
    ThemeSpec("ready_maylove", "Maylove Pink", DEFAULT_ACCENT, DEFAULT_TOP, DEFAULT_BOTTOM, DEFAULT_DIM),
    ThemeSpec("ready_indigo", "Midnight Indigo", 0xFFB39DFF.toInt(), 0xFF1A237E.toInt(), 0xFF7C4DFF.toInt(), 0.55f),
    ThemeSpec("ready_orchid", "Neon Orchid", 0xFFFF8AF5.toInt(), 0xFF4A148C.toInt(), 0xFFE040FB.toInt(), 0.55f),
    ThemeSpec("ready_emerald", "Emerald Night", 0xFF69F0AE.toInt(), 0xFF004D40.toInt(), 0xFF00BFA5.toInt(), 0.55f),
    ThemeSpec("ready_crimson", "Crimson Dusk", 0xFFFF8A80.toInt(), 0xFFB71C1C.toInt(), 0xFFFF5252.toInt(), 0.5f),
    ThemeSpec("ready_ocean", "Ocean", 0xFF80D8FF.toInt(), 0xFF01579B.toInt(), 0xFF81D4FA.toInt(), 0.5f)
)

/** Pilihan warna aksen di editor tema. */
val AccentChoices: List<Int> = listOf(
    DEFAULT_ACCENT,
    0xFFB39DFF.toInt(),
    0xFF80D8FF.toInt(),
    0xFF69F0AE.toInt(),
    0xFFFFD180.toInt(),
    0xFFFF8A80.toInt()
)

private const val SHARE_PREFIX = "maylove-theme:"

fun ThemeSpec.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("name", name)
    .put("accent", accent)
    .put("top", top)
    .put("bottom", bottom)
    .put("dim", dim.toDouble())
    .put("pinned", pinned)

fun themeFromJson(o: JSONObject): ThemeSpec? = try {
    ThemeSpec(
        id = o.optString("id").ifBlank { "t_${System.nanoTime()}" },
        name = o.getString("name").trim().take(40).ifBlank { "Tema" },
        accent = o.getInt("accent"),
        top = o.getInt("top"),
        bottom = o.getInt("bottom"),
        dim = o.getDouble("dim").toFloat().coerceIn(0f, 0.9f),
        pinned = o.optBoolean("pinned", false)
    )
} catch (_: Exception) {
    null
}

/** Batasi jumlah tema: buang yang terlama dan tidak di-pin; tema baru dan tema pinned dipertahankan. */
internal fun trimThemes(list: List<ThemeSpec>, max: Int = 30): List<ThemeSpec> {
    var excess = list.size - max
    if (excess <= 0) return list
    return list.filterIndexed { index, theme ->
        val drop = excess > 0 && !theme.pinned && index != list.lastIndex
        if (drop) excess--
        !drop
    }
}

fun encodeThemes(list: List<ThemeSpec>): String {
    val arr = JSONArray()
    list.forEach { arr.put(it.toJson()) }
    return arr.toString()
}

fun decodeThemes(text: String?): List<ThemeSpec> {
    if (text.isNullOrBlank()) return emptyList()
    return try {
        val arr = JSONArray(text)
        (0 until arr.length()).mapNotNull { themeFromJson(arr.getJSONObject(it)) }
    } catch (_: Exception) {
        emptyList()
    }
}

/** Teks yang dibagikan ke aplikasi lain; bisa ditempel kembali di Import. */
fun ThemeSpec.toShareText(): String = SHARE_PREFIX + toJson().toString()

/** Membaca teks hasil [toShareText]. Mengembalikan null jika bukan tema yang valid. */
/** Max characters of share payload body (JSON) accepted on import — blocks clipboard abuse. */
private const val MAX_SHARE_BODY_CHARS = 8_192

fun parseShareText(text: String?): ThemeSpec? {
    val body = text?.trim()?.takeIf { it.startsWith(SHARE_PREFIX) }?.removePrefix(SHARE_PREFIX) ?: return null
    if (body.length > MAX_SHARE_BODY_CHARS) return null
    return try {
        // Tema impor selalu mendapat ID baru agar tidak menimpa tema yang sudah ada.
        themeFromJson(JSONObject(body))?.copy(id = newEntityId("t"), pinned = false)
    } catch (_: Exception) {
        null
    }
}

/** True when this spec matches the live Home colors (within dim tolerance). */
fun ThemeSpec.matchesLive(accent: Int, top: Int, bottom: Int, dim: Float): Boolean =
    this.accent == accent &&
        this.top == top &&
        this.bottom == bottom &&
        kotlin.math.abs(this.dim - dim) < 0.03f

fun ThemeSpec.matchesLive(settings: LauncherSettings): Boolean =
    matchesLive(settings.themeAccent, settings.themeTop, settings.themeBottom, settings.themeDim)

/** Dim preset label for UI (English source; localized via dictionary). */
fun dimLabel(dim: Float): String = when {
    kotlin.math.abs(dim - DEFAULT_DIM) < 0.05f -> "Light"
    kotlin.math.abs(dim - 0.4f) < 0.05f -> "Medium"
    kotlin.math.abs(dim - 0.65f) < 0.05f -> "Dark"
    else -> "Custom"
}
