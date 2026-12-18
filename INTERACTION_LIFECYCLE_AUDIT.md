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


## Follow-up pass — Productivity routes and runtime stability

Source baseline: `MayloveLauncher-interaction-audited.zip` (the prior deliverable).

### Productivity menu findings and changes

- Removed the conditional **Open weather** row. It opened the same Google weather search as tapping the Home weather card, so it was a duplicate action rather than a separate destination. The Weather Forecast toggle and Home card remain.
- **Notification Summary** previously depended on `counts`, while `LauncherHome` supplies an empty count map whenever **Home Screen Notifications** is off. This allowed Summary to be switched on while remaining invisible. Enabling Summary now also enables the parent Home notification feed; disabling the parent feed disables Summary. The UI checked state includes both dependencies.
- On return from Android Settings, revoked Calendar permission now disables Calendar Preview, and revoked Usage Access disables Usage Breaker rather than leaving a nonfunctional enabled toggle.
- Notification Access is intentionally a shared Android special-access screen for Home notifications, Media Player, and Notification Summary. These are separate features with a common prerequisite, not duplicate in-app pages. Usage Breaker, Suggest Often-Used, and Sort by Usage likewise share Android Usage Access but perform distinct actions.
- Productivity destinations remain distinct: Notification Access → Android special-access settings; Hide Apps → Hidden Apps page; Manage Widgets → widget host page; Open Calendar → installed calendar app.

### Adaptive performance findings and changes

- Found a major integration omission: `ProvideAdaptiveMotion` existed and `LoveShapeDrawer` consumed `LocalAdaptiveMotion`, but the provider was not invoked by the Activity root. The drawer therefore used its static default profile and did not actually adapt to device memory, thermal, battery, or power-save state. The provider is now installed around the launcher UI.
- The Reduce Motion preference now triggers an immediate profile refresh; device conditions continue to be re-evaluated every 30 seconds only while the Activity is started.
- The adaptive decision logic was extracted into a pure policy function and covered by four unit tests (low-RAM, low-memory/CPU, Reduce Motion override, and capable-device profile).
- Wallpaper parallax and wallpaper motion now respect the adaptive profile. Low-memory / balanced tiers do not register parallax sensors or run the heavy wallpaper drift.
- Flower drawer shimmer and idle sway now run only on the performance tier; previously the infinite transitions were created in every tier despite comments saying they were performance-only.
- Empty-favorites float and media equalizer animations are static on non-performance tiers. Screen transitions use a short fade on efficient/reduced tiers instead of scale/slide effects.

### Follow-up verification

- Static detector: 0 errors / 0 warnings across 53 main + local-unit-test Kotlin files after this pass.
- `git diff --check`: clean.
- Four adaptive policy unit tests added; not executed here.
- Gradle build and unit tests remain unverified in this environment: Gradle 9.9.4 is not cached and `services.gradle.org` DNS resolution fails.
- Android 10–16 / OEM runtime behavior, process-death restoration, RAM/CPU, and frame-jank still require physical/emulator runs.

- Lifecycle visibility is now provided to the UI tree; App Drawer shimmer/sway, empty-state float, and media equalizer stop when the Activity enters `ON_STOP`. The Home minute ticker also stops in background and resumes on `ON_START`.
- On `TRIM_MEMORY_UI_HIDDEN`, the large wallpaper bitmap and tile-art bitmap are released while the small 3 MiB icon LRU is retained for fast return. More severe memory pressure clears all three caches.

- The wallpaper composable now drops its decoded bitmap state while the Activity is stopped; combined with `TRIM_MEMORY_UI_HIDDEN` cache eviction, this releases the large image from both the Compose state and static cache while backgrounded. It decodes again on foreground.
