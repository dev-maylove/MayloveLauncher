package com.maylove.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalizationTest {
    @Test
    fun settingsLabelsFollowSelectedLanguage() {
        assertEquals("Produktivitas", translateUiText("Productivity", "id"))
        assertEquals("Productivity", translateUiText("Productivity", "en"))
        assertEquals("Bahasa Aplikasi", translateUiText("App Language", "id"))
        assertEquals("App Language", translateUiText("App Language", "en"))
    }

    @Test
    fun mixedIndonesianHelpTextIsFullyLocalized() {
        val source = "Atur cara bunga mekar di App Drawer. Perubahan langsung terasa saat kamu buka daftar aplikasi."
        assertEquals(
            "Atur cara bunga mekar di Daftar Aplikasi. Perubahan langsung terlihat saat kamu membukanya.",
            translateUiText(source, "id")
        )
        assertEquals(
            "Customize how the flower blooms in the App Drawer. Changes take effect when you open the app list.",
            translateUiText(source, "en")
        )
    }

    @Test
    fun greetingsFollowInAppLanguage() {
        assertEquals("Selamat pagi", translateUiText("Good morning", "id"))
        assertEquals("Good morning", translateUiText("Selamat pagi", "en"))
    }

    @Test
    fun dynamicThemeMessagesAreLocalized() {
        assertEquals("Tema “Pink” diterapkan", translateUiText("Tema “Pink” diterapkan", "id"))
        assertEquals("Theme “Pink” applied", translateUiText("Tema “Pink” diterapkan", "en"))
    }

    @Test
    fun addedPageStringsFollowSelectedLanguage() {
        assertEquals("Privasi Notifikasi", translateUiText("Notification Privacy", "id"))
        assertEquals("Open all apps", translateUiText("Buka semua aplikasi", "en"))
    }
}
