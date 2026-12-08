> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Build fix — compileSdk 37.2 (Android 17 QPR2)

## Root cause (from CI log `checkDebugAarMetadata`)

Multiple AndroidX / Compose AARs (e.g. `material3-android:1.5.0`, `core-ktx:1.19.1`, Compose UI 1.13.x) declare:

> requires libraries and applications that depend on it to compile against version **37 or later** of the Android APIs.  
> `:app` is currently compiled against **android-36**.  
> Recommended action: Update this project to use a newer `compileSdk` of at least 37, **for example 37.2**.

The previous attempt that only installed `platforms;android-36` (or the non-existent package name `platforms;android-37`) therefore still failed.

## Correct package names (verified from `sdkmanager --list_installed` on the runner)

| Package                    | Present on runner |
|----------------------------|-------------------|
| `platforms;android-36`     | yes               |
| `platforms;android-37`     | **no**            |
| `platforms;android-37.0`   | yes               |
| `platforms;android-37.1`   | yes               |
| `platforms;android-37.2`   | yes (recommended) |

## Changes applied

1. **`app/build.gradle.kts`** — use the AGP 9 minor-API DSL required for 37.2:

```kotlin
compileSdk {
    version = release(37) {
        minorApiLevel = 2
    }
}
```

2. **`.github/workflows/android.yml`** (both jobs) — install the matching platform:

```bash
sdkmanager --install "platforms;android-37.2" "build-tools;36.0.0" "platform-tools"
```

3. `targetSdk` intentionally left at **35** so runtime behaviour does not change.

## Validation

- Static: no remaining `compileSdk = 36` or `platforms;android-36` / `platforms;android-37` references.
- The first successful CI run after this change is the definitive confirmation.
