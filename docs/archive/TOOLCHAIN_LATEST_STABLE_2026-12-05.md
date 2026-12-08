> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Toolchain — latest stable versions verified 5 December 2026

> **Catatan status arsip:** dokumen ini merekam konfigurasi/target toolchain pada saat penulisannya, bukan konfigurasi aktif pada source tree dalam ZIP ini. Konfigurasi aktif yang diaudit adalah `app/build.gradle.kts` (AGP 8.7.3, Kotlin 2.0.21, compileSdk 35, JVM 17) dan `.github/workflows/android.yml` (Gradle 8.9, JDK 17). Jangan gunakan tabel/daftar versi di bawah sebagai instruksi build untuk arsip ini tanpa melakukan upgrade toolchain secara menyeluruh.

User requirement: use the latest stable/GA toolchain releases available on the verification date, not preview, beta, RC, or nightly builds.

| Component | Version | Notes |
|---|---:|---|
| Gradle | **9.9.3** | Latest stable Gradle release (27 Nov 2026); AGP 9.5 requires at least Gradle 9.6.0. |
| Android Gradle Plugin | **9.5.3** | Current AGP patch release listed by Android Developers. |
| Kotlin | **2.5.0** | Latest stable Kotlin release (2 Dec 2026). |
| Compose compiler plugin | **2.5.0** | Kept aligned with Kotlin 2.5.0. |
| Build JDK | **26** | Latest JDK supported for running stable Gradle 9.9.3. JDK 27 is newer but not yet supported as a Gradle runtime. |
| Android Studio | **Rabbit 2 / 2026.2.2** | Current stable IDE line; compatible with AGP 9.5.x. |
| compileSdk | **37** | Android API 37 platform; targetSdk intentionally remains 35. |
| Android Build Tools | **36.0.0** | Latest stable SDK Build Tools package documented for this setup. |
| Android Platform Tools | **Latest stable** | Installed by sdkmanager in CI. |
| Android command-line tools | **Latest stable** | Installed by setup-android action. |

## Compatibility choices

- Gradle 9.9.3 is newer than the previous 9.8.1 pin and supports running on JDK 26 (Gradle 9.4.0+).
- AGP 9.5.3 requires Gradle 9.6.0 or newer; Gradle 9.9.3 satisfies this requirement.
- Kotlin 2.5.0 is the latest stable Kotlin release. AGP 9.x built-in Kotlin remains enabled; the legacy `org.jetbrains.kotlin.android` plugin is intentionally absent to avoid the previous plugin/DSL ClassCastException.
- `org.jetbrains.kotlin.plugin.compose` remains explicitly pinned to 2.5.0 to match the Kotlin compiler.
- JDK 26 runs Gradle/AGP in CI. JDK 27 is a newer GA release, but the Gradle 9.9.3 compatibility matrix does not yet support running Gradle on JVM 27; choosing it would violate the requirement for a stable, supported build. Java/Kotlin bytecode compatibility remains JVM 17; this is intentional for Android runtime compatibility and is not an outdated build JDK.
- `targetSdk = 35` is deliberately unchanged. Updating target SDK can change runtime permissions and platform behavior; it is an app behavior decision, not merely a build-toolchain update.

## CI toolchain

Both CI jobs use the same JDK 26, Android SDK Platform 37, Build Tools 36.0.0, and Gradle 9.9.3. The workflow reports Java, Gradle, and installed SDK versions before running unit tests or assembling the debug APK.

## Verification status

The version declarations and CI workflow have been updated and statically inspected. This environment does not have Android SDK/Gradle installed, so Gradle sync, Kotlin compilation, unit tests, and APK assembly have not been run here. The first CI run must pass before the APK can be described as verified.
