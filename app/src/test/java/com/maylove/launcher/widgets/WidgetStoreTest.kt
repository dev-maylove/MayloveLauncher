package com.maylove.launcher.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetStoreTest {
    @Test
    fun parses_comma_separated_ids_in_order() {
        assertEquals(listOf(3, 1, 2), parseWidgetIds("3,1,2"))
    }

    @Test
    fun ignores_blank_and_non_numeric_entries() {
        assertEquals(listOf(4, 5), parseWidgetIds(" 4 , x,,5 "))
    }

    @Test
    fun empty_or_null_input_gives_an_empty_list() {
        assertEquals(emptyList<Int>(), parseWidgetIds(""))
        assertEquals(emptyList<Int>(), parseWidgetIds(null))
    }

    @Test
    fun drops_duplicates_and_non_positive_ids() {
        assertEquals(listOf(3, 7), parseWidgetIds("3,3,0,-2,7"))
    }
}
