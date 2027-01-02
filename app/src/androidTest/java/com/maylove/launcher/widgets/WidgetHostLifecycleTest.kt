package com.maylove.launcher.widgets

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises widget host ID allocation/deletion and persisted host-ID recovery on Android. */
@RunWith(AndroidJUnit4::class)
class WidgetHostLifecycleTest {
    @Test fun hostListeningCanRestartAcrossActivityLifecycle() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val host = LauncherWidgetHost(context)
        try {
            assertTrue("first start should connect", host.startListeningSafely())
            assertTrue("duplicate start should be idempotent", host.startListeningSafely())
            host.stopListeningSafely()
            host.stopListeningSafely()
            assertTrue("host should reconnect after stop", host.startListeningSafely())
        } finally {
            host.stopListeningSafely()
        }
    }

    @Test fun allocatedWidgetIdCanBePersistedRecoveredAndReleased() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val host = LauncherWidgetHost(context)
        val store = WidgetStore(context)
        assertTrue(host.startListeningSafely())
        val id = host.allocateWidgetId()
        try {
            assertTrue("Android must allocate a positive widget ID", id > 0)
            assertTrue("Widget ID must persist", store.add(id))
            assertTrue("A new store instance must recover the ID", WidgetStore(context).load().contains(id))
            assertTrue("Widget ID must be removable from persistent storage", store.remove(id))
            assertEquals(false, WidgetStore(context).load().contains(id))
        } finally {
            store.remove(id)
            host.removeWidget(id)
            host.stopListeningSafely()
        }
    }
}
