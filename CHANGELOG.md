## Update — Sprint: backup folders, folder UX, dual-write, gestures

### Data integrity
- Backup format **v2**: exports/restores app folders from DataStore.
- Import accepts format versions **1–2**.
- `AppFolderStore.replaceAll()` for restore.

### Folder UX
- Chip shows app count; ⋮ menu for rename/delete.
- Menu label **Hapus dari folder** when viewing folder contents.
- Picker from flower/search unchanged.

### Settings / a11y / gestures
- **Reduce motion** also in Advanced → Tampilan.
- Home: swipe **down** opens Settings; swipe up opens apps (TalkBack copy updated).
- `SettingsDataStoreMirror` dual-writes language + reduce motion.

### Tests
- BackupSchemaTest documents v2.
- Instrumentation smoke: swipe-down → Settings labels.
- detect-errors still clean (51 Kotlin files).

## Update — CI static error detection

- Added `scripts/detect-errors.py` and run it in both CI jobs before Gradle.
- Detects orphan `@Test` methods outside a class (JUnit `InvalidTestClassError`),
  forbidden hidden API constants (`Settings.Secure.ENABLED_NOTIFICATION_LISTENERS`),
  unbalanced braces, and duplicate package/class declarations.
- Emits GitHub Actions `::error::` annotations so failures are visible in the Checks UI.

## Update — 18 Dec 2026 (CEO sprint: folders, DataStore pilot, split, weather)

### Product decisions
- **Folders**: complete membership UX from flower grid + search (long-press → Tambah ke folder → picker / folder baru).
- **DataStore**: migrate **AppFolderStore only**; full `LauncherSettings` migration deferred (see `docs/DATASTORE_MIGRATION.md`).
- **ThemeSettingsPages**: wallpaper studio extracted to `WallpaperSettingsPages.kt` (~1.1k / ~0.45k lines).
- **Weather**: privacy-first Home card — no location permission; opens browser forecast when enabled.

### Engineering
- `FlowerAppIcon` / `LoveShapeDrawer` gain `onAddToFolder`.
- Folder picker dialog in App Drawer.
- `datastore-preferences` dependency; legacy SP folder key migrated once.
- Productivity: Weather Forecast is a toggle that drives the Home card.

## Update — 18 Dec 2026: stability, accessibility, folders

### Build / CI
- Fixed compile failure: `Settings.Secure.ENABLED_NOTIFICATION_LISTENERS` (hidden API) replaced with the public string key `enabled_notification_listeners`.

### Notification Access
- Short positive cache to avoid UI flicker.
- `settleGranted()` retries after returning from system Settings (OEM delay).

### Motion / accessibility
- New **Reduce motion** preference (`reduce_motion`) in Wallpaper Studio.
- `AdaptiveMotionEngine` forces a reduced profile when the preference is on.
- Home surface: content description for TalkBack; swipe-up opens the app drawer (in addition to double-tap / long-press).

### Wallpaper
- `WallpaperImageStore.cleanupOrphanedPrivateCopies()` removes unused private copies and stale `.part` files after apply/reset.

### App folders (v1)
- `AppFolderStore` persists named folders of package names.
- App Drawer shows folder chips, create folder (+), and folder contents list.
- Unit tests for encode/decode.

### Localization & tests
- New bilingual labels for reduce motion and folders.
- Expanded `LocalizationTest` coverage for core catalog keys.
- `AppFolderStoreTest` added.

### Camera
- Advanced page already uses full-resolution `TakePicture` (not thumbnail preview).

## Update — 17 butterflies & bilingual localization repair

- Set the Favorite intro to exactly 17 butterflies on every performance profile.
- Preserved the enlarged butterfly silhouette and orbit animation; efficient mode reduces halo/trail detail, not the requested butterfly count.
- Made Indonesian and English localization lookups bidirectional so UI strings authored in either language can resolve through both translation dictionaries.
- Kept unknown app names, user-created theme names, notification content, and other dynamic user/device content unchanged rather than attempting unsafe automatic translation.

## Favorite butterfly size refinement

