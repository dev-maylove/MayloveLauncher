# MaYLove Wallpaper Studio — 2026-12-08

## Implemented
- Added persistent wallpaper preset, blur, brightness, parallax, motion, and icon-opacity preferences.
- Reworked Wallpaper Studio with 16 locally bundled premium-style gradient presets and a preview-before-apply flow.
- Added gallery-photo preview before saving the selected photo URI.
- Added Compose launcher wallpaper effects: blur, brightness overlay, optional animated light drift, and accelerometer-based parallax.
- Applied icon opacity to Home app tiles, list-style app entries, and flower App Drawer icons.
- Added a native Android `WallpaperService` (`MayLoveLiveWallpaperService`) with an animated aurora effect and a system preview/apply entry point.
- Added wallpaper-service metadata and description resources.
- Incremented app version to 1.1.0 (versionCode 2).

## Behavior notes
- Wallpaper Studio presets are offline, locally generated gradient designs; they are not a paid store and do not download third-party image packs.
- The Android live wallpaper is a separate system wallpaper service. Launcher blur/brightness/parallax controls affect the launcher's own background, not the Android system wallpaper service.
- Android displays its own preview and requires the user to confirm applying a live wallpaper.
- Accelerometer parallax is optional and registers only while the launcher wallpaper composable is active.

## Validation
- XML resources and AndroidManifest.xml parsed successfully with Python's XML parser.
- Static source inspection completed for preference wiring, wallpaper UI, icon alpha application, and service registration.
- Gradle/Android SDK are not installed in this execution environment; APK compilation, emulator checks, and device testing were not run.
