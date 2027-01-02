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

    @Test
    fun wallpaperCacheBudgetIsSmallerOnLowRamDevices() {
        val normal = WallpaperImageStore.wallpaperCacheBudgetBytes(lowRam = false)
        val lowRam = WallpaperImageStore.wallpaperCacheBudgetBytes(lowRam = true)
        val normalPreview = WallpaperImageStore.wallpaperCacheBudgetBytes(lowRam = false, preview = true)
        val lowRamPreview = WallpaperImageStore.wallpaperCacheBudgetBytes(lowRam = true, preview = true)
        assertTrue(lowRam < normal)
        assertTrue(lowRamPreview < normalPreview)
        assertTrue(normalPreview < normal)
    }

    @Test
    fun oversizedWallpaperBitmapsAreNotRetainedInCache() {
        assertTrue(WallpaperImageStore.shouldCacheWallpaperBitmap(8L * 1024 * 1024, 12 * 1024 * 1024))
        assertFalse(WallpaperImageStore.shouldCacheWallpaperBitmap(16L * 1024 * 1024, 12 * 1024 * 1024))
        assertFalse(WallpaperImageStore.shouldCacheWallpaperBitmap(0L, 12 * 1024 * 1024))
    }

    @Test
    fun sampleSizeKeepsRequestedResolutionWhenSourceIsLarge() {
        // 4000x6000 photo → 1080x2400 request should sample by 2 (2000x3000), not 4.
        val sample = WallpaperImageStore.calculateInSampleSize(4000, 6000, 1080, 2400)
        assertTrue("expected 2, got $sample", sample == 2)
    }

    @Test
    fun sampleSizeIsOneWhenSourceFitsRequest() {
        val sample = WallpaperImageStore.calculateInSampleSize(900, 1600, 1080, 2400)
        assertTrue("expected 1, got $sample", sample == 1)
    }

    @Test
    fun sampleSizeCapsExtremePanoramas() {
        // 20000 edge must still be forced under ABSOLUTE_MAX_EDGE (4096).
        val sample = WallpaperImageStore.calculateInSampleSize(20000, 2000, 1080, 2400)
        assertTrue("sample $sample should keep width <= 4096", 20000 / sample <= 4096)
    }
}
