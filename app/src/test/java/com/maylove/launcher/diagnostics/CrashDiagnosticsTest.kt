package com.maylove.launcher.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashDiagnosticsTest {
    @Test
    fun exit_reason_names_cover_memory_and_anr() {
        assertEquals("LOW_MEMORY", exitReasonName(3))
        assertEquals("ANR", exitReasonName(6))
        assertEquals("CRASH_NATIVE", exitReasonName(5))
        assertEquals("REASON_99", exitReasonName(99))
    }

    @Test
    fun crash_report_keeps_header_and_truncates_stack_trace() {
        val stack = "java.lang.OutOfMemoryError\n" + "\tat x.y.Z.call(Z.kt:1)\n".repeat(2_000)
        val report = formatCrashReport(
            time = "2026-12-25 10:00:00", thread = "main", version = "1.0 (1)", device = "Test Device",
            uptimeMinutes = 4_320, heapUsedMb = 250, heapMaxMb = 256, nativeHeapMb = 90,
            stackTrace = stack, maxChars = 1_000
        )
        assertTrue(report.length <= 1_000)
        assertTrue(report.contains("Process uptime: 4320 min"))
        assertTrue(report.contains("Java heap: 250 / 256 MB"))
        assertTrue(report.contains("OutOfMemoryError"))
    }

    @Test
    fun crash_report_with_tiny_limit_does_not_throw() {
        val report = formatCrashReport("t", "main", "v", "d", 1, 1, 1, 1, "stack", maxChars = 5)
        assertTrue(report.startsWith("Time: t"))
    }
}
