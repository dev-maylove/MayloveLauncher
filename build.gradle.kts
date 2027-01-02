plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
    // Modul Baseline Profile + Macrobenchmark. Versi AGP harus sama dengan com.android.application.
    id("com.android.test") version "9.5.3" apply false
    // 1.5.x mendukung AGP 9 tanpa android.newDsl=false.
    id("androidx.baselineprofile") version "1.5.0" apply false
}
