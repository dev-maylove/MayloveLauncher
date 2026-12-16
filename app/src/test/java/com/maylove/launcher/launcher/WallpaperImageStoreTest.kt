package com.maylove.launcher.launcher

import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperImageStoreTest {
    @Test
    fun copiesImageWithinConfiguredLimit() {
        val bytes = byteArrayOf(1, 2, 3, 4, 5)
        val file = File.createTempFile("maylove-wallpaper", ".test")
        try {
            val copied = FileOutputStream(file).use { output ->
                WallpaperImageStore.copyBounded(ByteArrayInputStream(bytes), output, 5)
            }
            assertTrue(copied)
            assertArrayEquals(bytes, file.readBytes())
        } finally {
            file.delete()
        }
    }

    @Test
    fun rejectsImageLargerThanLimit() {
        val file = File.createTempFile("maylove-wallpaper", ".test")
        try {
            val copied = FileOutputStream(file).use { output ->
                WallpaperImageStore.copyBounded(ByteArrayInputStream(byteArrayOf(1, 2, 3)), output, 2)
            }
            assertFalse(copied)
        } finally {
            file.delete()
        }
    }

    @Test
    fun rejectsEmptyImage() {
        val file = File.createTempFile("maylove-wallpaper", ".test")
        try {
            val copied = FileOutputStream(file).use { output ->
                WallpaperImageStore.copyBounded(ByteArrayInputStream(byteArrayOf()), output, 10)
            }
            assertFalse(copied)
        } finally {
            file.delete()
        }
    }
}
