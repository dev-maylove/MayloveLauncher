## 1.4.8 (CI instrumentation fix)

- Fixed the Android instrumentation workflow script: `android-emulator-runner` invokes script lines through `/usr/bin/sh`, so the multiline brace group was being executed as an incomplete standalone command.
- Reworked emulator diagnostics and instrumentation invocation into shell commands compatible with that runner behavior.
- Kept Gradle's instrumentation exit code and log capture in one shell invocation so diagnostics are preserved and the job still reports test failures correctly.

# Changelog

## 1.4.7
- Hardened GitHub Actions instrumentation diagnostics so an artifact is created before emulator startup and remains available when emulator startup or UI tests fail.
- Captured the complete Gradle instrumentation log, emulator information, logcat, and test exit code in a stable workspace path.
- Disabled Gradle cache use only for the instrumentation job to avoid concurrent cache reservation conflicts; unit-test and APK-build jobs retain normal cache behavior.
- Kept UI and widget instrumentation tests enabled.

## 1.4.6
- Added always-uploaded Android instrumentation diagnostics, including Gradle test reports and emulator logcat, so failed UI tests can be diagnosed from GitHub Actions artifacts.
- Kept instrumentation test failures visible; tests are not skipped or disabled.

## 1.4.4
- Fixed CI cleanup so legacy MaYlove Voice service sources and accessibility resources are removed before Android resource linking and Kotlin compilation.
- Added a strict post-cleanup guard in every CI job to fail early if legacy Voice symbols or dependencies remain.
- Bumped app version to 1.4.4 (versionCode 18).

## 1.4.3
- Fix Compose UI test compilation by removing the invalid `assertExists` import and replacing unavailable `onFirst()` collection usage with a single-node matcher.
- Extend CI cleanup to remove obsolete Voice packages from main, unit-test, and instrumentation-test source sets before compiling.
- Verify that legacy Voice command symbols and dependencies cannot remain in any app source set.
- Increase the software-emulated Android boot allowance to 20 minutes and disable system animations for more reliable UI tests.
- Keep the production launcher free of Voice controls and preserve the Flower App Drawer.

## 1.4.2
- Remove legacy MaYlove Voice source, accessibility metadata, and obsolete sherpa-onnx/k2fsa dependency declarations before CI build.
- Add an idempotent cleanup/verification script and run it in unit-test, APK-build, and instrumentation jobs.
- Fix stale repository files that caused unresolved `k2fsa` imports and missing `maylove_voice_accessibility_description` resource errors.
- Keep the launcher baseline without voice-control features.

## 1.4.1
- Fix CI permission denied by preserving executable permission on `gradlew` and applying `chmod +x` after source archive extraction.
- Allow Android emulator CI to use TCG software CPU emulation on runners without KVM acceleration.
- Increase emulator boot timeout to reduce false failures on slower hosted runners.

# Changelog

## 1.4.0
- Removed the alphabetical index feature and its source component. Flower App Drawer remains the primary app discovery experience.
- Added privacy-first notification display: notification counts only by default; title/body previews require explicit opt-in.
- Added Android instrumentation smoke tests for Home → Flower App Drawer → Back navigation and AppWidgetHost ID lifecycle.
- Added emulator instrumentation CI job alongside unit tests and debug APK build.
- Reduced app icon cache footprint (48 entries, 128px rasterization) and tuned motion profile for low-memory devices.
- Added a pinned Gradle 9.9.4 bootstrap launcher for Termux/Linux and Windows. The official Gradle wrapper JAR could not be fetched in this offline environment; see README for the limitation.

## 1.3.3
- Previous deep-audit baseline.


## 1.4.5
- Fixed GitHub Actions Bash syntax in the legacy Voice cleanup verification for all CI jobs.
- Kept the post-cleanup guard while using recursive grep without escaped shell parentheses.
