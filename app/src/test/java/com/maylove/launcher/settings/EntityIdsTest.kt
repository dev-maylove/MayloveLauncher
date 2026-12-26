package com.maylove.launcher.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EntityIdsTest {
    @Test
    fun ids_keep_their_prefix() {
        assertTrue(newEntityId("t").startsWith("t_"))
        assertTrue(newEntityId("f").startsWith("f_"))
    }

    @Test
    fun ids_created_in_the_same_millisecond_do_not_collide() {
        val ids = List(5_000) { newEntityId("t") }
        assertEquals(ids.size, ids.toSet().size)
    }
}