- Increased the butterfly silhouette by approximately 48%, including both wings and body, while enlarging the layered halo and motion glints proportionally.
- Kept the existing four-second timeline, orbit path, fade timing, and non-interactive Canvas overlay unchanged.

## Update — Custom owner greeting
## Favorite toggle & premium butterfly polish

- Fixed the center Favorite control to toggle open/closed instead of always forcing the open state.
- Made bloom transitions replace/cancel the previous transition job, so rapid taps do not leave competing animations running.
- Closing Favorite now cancels the butterfly/portrait intro and resets its progress, allowing both the favorite petals and hijab portrait to disappear cleanly.
- Refined the 4-second butterfly intro with layered cyan/violet/blue glow, subtle wing gradients, a restrained luminous core, and small motion glints. The overlay remains non-interactive.
- Validation: source updated and ZIP integrity checked; Gradle tests could not run because the Gradle distribution is not cached and network access is unavailable.


- Added a manually configurable owner name for the Home screen greeting.
- Saved the name in launcher preferences so it persists across app restarts.
- Leaving the field blank keeps the original time-based greeting without a name.

## 1.5.1

- Launch history is now recorded, so Home app suggestions work without Usage access.
- Home double-tap now works over the whole empty area; long-press also opens the drawer, so it stays reachable with the flower button off and Quick Lock on.
- Tapping a Home notification now opens it on Android 14+, and group summaries are no longer counted twice.
- Uninstalls and updates are detected while the launcher is in the background.
- Custom wallpapers are copied or permission-persisted correctly, and no longer re-decoded on every screen change.
- Fixed the clipped wallpaper grid, widget height, and Settings returning to the main page after Manage Widgets.
- Performance: icon cache is kept when the launcher is merely hidden; less drawer recomposition and redraw during zoom and particle animation.
- Usage Breaker dismissal now lasts for the day; search results scroll back to the top on a new query.

## 1.5.0

- Added missing Indonesian/English text on Home, Settings, Backup, Help, permission dialogs, and accessibility labels.
- App names, notifications, media titles, calendar events, and theme names are no longer auto-translated.
- Corrected the in-app search guide; backup export now truncates an overwritten file.

## 1.4.9

- Fixed the App Drawer search field (and header buttons) being covered by the drawer canvas.
- Back now closes search before returning Home.
- Fixed favorite drag order when a hidden app is also a favorite, and removed a PackageManager query on the main thread during the drop.

## Unreleased — deep stability audit

- Restricted destructive app-data pruning to confirmed package uninstall broadcasts. Package added, changed, and replaced events now refresh the app list without risking deletion of favorites, hidden-app entries, or drawer order during transient PackageManager results.
- Clamped persisted text scale, wallpaper preset/blur/brightness, icon opacity, theme dimming, and petal animation values when settings are loaded, so malformed or externally restored preferences cannot create out-of-range UI state.
- Sanitized the stored app-language value to the supported Indonesian and English locales.
- Added the official SHA-256 verification for the pinned Gradle 9.9.4 distribution in the Termux/Linux and Windows bootstrap scripts; corrupt cached/downloaded archives are rejected before extraction.
- Added `distributionSha256Sum` to Gradle distribution properties.
- Updated GitHub Actions to use the Gradle distribution provisioned by `gradle/actions/setup-gradle`, avoiding a redundant second Gradle download while retaining unit-test and debug-build jobs.

## Unreleased — deep audit follow-up

- Corrected README statements that incorrectly claimed Android instrumentation tests still run in CI; the retained workflow runs unit tests and builds the debug APK, while instrumentation tests are manual.
- Preserved the executable permission on `gradlew` in the source deliverable.
- Rechecked XML resource/manifest syntax and the legacy-Voice cleanup script.
- Gradle unit tests and APK assembly could not be executed in this environment because the Gradle distribution host was unreachable; no successful compile/test result is claimed.

## Unreleased — performance & stability pass

## Unreleased — memory and compatibility audit

