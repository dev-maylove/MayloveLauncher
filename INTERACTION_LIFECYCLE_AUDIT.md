# MaYlove Launcher — Interaction & Android Lifecycle Audit

Date: 18 December 2026  
Source baseline: `MayloveLauncher-deep-fixed.zip`

## Scope reviewed

- Main launcher navigation, Home gestures, and Activity lifecycle.
- Settings persistence and permission-dependent controls.
- App folder behavior (reviewed alongside the prior deep-audit fixes).
- Wallpaper picker, private image persistence, decode, and lifecycle-bound sensor/animation handling.
- AppWidgetHost allocation, binding, configuration, persistence, removal, and Activity start/stop pairing.
- Notification listener access, privacy previews, grouping, click/dismiss behavior, and media-session callbacks.

## Fixes applied in this pass

1. **Quick Lock permission revocation:** `MainActivity.onStart()` now reconciles the stored Quick Lock preference with actual Device Admin state. The Productivity page also performs the same reconciliation on `ON_START` / `ON_RESUME`. If the user revokes Device Admin in Android Settings, the toggle no longer remains enabled while the lock action is unavailable.
2. **Notification without a destination:** tapping a notification that has no `contentIntent` previously fell through and dismissed it from the system notification shade. It is now retained. Notifications are dismissed only after a valid destination is successfully opened.
3. **Notification open policy tests:** added three unit tests for missing destination, failed open, and successful open behavior.
4. **Device verification plan:** expanded with explicit permission-revocation, notification, widget-provider, navigation, wallpaper, sensor, and lifecycle test cases.

## Reviewed and retained

- Widget host listening is paired with Activity `onStart()` / `onStop()`.
- Widget IDs are persisted only after binding/configuration completes; canceled pending IDs are released.
- Widget providers that disappear are represented by a removable unavailable-widget placeholder.
- Notification preview is opt-in by default; the existing UI toggle calls `refreshFromHome()` so already-active notifications refresh immediately when privacy mode changes.
- Notification access and Usage Access are rechecked when returning from Android Settings.
- Wallpaper image reads/crops run on `Dispatchers.IO`; selected photos are cropped into app-private storage, avoiding dependence on a temporary document grant after selection.
- Parallax sensor listeners are registered only while the lifecycle is started and the option is enabled; wallpaper animation is paused while the Activity is stopped.
- App package receiver is registered for the Activity lifetime and unregistered on destruction; uninstall pruning excludes package replacement broadcasts.

## Verification results

| Check | Result |
|---|---|
| Static detector (`scripts/detect-errors.py`) | 0 errors, 0 warnings across 52 Kotlin files |
| TODO / empty click-handler scan | No matches in main Kotlin sources |
| New notification policy unit tests | Added; execution pending |
| Gradle unit tests | Not run: Gradle 9.9.4 bootstrap attempted network access and DNS could not resolve `services.gradle.org` |
| APK build | Not verified in this environment |
| Instrumentation tests | Not run; requires Android emulator/device |
| Physical device / OEM lifecycle tests | Pending; follow `docs/DEVICE_TEST_PLAN.md` |

## Important limitation

A source audit cannot prove runtime behavior across Android versions and OEM implementations. Do not treat this deliverable as device-certified until the expanded checklist is executed on the target device. In particular, widget configuration flows, Notification Listener restricted-settings behavior, background PendingIntent launch policy, device-admin revocation, and reboot restoration require real Android validation.
