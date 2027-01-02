# MayLove Launcher — Optimization implementation

Date: 2027-01-02
Base: user-provided `MayloveLauncher.zip` (the source that previously built successfully).

## Changes implemented in this pass

### DataStore / app folders
- Removed all `runBlocking` usage from `AppFolderStore`.
- Converted folder reads, mutations, pruning, and restore writes to suspending APIs.
- Moved DataStore work to `Dispatchers.IO` inside the store so callers cannot accidentally block the UI thread.
- Kept read-modify-write operations inside one `DataStore.edit` transaction.
- Made legacy SharedPreferences migration lazy and suspending; guarded it with a process-wide mutex so multiple store instances cannot race migration.
- Existing UI, package-removal, and backup call sites already execute in coroutine/IO contexts and now call the suspending APIs.

### Existing optimization confirmed in source (not newly implemented here)
- App icon cache is bounded by bitmap byte size and uses a constrained IO dispatcher.
- Wallpaper decoder uses sampled decoding, an absolute edge cap, ImageDecoder on API 28+, and a low-RAM-aware editor size.
- Widget host has lifecycle start/stop handling in MainActivity, persisted widget IDs, and an instrumentation lifecycle test. Provider-specific restore still requires device testing.
- Baseline Profile and Macrobenchmark source modules exist. A generated/validated profile is not assumed to exist; run the documented generation task on a supported physical/emulated device.

## Validation
- `gradlew` executable permission was restored in the working copy.
- Attempted `./gradlew :app:testDebugUnitTest --no-daemon`.
- Build/test could not start because the environment could not resolve `services.gradle.org` (DNS/network failure). Therefore this pass is not claimed to be compile-verified.

## Remaining verification before release
1. Run unit tests and assemble debug/release on a network-enabled build environment.
2. Run widget lifecycle and provider bind/configure/restore tests on Android 10–16 devices.
3. Generate and inspect Baseline Profile; measure cold startup and drawer frame timing before/after.
4. Profile App Drawer repeated open/close, wallpaper selection, and widget lifecycle with Android Studio Profiler.
5. Confirm no regressions in backup export/import and legacy folder migration.
