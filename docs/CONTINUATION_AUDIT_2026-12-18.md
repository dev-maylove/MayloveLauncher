# MaYlove Launcher — Continuation Audit

Date: 2026-12-18
Baseline: `MayloveLauncher-productivity-stability-fixed.zip`

## Scope

Reviewed Productivity menu routing and special-access flows, permission reconciliation on foreground, Activity/lifecycle ownership, App Drawer coroutine scopes, wallpaper sensor lifecycle, notification/media listener cleanup, cache bounds, and Android API-specific settings flows.

## Findings fixed

### 1. Usage Access flow did not apply the requested feature after permission grant

Previously, enabling Usage Breaker or Sort App List by Usage opened Android Settings, but returning only refreshed `usageAccessGranted`; the requested feature remained off. The user had to toggle it a second time.

Changes:
- Persist the pending feature (`breaker` or `sort`) with `rememberSaveable`.
- Apply the pending setting automatically when Usage Access is detected after returning from App Info / Usage Access settings.
- Handle OEMs that deliver `ON_RESUME` before the Activity Result callback; applying the pending feature is idempotent.
- Clear pending state when the user dismisses the guide, denies access, or the Settings activity cannot be opened.
- Suggest Often-Used Apps no longer prompts for Usage Access because it already has a local recent-launch fallback; its subtitle now explains that Usage Access improves ranking accuracy.

### 2. Usage-dependent toggles could remain enabled after permission revocation

Previously, if Usage Access was revoked externally, `Usage Breaker` and `Sort App List by Usage` could remain persisted as enabled until the Productivity page was opened.

Changes:
- Reconcile Usage Access-dependent settings in `MainActivity.onStart`, so returning directly to Home also disables features that can no longer operate.
- Keep local-history suggestions enabled because they do not require Usage Access.
- Keep the Productivity page's own permission reconciliation as a second line of defense.

### 3. Calendar Preview could remain enabled after calendar permission revocation

Changes:
- Reconcile `READ_CALENDAR` when the launcher returns to the foreground.
- Disable Calendar Preview if permission was revoked in Android Settings, even when the user does not reopen Productivity.

### 4. Android 10–12 special-access onboarding showed an Android 13+ Restricted Settings step

Restricted Settings was introduced in Android 13. Showing the App Info / Restricted Settings step on Android 10–12 was misleading and added an unnecessary step.

Changes:
- On API 26–32, Usage Access and Notification Access guides open directly at their respective special-access step.
- On API 33+, the App Info / Restricted Settings guidance remains in place.

## Productivity route review

The remaining navigation rows have distinct destinations:
- Notification Access → Android Notification Listener settings.
- Open Calendar → installed calendar application.
- Hide Apps → in-launcher Hidden Apps page.
- Manage Widgets → in-launcher widget management screen.

The duplicate Open weather row had already been removed in the baseline. Weather Forecast is a Home-card preference, not a second Productivity subpage. No remaining Productivity navigation row was found to route to another row's destination.

## Lifecycle / memory review

Source review confirmed:
- App Drawer async folder initialization uses `LaunchedEffect`; refresh jobs use `rememberCoroutineScope`.
- Wallpaper accelerometer listener is unregistered on `ON_STOP` and disposed with the composition.
- Adaptive-motion polling is canceled on `ON_STOP` and on composition disposal.
- Widget host `startListening` / `stopListening` are paired with Activity start/stop.
- Package receiver is unregistered in `onDestroy`.
- Notification media-session listener and MediaController callback are unregistered in `stopMedia`.
- Icon cache is size-bounded (3 MiB); wallpaper and tile bitmap caches have explicit clear paths.

These are source-level observations, not heap-profiler or physical-device proof of zero leaks.

## Verification

- `scripts/detect-errors.py`: 0 errors, 0 warnings across 53 Kotlin files.
- ZIP integrity checked before and after packaging.
- Gradle build and unit tests were not run: `services.gradle.org` could not be resolved in this environment (`curl: (6) Could not resolve host`).
- Android 10–16 emulator/physical-device tests, OEM-specific permission flows, Macrobenchmark, PSS, and frame-time profiling remain pending.

## Recommended CI commands

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

## Device regression cases

1. Android 10–12: enable Usage Breaker and verify direct Usage Access flow; after grant, toggle turns on without a second tap.
2. Android 13–16 sideloaded APK: follow App Info → Restricted Settings → Usage Access; verify pending feature turns on once.
3. Repeat both paths for Sort App List by Usage.
4. Dismiss each guide and confirm no latent feature is enabled later.
5. Revoke Usage Access while launcher is backgrounded, press Home, and confirm Usage Breaker / Sort by Usage are disabled.
6. Revoke Calendar permission while launcher is backgrounded, press Home, and confirm Calendar Preview is disabled.
7. Enable Suggest Often-Used Apps without Usage Access; verify local recent-launch fallback still works.
8. Confirm Notification Access flow skips the Restricted Settings step on API 26–32 and retains it on API 33+.
