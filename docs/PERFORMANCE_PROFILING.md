# MayLove Launcher: profiling and compatibility validation

## Build and unit tests

Run with JDK 17 and Android SDK platform/build-tools 36:

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

## Device compatibility (Android 10–16)

The GitHub Actions `compatibility` job runs the instrumented widget-host lifecycle and launcher UI tests on every API level from 29 through 36 (Android 10–16). A passing emulator matrix is not a substitute for OEM testing on Samsung/Xiaomi/Pixel devices.

## Baseline Profile generation

Use an emulator or physical device with API 28+ and install the benchmark build. Then run:

```bash
./gradlew :app:generateBaselineProfile
```

Review and commit the generated profile under `app/src/main/generated/baselineProfiles/`.
Do not fabricate a profile or treat the profile generator's source code as a generated profile.

## Startup and frame timing

Run on a physical device where possible, with a release-like build:

```bash
./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest
```

Compare `startupNoCompilation` with `startupWithBaselineProfile`, and compare drawer/settings
P50/P90/P95/P99 frame timing between `*NoCompilation` and `*WithBaselineProfile`. Record device,
Android API, build fingerprint, thermal state, and iteration results. Do not claim performance
improvement without measured results from the same device and conditions.

## Manual lifecycle checks

1. Add two widgets, leave Home, return, and verify both continue updating.
2. Reboot the device and verify widget IDs and views recover.
3. Update/uninstall a widget provider and verify launcher remains usable and stale widgets can be removed.
4. Open/close App Drawer repeatedly while recording memory and frame timing.
5. Select large and rotated photos as wallpaper; verify correct orientation and no OOM.
6. Repeat on low-RAM hardware and Android 10–16.
## Notification access recovery

The Productivity settings page re-checks Notification Listener access when returning
from Android Settings and retries briefly because some OEM Settings apps persist
`enabled_notification_listeners` after the Activity resumes. Pending feature activation
is applied only after the listener access is detected. The permission guide remains
user-driven: Android Restricted Settings cannot be enabled programmatically.

