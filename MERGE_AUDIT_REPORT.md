# MaYlove Launcher — Merge & Deep Review Report

## Inputs
- `MayloveLauncher_audited_fixed.zip` (audit baseline)
- `MayloveLauncher-fixed.aaf` (AAF changes)

Both input archives passed ZIP integrity checks before merging.

## Merge decisions

### Adopted from AAF
- `AdaptiveMotionEngine.kt`: use typed `getSystemService(Class)` lookups and a conservative efficient profile if ActivityManager or PowerManager is unavailable.
- `QuickLock.kt`: use typed DevicePolicyManager lookup and fail explicitly if the service is unavailable instead of an unchecked cast.
- `Localization.kt` and `res/values/strings.xml`: distinguish “Selamat sore” (`Good evening`) from “Selamat malam” (`Good night`).
- `HomeExtras.kt`: localize the fallback title for untitled agenda events.

### Kept from audited ZIP
- `WallpaperImageStore.kt`: bounded bitmap sampling and cleanup of incomplete `.part` files after failed writes/renames.
- `ThemeSettingsPages.kt`: separate loading from decode/provider failure so a broken or revoked photo URI does not display an endless loading state.
- `LocalizationTest.kt`: retained bilingual regression tests for dialogs/widget labels and wallpaper decode failure messages.
- Existing camera/Permissions implementation and Favorite MaYLoVE branding.

### Favorite animation refinement
- Replaced per-frame Paint/LinearGradient allocation with `drawWithCache`-cached paints and shader.
- Added restrained layered halo, gradient wordmark, light outline, and responsive fit-to-width scaling.
- Preserved the four-second reveal timeline and non-interactive overlay so launcher gestures remain available.

## Checks performed
- Both source archives: ZIP integrity check passed.
- Merged output: ZIP integrity check passed.
- Android manifest and XML resources: parsed for well-formed XML.
- Source presence checks: camera permission declarations, Favorite MaYLoVE reveal, and bilingual regression tests confirmed in merged tree.
- Source diff review: merged only selected AAF improvements; audited wallpaper safety and tests were retained.

## Checks not completed
- `./gradlew testDebugUnitTest assembleDebug` was attempted. The Gradle wrapper could not download Gradle because `services.gradle.org` could not be resolved (DNS/network unavailable). Therefore Kotlin compilation, JVM unit tests, and APK assembly remain unverified.
- Android instrumentation tests were not run because no Android device/emulator is attached to this environment.
- Camera capture, runtime permission prompts, wallpaper persistence, and animation frame-rate still require on-device verification.

## Recommended device test checklist
1. Switch Indonesian ↔ English and inspect all settings, dialogs, widget labels, and empty/error states.
2. Grant/deny/revoke camera permission; capture a photo, save it, relaunch, and confirm wallpaper persistence.
3. Open/close Favorite repeatedly and rapidly; verify the four-second MaYLoVE reveal, touch pass-through, and no stuck animation.
4. Test on a low-memory device and with Android battery saver enabled.
5. Enable/disable device admin and verify Quick Lock's unavailable-service path is handled clearly.
