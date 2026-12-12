> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Maylove Launcher — Premium Motion Pass (2026-12-05)

## Implemented
- App launch uses Android custom activity enter/exit animation resources: a restrained 0.94→1.0 scale with fade-in and a short launcher fade/scale-out.
- Home keeps the existing Home ↔ App Drawer and Settings/Widgets AnimatedContent transitions.
- Added a dedicated bottom glass gesture handle on Home. Swipe up opens App Drawer; swipe down opens search; double tap opens App Drawer; long press opens Settings.
- Gesture recognition is deliberately confined to the handle so it does not steal vertical scrolling from the favorites LazyColumn.
- Widget cards now use a layered plum glass gradient, subtle lavender/pink border, rounded clipping, and a translucent inset frame around hosted Android widgets. The hosted RemoteViews remain owned by their provider and are not modified.

## Compatibility and behavior
- No new runtime permissions or dependencies.
- Uses existing Compose gesture APIs and Android ActivityOptions custom animations.
- The widget provider's own content and click behavior are preserved.
- Android system/gesture navigation may supersede some Home gestures depending on device manufacturer and launcher role.

## Verification
- Source-level checks and ZIP integrity are performed for this delivery.
- A successful Android Gradle build / device interaction test is not claimed unless run in an Android SDK environment.
