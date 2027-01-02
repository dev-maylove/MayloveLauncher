package com.maylove.launcher.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Waktu start (dingin) launcher dengan dan tanpa Baseline Profile.
 *
 *   ./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest
 *   (atau jalankan kelas ini dari Android Studio memakai varian benchmarkRelease)
 *
 * `startupWithBaselineProfile` mensyaratkan profil sudah dibuat dan masuk ke APK; jalankan
 * `:app:generateBaselineProfile` lebih dulu.
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmarks {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun startupNoCompilation() = startup(CompilationMode.None())

    @Test
    fun startupWithBaselineProfile() =
        startup(CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.Require))

    private fun startup(mode: CompilationMode) {
        rule.measureRepeated(
            packageName = TARGET_PACKAGE,
            metrics = listOf(StartupTimingMetric()),
            compilationMode = mode,
            startupMode = StartupMode.COLD,
            iterations = 10,
            setupBlock = {
                ensureTermsAccepted()
                pressHome()
            }
        ) {
            startActivityAndWait()
            waitForHome()
        }
    }
}