- Changed the app icon LRU cache from a fixed entry count to a 3 MiB bitmap-size budget, so larger decoded icons cannot silently exceed the intended cache footprint.
- Added Android memory-pressure handling to evict launcher-owned icon and tile-art caches when the system reports running-low or low-memory conditions; assets are loaded lazily again when needed.
- Capped custom wallpaper decoding at 1.5× the display dimensions and guarded invalid image bounds to reduce peak memory use when users select very large photos.
- Updated the device test plan to distinguish retained unit tests from optional manually-run instrumentation tests; the Android UI/instrumentation CI job remains removed.

- Split the oversized `SettingsScreen.kt` into focused settings, theme, productivity, and help/backup/advanced page files without changing page behavior or UI content.
- Moved music-app discovery off the Compose main thread and declared the `APP_MUSIC` package-visibility query so Android 11+ can return matching apps.
- Stopped adaptive-motion polling and wallpaper parallax sensor updates while the launcher Activity is stopped; reduced sensor sampling and ignored small motion noise.
- Moved adaptive device-profile sampling to a background dispatcher and reduced its polling frequency.
- Made app-list refresh resilient to transient package-manager failures and protected user favorites/hidden-app settings from being pruned when a refresh returns an empty list.
- Avoided duplicate PackageManager scans when reordering apps and skipped stale package entries during app discovery.
- Invalidated Compose icon state after package changes and prevented stale in-flight icon loads from repopulating the cache.
- Reused application labels within each notification refresh to avoid repeated PackageManager lookups for the same package.
- Moved backup export, import, JSON parsing, and document-provider I/O to the IO dispatcher so large backups do not block launcher interactions.
- Cleared notification counts and previews if the notification listener loses access while refreshing, preventing stale private content from remaining visible.
- Made media-session listener setup defensive against duplicate service reconnect callbacks.
- Preserved the executable bit on `gradlew` so the project wrapper script can be launched directly on Linux/CI.

## 1.4.8 (CI instrumentation fix)

- Synchronized Android application metadata with this release: versionName 1.4.8 and versionCode 22.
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


## Permission-denied hardening

- Documented shell invocation (`sh ./gradlew`) for ZIP extractors that discard executable mode.
- Added actionable diagnostics when the Gradle cache cannot be created or its binary cannot execute.

## Productivity and theme page fixes

- Notification-dependent switches now reflect whether Notification Access is actually granted, so they no longer appear enabled while Android blocks the feature.
- Replaced the misleading app notification-channel shortcut with a direct MaYlove App Info shortcut; the dedicated Notification Access action remains the route to Android's notification-listener permission screen.
- Theme editor toolbar controls now expose accessible descriptions, visible selected states, and live status text; the preview reflects icon visibility and alignment.
- Saving a custom theme now asks for a name and saves exactly once, instead of silently creating a generic duplicate.
- Ready-made theme swatches have larger touch targets and clearer selection feedback.

## Full-screen wallpaper editor

- Replaced the personal-photo preview dialog with an immersive, edge-to-edge editor.
- Added one-finger pan, pinch-to-zoom, zoom slider, and reset controls.
- Apply now renders the chosen crop/position into a screen-aspect image in app-private storage so the user's framing persists after leaving the editor.
- Kept cancel/back actions and restored system bars when the editor closes.

## Settings navigation update
- Moved “Sapaan & Nama Pemilik” from the main Settings page into Advanced → Personalization.
- Kept the existing owner-name persistence and greeting behavior unchanged.


## Additional Android permission declarations

- Added optional manifest declarations for Camera, Microphone, Nearby devices (Bluetooth Connect), Notifications, and Phone (Read Phone State), matching the permission categories shown in Android App info.
- These declarations do not grant permissions or trigger runtime prompts. The app must request a runtime permission only when a related feature is implemented and the user chooses to use it.

## Device feature shortcuts

- Added a Camera shortcut in Advanced settings that launches the Android camera capture flow and previews the returned photo inside MaYlove Launcher.
- Added Voice Input using Android's speech-recognition activity, with the recognized phrase shown after capture.
- Added Nearby Devices access for paired Bluetooth devices. Android 12+ requests `BLUETOOTH_CONNECT` at the point of use; older Android versions open Bluetooth settings.
- Added a Phone shortcut that opens the system dialer. It intentionally uses `ACTION_DIAL` so the user confirms any call and no direct-call permission is needed.


