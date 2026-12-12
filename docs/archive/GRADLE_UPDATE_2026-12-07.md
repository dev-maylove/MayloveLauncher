> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Gradle update - 7 December 2026

- Updated both Android CI jobs from Gradle 8.9 to Gradle 9.9.3.
- Kept Android Gradle Plugin 8.7.3 and Kotlin 2.0.21 unchanged to avoid an unrelated toolchain migration.
- JDK 17 remains the CI runtime.

This is a compatible Gradle 8.x maintenance update for the project's existing AGP 8.7.3 toolchain. It addresses the obsolete 8.9 CI pin without combining it with an AGP/Kotlin major-version migration.

Validation in this environment: workflow configuration and ZIP integrity inspected. Gradle sync, unit tests, and APK assembly must still be confirmed by GitHub Actions.
