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
