# MaYlove Launcher — Device Verification Plan

Use a physical Android device (API 26+) and repeat after setting MaYlove Launcher as the default Home app. Record Android version, device model, RAM class, and test result.

## Home, Flower App Drawer, gestures, and navigation

- [ ] Cold launch shows Home without a blank frame or crash.
- [ ] Tap the flower button: Flower App Drawer opens and all installed launcher apps are discoverable.
- [ ] Double-tap an empty Home area: Flower App Drawer opens.
- [ ] Enable Quick Lock and verify double-tap locks the screen only when device-admin permission is active; disable it and verify double-tap opens the drawer.
- [ ] Open Settings from the drawer and return with Back; return to Home with Back again.
- [ ] Launch an app, press Home, and confirm MaYlove Home is restored.
- [ ] Rotate the device with Home rotation disabled/enabled and confirm the configured behavior.

## Notification privacy

- [ ] Fresh install/default settings show counts only; notification title and body are not shown in Home.
- [ ] Enable Settings → Advanced → Show notification previews; new and already-active notifications show preview content.
- [ ] Disable previews; Home immediately returns to counts-only mode.
- [ ] Revoke Notification Access and confirm notification content/counts clear without crashing.

## Widget lifecycle

- [ ] Add a widget whose provider has no configuration screen; verify it appears on Home.
- [ ] Add a widget that requires configuration; complete configuration and verify it appears.
- [ ] Cancel widget configuration and verify the pending host ID is released and no blank widget remains.
- [ ] Remove a widget and verify it disappears after leaving/reopening Widget management.
- [ ] Force-stop/reopen the launcher and reboot the device; verify configured widgets return.
- [ ] Uninstall a widget provider and verify a removable unavailable-widget placeholder appears rather than a crash.

## Performance / low-memory device

- [ ] Scroll a large app list repeatedly; check for dropped frames, blank icons, or ANRs.
- [ ] Open/close Flower App Drawer repeatedly and confirm animations remain responsive.
- [ ] Repeat with Battery Saver enabled and on a low-RAM device; confirm motion is reduced and the launcher remains usable.
- [ ] Monitor memory before/after opening the drawer several times; verify icon memory does not grow continuously.

## Test commands

Unit tests (also used by the retained CI workflow):

```bash
./gradlew :app:testDebugUnitTest
```

Instrumentation test sources remain available for optional local device testing, but the Android UI/instrumentation workflow is intentionally not part of CI. To run them manually on a connected device:

```bash
./gradlew connectedDebugAndroidTest
```

The instrumentation tests cover Home → Flower App Drawer → Back, the Home double-tap gesture, notification-preview preference persistence, and AppWidgetHost ID persistence/release. The remaining provider-specific widget checks above require manual interaction with real installed widget providers.

## Additional interaction / lifecycle checks (deep audit)

- [ ] Revoke Device Admin from Android Settings while MaYlove is stopped; return to Home and confirm Quick Lock turns itself off and double-tap opens the drawer.
- [ ] Revoke Device Admin while the Productivity page is visible; confirm the Quick Lock toggle updates without leaving/reopening the page.
- [ ] Tap a notification with a valid destination; confirm the target opens and the notification is dismissed.
- [ ] Tap an informational notification without a content PendingIntent; confirm it remains in the notification shade.
- [ ] Tap a notification whose PendingIntent is canceled; confirm it remains in the notification shade and the launcher does not crash.
- [ ] Disable notification previews while notifications are already active; confirm previews disappear immediately while counts remain.
- [ ] Enable previews while notifications are already active; confirm previews appear without waiting for a new notification.
- [ ] Revoke Notification Access while Home is visible; confirm counts and previews clear and no stale content remains after returning to Home.
- [ ] Add widgets from providers with and without configuration activities; verify cancel, success, remove, provider uninstall, process recreation, and reboot paths.
- [ ] Open Settings, Theme Studio, Wallpaper Studio, Widget management, and App Drawer in sequence; verify system Back and visible Back controls return to the expected parent screen.
- [ ] Change wallpaper, rotate/recreate the Activity, force-stop/reopen, and reboot; verify the selected wallpaper remains readable and no stale temporary files are used.
- [ ] Enable parallax and wallpaper motion, background the launcher, then return; verify sensor listeners and animations stop/restart with lifecycle.

