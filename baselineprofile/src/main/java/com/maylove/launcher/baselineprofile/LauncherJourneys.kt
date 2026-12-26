package com.maylove.launcher.baselineprofile

import android.os.SystemClock
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

/** Application ID launcher yang diukur/diprofilkan. */
const val TARGET_PACKAGE = "com.maylove.launcher"

// ---- Selektor ---------------------------------------------------------------------------------
// Semua berbasis contentDescription/teks yang sudah ada di UI, jadi tidak ada perubahan kode app.
// Pola memuat versi Indonesia dan Inggris karena bahasa aplikasi mengikuti pengaturan pengguna.

/** Awalan contentDescription root Home (HomeScreen, tag "home-gesture-surface"). */
private const val HOME_DESC_PREFIX = "Home."
private val OPEN_ALL_APPS = Pattern.compile("Buka semua aplikasi|Open all apps")
private val SEARCH_APPS = Pattern.compile("Cari aplikasi|Search apps")
private val CLOSE_SEARCH = Pattern.compile("Tutup pencarian|Close search")
private val DRAWER_SETTINGS = Pattern.compile("Pengaturan|Settings")
private val SETTINGS_PRODUCTIVITY = Pattern.compile("Productivity|Produktivitas")
private val TERMS_ACCEPT = Pattern.compile("Agree & Continue|Setuju & Lanjutkan")

private const val UI_TIMEOUT_MS = 5_000L
private const val HOME_TIMEOUT_MS = 10_000L

/** Syarat & Ketentuan hanya muncul pada peluncuran pertama; setelah diterima tersimpan di app. */
private object FirstRun {
    @Volatile var termsHandled = false
}

// ---- Langkah dasar -----------------------------------------------------------------------------

/** Menerima dialog Terms bila tampil. Aman dipanggil berulang. */
fun MacrobenchmarkScope.acceptTermsIfShown(timeoutMs: Long = 1_500L) {
    val checkbox = device.wait(Until.findObject(By.checkable(true)), timeoutMs) ?: return
    checkbox.click()
    val accept = device.wait(Until.findObject(By.text(TERMS_ACCEPT)), UI_TIMEOUT_MS)
    accept?.click()
    device.wait(Until.gone(By.text(TERMS_ACCEPT)), UI_TIMEOUT_MS)
}

/**
 * Memastikan Terms sudah diterima sebelum pengukuran dimulai, tanpa memengaruhi hasil: dipanggil di
 * setupBlock, dan proses dimatikan lagi agar start berikutnya tetap dingin.
 */
fun MacrobenchmarkScope.ensureTermsAccepted() {
    if (FirstRun.termsHandled) return
    pressHome()
    startActivityAndWait()
    acceptTermsIfShown()
    FirstRun.termsHandled = true
    killProcess()
}

fun MacrobenchmarkScope.waitForHome() {
    check(device.wait(Until.hasObject(By.descStartsWith(HOME_DESC_PREFIX)), HOME_TIMEOUT_MS)) {
        "Layar Home tidak muncul dalam ${HOME_TIMEOUT_MS}ms"
    }
}

/** Start dingin sampai Home benar-benar tampil. */
fun MacrobenchmarkScope.startLauncherAndWaitForHome() {
    pressHome()
    startActivityAndWait()
    acceptTermsIfShown()
    waitForHome()
}

// ---- Navigasi ----------------------------------------------------------------------------------

private fun MacrobenchmarkScope.homeIsGone(timeoutMs: Long): Boolean =
    device.wait(Until.gone(By.descStartsWith(HOME_DESC_PREFIX)), timeoutMs)

/**
 * Membuka daftar semua aplikasi. Urutan percobaan: tombol bunga (paling andal), gestur geser ke
 * atas, lalu tekan lama area kosong (jalur cadangan yang juga dipakai app).
 */