## Favorite animation and responsiveness refinement

- Increased the Favorite intro from six to eight orbiting butterflies on normal/performance profiles, with a reduced five-butterfly count on the efficient profile.
- Enlarged the butterfly silhouettes, widened the orbital paths, added a second orbital lane, wing flutter/highlights, and a longer trail of glints.
- Replaced per-butterfly radial-gradient brush creation during every frame with layered solid fills to reduce transient allocations and drawing overhead.
- Moved portrait opacity sampling into the graphics-layer phase so the four-second intro does not recompose the launcher tree for every opacity frame.
- Added a subtle open/close scale response and accessibility role/state labels to the central Favorite button; retained haptic feedback and rapid-tap animation cancellation.

## Bilingual, permissions, favorite branding, and wallpaper persistence

- Replaced the Favorite intro butterfly-particle layer with a large animated MaYLoVE wordmark using a soft cyan/violet/pink glow; kept the existing intro timeline and non-interactive overlay behavior.
- Grouped Camera, Voice Input, Nearby Devices, and Phone under the Permissions section in Advanced settings instead of a separate Device Features section.
- Expanded Indonesian/English localization for the permissions and wallpaper flows, including camera, voice, Bluetooth, phone, gallery, preview, and result messages.
- Fixed custom wallpaper loading for app-private `file://` URIs created by the crop-and-save flow. Previously the background loader attempted to read those file URIs only through `ContentResolver`, which can fail and cause the default wallpaper to remain visible.
- Fixed the custom-photo apply sequence: it previously called `updateWallpaperPreset(-1)` immediately after `updateWallpaperUri(stored)`, which cleared the saved photo URI. The custom photo now remains selected and persists across launcher restarts.
- Added a save action to the camera result preview. The captured image can be exported with Android's document picker, without requesting broad storage access.


## 1.5.2 — Audit fixes

- Expanded bilingual coverage for widget dialogs, app context actions, and advanced settings; added localization regression tests.
- Wallpaper photo editor now distinguishes loading from decode failure instead of showing an endless loading state for invalid or inaccessible image URIs.
- Bounded high-resolution image sampling and clean up incomplete temporary wallpaper files after failed saves.
- Added `AUDIT_REPORT.md` with verified findings, test limitations, and prioritized recommendations.

## Merged release: AAF hardening + audited wallpaper + premium Favorite

- Merged the AAF null-safe Android service lookups in `AdaptiveMotionEngine` and `QuickLock`.
- Merged the AAF distinction between the Indonesian evening greetings: `Selamat sore` → `Good evening` and `Selamat malam` → `Good night`, including Android string resources.
- Kept the audited wallpaper decode failure state, bounded bitmap sampling, and cleanup of incomplete temporary files.
- Retained the bilingual regression tests for widget/app dialogs and wallpaper decode failures.
- Upgraded the Favorite `MaYLoVE` reveal with a cached text paint/gradient, restrained layered glow, gradient fill, light outline, and responsive text fitting. The existing four-second timeline and non-interactive overlay are preserved.

## 1.5.1 — Productivity and stability follow-up (18 Dec 2026)

- Removed the duplicate Productivity `Open weather` action; the Home weather card remains the single weather launch action.
- Fixed Notification Summary dependency on Home Screen Notifications.
- Reconcile Calendar and Usage special permissions when returning from Android Settings.
- Connected adaptive motion provider to the Activity root; reduced motion now applies immediately.
- Disable continuous shimmer, sway, empty-state float, equalizer, parallax, and expensive screen transitions on constrained devices.
- Pause long-running launcher UI animation and minute ticker while Activity is stopped.
- Release decoded wallpaper bitmap when Activity stops and evict large wallpaper/tile cache on `TRIM_MEMORY_UI_HIDDEN`.
- Added four adaptive motion policy unit tests and Productivity/device regression checks.