## Deep-audit verification boundary

Source-level checks and pure unit-test additions are complete. The current environment has no usable Gradle 9.9.4 distribution and cannot resolve `services.gradle.org`; therefore unit tests, APK build, instrumentation tests, and physical-device/OEM behavior are **not verified here**. Mark each checklist item only after testing on the target device and recording Android version, model, and result.


## Productivity duplicate-route / dependency regression checks

- [ ] Confirm there is no separate Open weather row in Productivity; tap the Home weather card and verify it opens the forecast page.
- [ ] Turn on Notification Summary while Home Screen Notifications is off; grant Notification Access and confirm both switches become enabled and summary appears when notifications exist.
- [ ] Turn off Home Screen Notifications and confirm Notification Summary also turns off and notification counts/previews disappear.
- [ ] Revoke Calendar permission in Android Settings; return to Productivity and confirm Calendar Preview turns off.
- [ ] Revoke Usage Access; return to Productivity and confirm Usage Breaker turns off.
- [ ] Confirm Hide Apps, Manage Widgets, Notification Access, and Open Calendar still reach their distinct destinations.

## Adaptive motion / low-memory regression checks

- [ ] Verify app starts with conservative motion, then selects efficient/balanced/performance after device profile read.
- [ ] On a low-RAM device, confirm no wallpaper parallax sensor registration, no wallpaper drift, no flower shimmer/sway, no floating empty-state animation, and static media equalizer.
- [ ] On a capable device, confirm performance-tier effects remain available when enabled by the user.
- [ ] Toggle Reduce Motion while Home is visible; verify effects stop immediately without waiting for the 30-second device poll.
- [ ] Background the launcher for more than 30 seconds; verify adaptive polling stops on `ON_STOP` and resumes on `ON_START`.
- [ ] Repeat Home ↔ App Drawer ↔ Settings navigation 100 times; inspect heap / profiler for retained Activity, Composition, SensorEventListener, or coroutine jobs.
- [ ] Run Macrobenchmark / FrameTimeline on a low-RAM device and record P50/P90 frame time, missed frames, CPU, and PSS.

- [ ] Open the launcher and leave it in background; confirm minute clock ticker and infinite UI effects stop, then resume on foreground.
- [ ] Trigger `TRIM_MEMORY_UI_HIDDEN` / background the launcher and verify wallpaper/tile bitmaps are released; return to Home and verify they reload without crash or stale image.

- [ ] Verify wallpaper bitmap is released from Compose state on `ON_STOP`, then decoded again on `ON_START` without requiring a new wallpaper selection.

## Themes checklist (2026-12-28)

1. **Theme Studio** — change accent/background/dim; confirm Home updates live; **Undo last change**; **Reset to default**.
2. **Ready-Made** — apply a theme; stay on gallery; see **Currently applied** badge; toast localized.
3. **My Themes** — save from Studio; Pin / Duplicate / Delete; order: pinned → last applied → newest.
4. **Share & Import** — copy code (toast shows snippet); import with confirm dialog; reject oversized/garbage clipboard.
5. **Wallpaper + low-RAM** — set custom photo; open Studio/Ready-Made preview; confirm no OOM on ≤2 GB devices.
6. **Flower animations** from Themes hub; reduce motion on → drawer effects lighter.
7. **Backup/restore** — export with pinned theme; restore on clean install; pinned flag survives.
8. **Widgets** — add widget, leave Home (`onStop`), return (`onStart`); widget still updates.
9. **Live wallpaper** — set MaYlove live wallpaper; leave launcher; confirm no continuous GPU work in battery stats.
