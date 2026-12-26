package com.maylove.launcher.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PingPongFractionTest {
    private val period = 9_000L

    @Test
    fun rises_then_falls_over_two_periods() {
        assertEquals(0f, pingPongFraction(0, period), 1e-6f)
        assertEquals(0.5f, pingPongFraction(period / 2, period), 1e-6f)
        assertEquals(1f, pingPongFraction(period, period), 1e-6f)
        assertEquals(0.5f, pingPongFraction(period + period / 2, period), 1e-6f)
    }

    @Test
    fun repeats_after_two_periods() {
        assertEquals(0f, pingPongFraction(2 * period, period), 1e-6f)
        assertEquals(0.25f, pingPongFraction(2 * period + period / 4, period), 1e-6f)
        assertEquals(1f, pingPongFraction(5 * period, period), 1e-6f)
    }

    @Test
    fun stays_within_zero_and_one() {
        for (t in 0L..40_000L step 137L) {
            val f = pingPongFraction(t, period)
            assertTrue("out of range at $t: $f", f in 0f..1f)
        }
    }

    @Test
    fun invalid_period_returns_zero() {
        assertEquals(0f, pingPongFraction(1_234, 0), 0f)
        assertEquals(0f, pingPongFraction(1_234, -5), 0f)
    }
}
