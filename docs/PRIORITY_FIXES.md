# MaYLove Launcher — Priority Fixes

Date: 2026-12-16

## Applied changes

### 1. Custom wallpaper durability (fixed)

Previously the wallpaper picker ignored failures from `takePersistableUriPermission()` and saved the original document URI anyway. If a provider did not grant a persistable permission, the selected wallpaper could disappear after the activity/process ended or after reboot.

The picker now:
- uses Android's persistable read grant when available;
- falls back to copying the selected image into app-private storage when the provider does not support persistable grants;
- rejects empty or larger-than-32 MiB fallback copies;
- verifies that the copied file is a decodable image before applying it;
- keeps the previous wallpaper if persistence fails;
- releases the previous persisted URI grant and removes an old private copy when the wallpaper is replaced/reset.

New tests cover bounded copy success, oversized input rejection, and empty input rejection.

### 2. Gradle bootstrap executable bit (fixed in deliverable)

The uploaded ZIP contained `gradlew` without its executable permission. Running `./gradlew` therefore failed immediately with `Permission denied`, before Gradle could start. The deliverable marks `gradlew` executable.

### 3. Gradle version (preserved)

Gradle remains **9.9.4** in `gradle/wrapper/gradle-wrapper.properties`, the bootstrap script, and both CI jobs. The original checksum was preserved.

## Reviewed but not changed without device reproduction

- Package add/remove/update handling: uninstall pruning is restricted to a real `PACKAGE_REMOVED` event where `EXTRA_REPLACING` is false; refresh failures retain existing app data.
- Widget host lifecycle: host listening is paired with Activity start/stop. OEM and configuration-flow tests still need to run on devices.
- Notification listener: private preview is opt-in; permission loss clears stale previews. Validate notification grouping and media session transitions on-device.
- Backup restore: input size/type validation and rollback are present. Cross-version restore should still be tested on devices.
- Drawer animation: adaptive motion already reduces expensive effects on constrained conditions. Macrobenchmark/JankStats measurements are still required before changing animation behavior.

## Verification status

- Source-level checks completed.
- New unit tests added but **not executed** in this environment.
- `./gradlew --version` could not run because the environment could not resolve `services.gradle.org` while downloading Gradle 9.9.4. This is an environment/network limitation, not a reported compilation result.
- Device/OEM tests and APK build remain pending.
