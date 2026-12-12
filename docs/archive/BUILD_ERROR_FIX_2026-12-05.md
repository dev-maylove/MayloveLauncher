> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Build Error Fix — 5 December 2026 (follow-up)

## Root cause from the latest CI log

Both `Build debug APK` and `Unit tests` failed while applying `org.jetbrains.kotlin.android`. The decisive diagnostic states that this plugin is not compatible with AGP's new DSL (`android.newDsl=true`). The stack then ends in a `ClassCastException` when Kotlin's compatibility check tries to cast the AGP application extension to the legacy `BaseExtension`.

This is a plugin integration failure, not an application Kotlin source error.

## Source/configuration repair

The project now uses AGP 9.x built-in Kotlin as intended by the Android migration guide:

- Removed `alias(libs.plugins.kotlin.android)` from `app/build.gradle.kts`.
- Removed the same plugin declaration from root `build.gradle.kts`.
- Removed the `kotlin-android` plugin entry from `gradle/libs.versions.toml`.
- Removed `android.builtInKotlin=false` from `gradle.properties`.
- Kept `org.jetbrains.kotlin.plugin.compose` at 2.5.0 to apply the Compose compiler and align the Kotlin Gradle plugin version.
- Retained Java/Kotlin bytecode target 17.

## Mutually compatible stable toolchain

| Component | Version |
|---|---:|
| Gradle | 9.8.1 |
| Android Gradle Plugin | 9.4.1 |
| Kotlin / Compose compiler plugin | 2.5.0 |
| JDK runtime | 25 LTS |
| compileSdk | 37 |
| Build Tools | 36.0.0 |
| targetSdk | 35 (unchanged) |

Gradle 9.9.3 is newer but Kotlin 2.5.0 is fully supported only through Gradle 9.8.1. Kotlin 2.5.0 is also fully supported through AGP 9.4.1. The chosen set therefore prioritizes the newest fully supported combination rather than independent latest version numbers.

## CI workflow

Both jobs use JDK 25, Gradle 9.8.1, Android SDK Platform 37, Build Tools 36.0.0, and current platform-tools. They run unit tests and debug APK assembly independently.

## Verification

ZIP integrity and static configuration checks can be performed in this environment. Android Gradle sync, Kotlin compilation, tests, and APK assembly are not claimed as successful until the updated GitHub Actions workflow completes successfully.
