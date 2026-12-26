package com.maylove.launcher.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveMotionPolicyTest {
    private fun profile(
        reduceMotion: Boolean = false,
        lowRam: Boolean = false,
        memoryClassMb: Int = 512,
        availableMemoryBytes: Long = 2L * 1024L * 1024L * 1024L,
        cores: Int = 8,
        powerSave: Boolean = false,
        lowBattery: Boolean = false,
        severeThermal: Boolean = false,
        moderateThermal: Boolean = false
    ) = resolveAdaptiveMotionProfile(
        reduceMotion, lowRam, memoryClassMb, availableMemoryBytes, cores,
        powerSave, lowBattery, severeThermal, moderateThermal
    )

    @Test fun lowRamDeviceDisablesExpensiveMotion() {
        val result = profile(lowRam = true)
        assertEquals("efficient", result.tier)
        assertFalse(result.enableParallax)
        assertFalse(result.enable3d)
    }

    @Test fun lowMemoryAndLowCoreCountUseEfficientTier() {
        val result = profile(memoryClassMb = 160, cores = 4)
        assertEquals("efficient", result.tier)
    }

    @Test fun reduceMotionOverridesPerformanceHardware() {
        val result = profile(reduceMotion = true)
        assertEquals("reduced", result.tier)
        assertFalse(result.enableParallax)
        assertFalse(result.enable3d)
        assertTrue(result.durationScale < 1f)
    }

    @Test fun capableDeviceUsesPerformanceTier() {
        val result = profile()
        assertEquals("performance", result.tier)
        assertTrue(result.enableParallax)
        assertTrue(result.enable3d)
    }
}
