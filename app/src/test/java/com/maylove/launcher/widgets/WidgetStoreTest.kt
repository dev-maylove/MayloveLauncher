package com.maylove.launcher.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetStoreTest {
    @Test fun removesMalformedAndNonPositiveIds() {
        assertEquals(listOf(12, 45), parseWidgetIds("12, bad, 0, -4, 45"))
    }

    @Test fun removesDuplicatesAndWhitespace() {
        assertEquals(listOf(7, 8), parseWidgetIds(" 7,7, 8 ,"))
    }

    @Test fun handlesNullAndEmptyStorage() {
        assertEquals(emptyList<Int>(), parseWidgetIds(null))
        assertEquals(emptyList<Int>(), parseWidgetIds(""))
    }
}
