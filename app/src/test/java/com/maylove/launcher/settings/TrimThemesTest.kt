package com.maylove.launcher.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class TrimThemesTest {
    private fun theme(id: String, pinned: Boolean = false) = ThemeSpec(id, id, 0, 0, 0, 0f, pinned)

    @Test
    fun dropsOldestUnpinnedFirst() {
        val result = trimThemes(listOf(theme("a", pinned = true), theme("b"), theme("c"), theme("d")), max = 3)
        assertEquals(listOf("a", "c", "d"), result.map { it.id })
    }
}