fun MacrobenchmarkScope.openAllApps() {
    val width = device.displayWidth
    val height = device.displayHeight

    device.findObject(By.desc(OPEN_ALL_APPS))?.click()
    if (homeIsGone(UI_TIMEOUT_MS)) return settle()

    device.swipe(width / 2, (height * 0.80f).toInt(), width / 2, (height * 0.25f).toInt(), 24)
    if (homeIsGone(UI_TIMEOUT_MS)) return settle()

    // Tekan lama = swipe di titik yang sama dengan banyak langkah.
    device.swipe(width / 2, (height * 0.62f).toInt(), width / 2, (height * 0.62f).toInt(), 200)
    check(homeIsGone(UI_TIMEOUT_MS)) { "Daftar semua aplikasi tidak terbuka" }
    settle()
}

/** Kembali ke Home dari layar mana pun di dalam launcher (maks. 4 kali Back). */
fun MacrobenchmarkScope.returnToHome() {
    repeat(4) {
        if (device.hasObject(By.descStartsWith(HOME_DESC_PREFIX))) return
        device.pressBack()
        device.wait(Until.hasObject(By.descStartsWith(HOME_DESC_PREFIX)), 1_500L)
    }
    waitForHome()
}

/** Beri waktu animasi bunga (bloom) selesai sebelum berinteraksi. */
private fun settle(ms: Long = 1_200L) {
    SystemClock.sleep(ms)
}

// ---- Interaksi di drawer ------------------------------------------------------------------------

/** Geser/pan di area bunga; menghasilkan frame saat gestur dan transformasi aktif. */
fun MacrobenchmarkScope.panDrawer(rounds: Int = 3) {
    val w = device.displayWidth
    val h = device.displayHeight
    repeat(rounds) {
        device.swipe(w / 2, (h * 0.62f).toInt(), w / 2 + w / 6, (h * 0.42f).toInt(), 30)
        device.swipe(w / 2 + w / 6, (h * 0.42f).toInt(), w / 2 - w / 6, (h * 0.62f).toInt(), 30)
    }
    device.waitForIdle()
}

/** Cubit buka/tutup pada drawer (zoom). Dibungkus runCatching: gestur multi-touch bergantung perangkat. */
fun MacrobenchmarkScope.pinchDrawer() {
    runCatching {
        val root = device.findObject(By.pkg(TARGET_PACKAGE).depth(0)) ?: return
        root.pinchOpen(0.5f, 600)
        SystemClock.sleep(300)
        root.pinchClose(0.5f, 600)
        device.waitForIdle()
    }
}

/** Buka pencarian, ketik [query], lalu tutup lagi. Dilewati bila kontrolnya tidak ditemukan. */
fun MacrobenchmarkScope.searchApps(query: String) {
    device.findObject(By.desc(SEARCH_APPS))?.click() ?: return
    val field = device.wait(Until.findObject(By.clazz("android.widget.EditText")), UI_TIMEOUT_MS)
    if (field != null) {
        field.text = query
        device.waitForIdle()
        SystemClock.sleep(600)
    }
    device.findObject(By.desc(CLOSE_SEARCH))?.click()
    device.waitForIdle()
}

// ---- Pengaturan --------------------------------------------------------------------------------

/** Dari drawer buka Pengaturan lewat tombol di header. */
fun MacrobenchmarkScope.openSettingsFromDrawer(): Boolean {
    val button = device.findObject(By.desc(DRAWER_SETTINGS)) ?: return false
    button.click()
    return device.wait(Until.hasObject(By.text(SETTINGS_PRODUCTIVITY)), UI_TIMEOUT_MS)
}

/** Scroll daftar Pengaturan bolak-balik. */
fun MacrobenchmarkScope.scrollSettings(rounds: Int = 3) {
    val w = device.displayWidth
    val h = device.displayHeight
    repeat(rounds) {
        device.swipe(w / 2, (h * 0.80f).toInt(), w / 2, (h * 0.25f).toInt(), 18)
        device.swipe(w / 2, (h * 0.25f).toInt(), w / 2, (h * 0.80f).toInt(), 18)
    }
    device.waitForIdle()
}

/** Masuk ke halaman Productivity lalu kembali. Dilewati bila barisnya tidak ada. */
fun MacrobenchmarkScope.visitProductivityPage() {
    device.findObject(By.text(SETTINGS_PRODUCTIVITY))?.click() ?: return
    device.waitForIdle()
    SystemClock.sleep(400)
    scrollSettings(rounds = 2)
    device.pressBack()
    device.waitForIdle()
}
