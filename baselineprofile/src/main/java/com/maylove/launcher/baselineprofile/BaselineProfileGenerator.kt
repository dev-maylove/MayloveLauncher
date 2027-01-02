package com.maylove.launcher.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Membuat Baseline Profile + Startup Profile untuk MaYlove Launcher.
 *
 * Jalankan di perangkat/emulator API 28+:
 *   ./gradlew :app:generateBaselineProfile
 * Hasil ditulis ke app/src/main/generated/baselineProfiles/ (commit ke git).
 *
 * Dua tes sengaja dipisah: startup profile hanya berisi jalur start (untuk dex layout), sedangkan
 * baseline profile mencakup semua interaksi yang sering dipakai.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    /** Jalur start dingin sampai Home tampil. */
    @Test
    fun startupProfile() {
        rule.collect(
            packageName = TARGET_PACKAGE,
            includeInStartupProfile = true
        ) {
            startLauncherAndWaitForHome()
        }
    }

    /** Start + drawer bunga + pencarian + Pengaturan. */
    @Test
    fun userJourneyProfile() {
        rule.collect(packageName = TARGET_PACKAGE) {
            startLauncherAndWaitForHome()

            // Drawer bunga: buka, pan, zoom, cari.
            openAllApps()
            panDrawer()
            pinchDrawer()
            searchApps("a")

            // Pengaturan: daftar utama dan satu sub-halaman.
            if (openSettingsFromDrawer()) {
                scrollSettings()
                visitProductivityPage()
            }

            returnToHome()
        }
    }
}
