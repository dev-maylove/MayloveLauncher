# Toolchain — latest mutually compatible stable set (5 December 2026)

The goal is not to pin the newest number for each component independently. The project uses the newest stable versions that are fully supported together by the official Kotlin/Android compatibility matrices.

| Component | Version | Selection |
|---|---:|---|
| Gradle | 9.8.1 | Maximum fully supported by Kotlin Gradle Plugin 2.5.0 |
| Android Gradle Plugin | 9.4.1 | Maximum AGP fully supported by Kotlin Gradle Plugin 2.5.0 |
| Kotlin | 2.5.0 | Latest stable Kotlin release |
| Compose compiler plugin | 2.5.0 | Same Kotlin release line |
| JDK | 25 LTS | Current LTS runtime; bytecode target remains Java 17 |
| compileSdk | 37 | Current stable Android API platform used by this source |
| targetSdk | 35 | Kept unchanged to avoid silently changing runtime/permission behavior |
| Build Tools | 36.0.0 | Pinned SDK build-tools package for this AGP configuration |
| Android SDK Platform Tools | Latest stable from sdkmanager | Installed as `platform-tools` in CI |

## Why Gradle 9.8.1 instead of 9.9.3?

Gradle 9.9.3 is the latest stable Gradle release, but Kotlin 2.5.0's official compatibility matrix lists Gradle 8.14–9.8.1 as fully supported. The project therefore uses 9.8.1 to avoid moving beyond the tested compatibility range. This is the newest fully supported Gradle version for Kotlin 2.5.0.

## Why AGP 9.4.1?

Kotlin 2.5.0's official compatibility matrix lists AGP 8.8.2–9.4.1 as fully supported. A newer AGP release is not selected until Kotlin's compatibility matrix confirms support for it. This avoids repeating the prior mismatch.

## Fix for the CI failure

The log showed `Failed to apply plugin 'org.jetbrains.kotlin.android'`, followed by a `ClassCastException` while AGP's new DSL was enabled. AGP 9.x has built-in Kotlin support. The project is migrated accordingly:

- Removed `org.jetbrains.kotlin.android` from the root and app plugin blocks.
- Removed the `kotlin-android` alias from `gradle/libs.versions.toml`.
- Removed `android.builtInKotlin=false`, allowing AGP built-in Kotlin to remain enabled.
- Kept `org.jetbrains.kotlin.plugin.compose` 2.5.0. This Compose plugin aligns the Kotlin Gradle plugin to 2.5.0 while built-in Kotlin is active.
- Kept `kotlin.compilerOptions` and Java/Kotlin bytecode target 17.

No `kotlin-kapt` plugin is used in this project, so no KAPT migration is required.

## CI

Both jobs install the same JDK, Android SDK packages, and Gradle version. They run:
- `:app:testDebugUnitTest`
- `:app:assembleDebug`

The CI prints Java, Gradle, and installed SDK versions before running tasks.

## Verification status

The workflow and Gradle configuration were statically inspected and updated. This environment does not have the Android SDK or Gradle distribution installed, so Gradle sync, Kotlin compilation, unit tests, and APK assembly have not been executed here. CI must pass before the APK can be called verified.
