package com.maylove.launcher.launcher

import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlowerLayoutTest {
    private val width = 1080f
    private val height = 2340f
    private val side = minOf(width, height) * 0.94f

    private fun layout(count: Int, favorites: Int = 0): FlowerLayout {
        val button = (side * 0.148f).coerceIn(side * 0.12f, side * 0.18f)
        val originY = height - button - button * 0.35f + button * 0.5f
        return fitFlowerLayout(count, favorites, width, height, side, width / 2f, originY, button * 0.55f)
    }

    @Test
    fun every_app_gets_a_slot_even_when_the_drawer_is_very_dense() {
        for (count in listOf(1, 5, 40, 120, 200, 250, 300)) {
            assertEquals("count=$count", count, layout(count).slots.size)
        }
    }

    @Test
    fun small_drawers_keep_the_base_icon_size() {
        assertEquals(flowerIconSizeForCount(20, side), layout(20).iconPx, 0.001f)
    }

    @Test
    fun dense_drawers_shrink_icons_instead_of_dropping_apps() {
        assertTrue(layout(300).iconPx < flowerIconSizeForCount(300, side))
    }

    @Test
    fun slots_never_overlap() {
        val l = layout(150, favorites = 6)
        val minDistance = l.iconPx * 1.32f - 0.5f
        for (i in l.slots.indices) {
            for (j in i + 1 until l.slots.size) {
                val a = l.slots[i]
                val b = l.slots[j]
                assertTrue("slot $i/$j too close", hypot(a.x - b.x, a.y - b.y) >= minDistance)
            }
        }
    }
}
