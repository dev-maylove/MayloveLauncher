> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Toolchain upgrade — 5 December 2026

> **Catatan status arsip:** dokumen ini merekam konfigurasi/target toolchain pada saat penulisannya, bukan konfigurasi aktif pada source tree dalam ZIP ini. Konfigurasi aktif yang diaudit adalah `app/build.gradle.kts` (AGP 8.7.3, Kotlin 2.0.21, compileSdk 35, JVM 17) dan `.github/workflows/android.yml` (Gradle 8.9, JDK 17). Jangan gunakan tabel/daftar versi di bawah sebagai instruksi build untuk arsip ini tanpa melakukan upgrade toolchain secara menyeluruh.

Updated from the previous V2 toolchain pin to the latest stable versions verified against official release pages:

- Gradle 9.8.1 → 9.9.3
- Android Gradle Plugin 9.4.1 → 9.5.3
- JDK 25 → JDK 26 (latest JDK supported by stable Gradle 9.9.3; JDK 27 is not yet supported as a Gradle runtime)
- Kotlin / Compose compiler remain 2.5.0 (latest stable)
- Android Studio line: Rabbit 2 / 2026.2.2
- Android API platform remains compileSdk 37; Build Tools remain 36.0.0

AGP 9.x built-in Kotlin remains enabled. The legacy Kotlin Android plugin stays removed to avoid the previously observed ClassCastException. Java/Kotlin bytecode remains JVM 17 intentionally; the build runs on JDK 26. `targetSdk` remains 35 to avoid silently changing app runtime behavior.

CI now installs JDK 26 and Gradle 9.9.3 in both test and APK jobs.

Static checks and ZIP integrity checks are performed for this archive. Android Gradle sync, tests, and APK assembly have not been executed in this environment.
