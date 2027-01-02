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

    @Test
    fun replaceAll_roundTrip_viaEncodeDecode() {
        val folders = listOf(AppFolderStore.Folder("f9", "Games", listOf("com.game")))
        val encoded = AppFolderStore.encode(folders)
        val decoded = AppFolderStore.decode(encoded)
        assertEquals(1, decoded.size)
        assertEquals("Games", decoded[0].name)
        assertEquals(listOf("com.game"), decoded[0].packages)
    }
    @Test
    fun pruneFolders_removesUninstalledPackagesAndEmptyFolders() {
        val folders = listOf(
            AppFolderStore.Folder("f1", "Social", listOf("com.keep", "com.removed")),
            AppFolderStore.Folder("f2", "Empty after prune", listOf("com.gone"))
        )

        val result = AppFolderStore.pruneFolders(folders, setOf("com.keep"))

        assertEquals(1, result.size)
        assertEquals("f1", result.single().id)
        assertEquals(listOf("com.keep"), result.single().packages)
    }

    @Test
    fun removePackages_keepsFoldersThatWereAlreadyEmpty() {
        val folders = listOf(
            AppFolderStore.Folder("f1", "New", emptyList()),
            AppFolderStore.Folder("f2", "Old", listOf("com.gone"))
        )

        val result = AppFolderStore.removePackages(folders) { it == "com.gone" }

        assertEquals(listOf("f1"), result.map { it.id })
    }
}
