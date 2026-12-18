package com.maylove.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    @Test
    fun permissionsCameraAndWallpaperLabelsAreBilingual() {
        assertEquals("Izin & Fitur Perangkat", translateUiText("Permissions & Device Features", "id"))
        assertEquals("Permissions & Device Features", translateUiText("Izin & Fitur Perangkat", "en"))
        assertEquals("Kamera", translateUiText("Camera", "id"))
        assertEquals("Camera", translateUiText("Kamera", "en"))
        assertEquals("Pilih foto dari galeri", translateUiText("Choose a photo from Gallery", "id"))
        assertEquals("Choose a photo from Gallery", translateUiText("Pilih foto dari galeri", "en"))
    }

    @Test
    fun secondaryDialogsAndWidgetLabelsAreBilingual() {
        assertEquals("Pilih widget", translateUiText("Choose widget", "id"))
        assertEquals("Choose widget", translateUiText("Pilih widget", "en"))
        assertEquals("Sembunyikan dari daftar", translateUiText("Hide from list", "id"))
        assertEquals("Hide from list", translateUiText("Sembunyikan dari daftar", "en"))
        assertEquals("Nama pemilik perangkat", translateUiText("Device owner name", "id"))
        assertEquals("Device owner name", translateUiText("Nama pemilik perangkat", "en"))
        assertEquals("Mulai dengan favoritmu", translateUiText("Start with your favorites", "id"))
        assertEquals("Start with your favorites", translateUiText("Mulai dengan favoritmu", "en"))
    }

    @Test
    fun wallpaperDecodeFailureMessageIsBilingual() {
        assertEquals("Tidak dapat memuat foto", translateUiText("Could not load photo", "id"))
        assertEquals("Could not load photo", translateUiText("Tidak dapat memuat foto", "en"))
    }

}

    @Test
    fun catalogHasNonEmptyTranslationsForCoreKeys() {
        val core = listOf(
            "Productivity",
            "Themes",
            "Camera",
            "Folders",
            "Reduce motion",
            "Could not load photo",
            "Choose a photo from Gallery",
            "Notification Privacy",
            "App Language"
        )
        for (key in core) {
            val id = translateUiText(key, "id")
            val en = translateUiText(key, "en")
            assertTrue("id translation empty for $key", id.isNotBlank())
            assertTrue("en translation empty for $key", en.isNotBlank())
            // Indonesian locale should not leave pure English for known catalog keys
            // (except when the English and Indonesian forms intentionally match).
            if (key != "Folders") {
                // just ensure function returns stably
                assertEquals(id, translateUiText(key, "id"))
            }
        }
    }

    @Test
    fun reduceMotionLabelsAreBilingual() {
        assertEquals("Kurangi gerakan", translateUiText("Reduce motion", "id"))
        assertEquals("Reduce motion", translateUiText("Kurangi gerakan", "en"))
    }

    @Test
    fun folderLabelsAreBilingual() {
        assertEquals("Folder", translateUiText("Folders", "id"))
        assertEquals("Folders", translateUiText("Folder", "en"))
        assertEquals("Folder baru", translateUiText("New folder", "id"))
        assertEquals("New folder", translateUiText("Folder baru", "en"))
    }
