package com.maylove.launcher.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeSpecTest {
    private val sample = ThemeSpec("t_1", "Tema Uji", 0xFF112233.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0.4f)

    @Test
    fun share_text_round_trips_with_new_id() {
        val parsed = parseShareText(sample.toShareText())!!
        assertEquals(sample.name, parsed.name)
        assertEquals(sample.accent, parsed.accent)
        assertEquals(sample.top, parsed.top)
        assertEquals(sample.bottom, parsed.bottom)
        assertEquals(sample.dim, parsed.dim, 0.001f)
        // ID baru, agar impor tidak menimpa tema yang sudah ada.
        assertNotEquals(sample.id, parsed.id)
    }

    @Test
    fun parse_rejects_text_that_is_not_a_theme() {
        assertNull(parseShareText(null))
        assertNull(parseShareText("halo dunia"))
        assertNull(parseShareText("maylove-theme:{bukan json"))
        assertNull(parseShareText("maylove-theme:{\"name\":\"x\"}"))
    }

    @Test
    fun dim_is_clamped_when_reading() {
        val text = sample.copy(dim = 5f).toJson().toString()
        val parsed = themeFromJson(org.json.JSONObject(text))!!
        assertTrue(parsed.dim <= 0.9f)
    }

    @Test
    fun theme_list_round_trips_and_survives_garbage() {
        val list = listOf(sample, sample.copy(id = "t_2", name = "Dua"))
        assertEquals(list.map { it.name }, decodeThemes(encodeThemes(list)).map { it.name })
        assertTrue(decodeThemes(null).isEmpty())
        assertTrue(decodeThemes("bukan json").isEmpty())
    }

    @Test
    fun cyber_aurora_is_the_default_and_maylove_pink_remains_available() {
        assertEquals("Cyber Aurora", ReadyThemes.first().name)
        assertEquals(DEFAULT_ACCENT, ReadyThemes.first().accent)
        assertTrue(ReadyThemes.any { it.name == "Maylove Pink" })
    }

    @Test
    fun ready_themes_have_unique_ids() {
        assertEquals(ReadyThemes.size, ReadyThemes.map { it.id }.toSet().size)
    }
}
