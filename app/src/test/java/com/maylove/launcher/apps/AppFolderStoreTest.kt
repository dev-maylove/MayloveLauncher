package com.maylove.launcher.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFolderStoreTest {
    @Test
    fun encode_decode_roundTrip() {
        val folders = listOf(
            AppFolderStore.Folder("f1", "Social", listOf("com.a", "com.b")),
            AppFolderStore.Folder("f2", "Tools", listOf("com.c"))
        )
        val json = AppFolderStore.encode(folders)
        val decoded = AppFolderStore.decode(json)
        assertEquals(2, decoded.size)
        assertEquals("Social", decoded[0].name)
        assertEquals(listOf("com.a", "com.b"), decoded[0].packages)
        assertEquals("Tools", decoded[1].name)
    }

    @Test
    fun decode_empty_and_invalid() {
        assertTrue(AppFolderStore.decode(null).isEmpty())
        assertTrue(AppFolderStore.decode("").isEmpty())
        assertTrue(AppFolderStore.decode("not-json").isEmpty())
    }
}
