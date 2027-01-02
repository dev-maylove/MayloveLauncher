package com.maylove.launcher.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Kelancaran frame (jank) untuk interaksi paling berat: drawer bunga, pencarian, dan Pengaturan.
 * Metrik utama: frameDurationCpuMs P50/P90/P95/P99 dan frameOverrunMs.
 */
@RunWith(AndroidJUnit4::class)
class FrameTimingBenchmarks {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun drawerNoCompilation() = drawer(CompilationMode.None())

    @Test
    fun drawerWithBaselineProfile() =
        drawer(CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.Require))

    @Test
    fun settingsNoCompilation() = settings(CompilationMode.None())

    @Test
    fun settingsWithBaselineProfile() =
        settings(CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.Require))

    private fun drawer(mode: CompilationMode) {
        rule.measureRepeated(
            packageName = TARGET_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = mode,
            iterations = 8,
            setupBlock = {
                ensureTermsAccepted()
                startLauncherAndWaitForHome()
            }
        ) {
            openAllApps()
            panDrawer()
            searchApps("a")
            returnToHome()
        }
    }

    private fun settings(mode: CompilationMode) {
        rule.measureRepeated(
            packageName = TARGET_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = mode,
            iterations = 8,
            setupBlock = {
                ensureTermsAccepted()
                startLauncherAndWaitForHome()
                openAllApps()
            }
        ) {
            check(openSettingsFromDrawer()) { "Layar Pengaturan tidak terbuka" }
            scrollSettings()
            visitProductivityPage()
            returnToHome()
        }
    }
}
