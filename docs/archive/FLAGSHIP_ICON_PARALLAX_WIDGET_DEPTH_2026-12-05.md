> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Maylove Launcher — Flagship Interaction Pass (2026-12-05)

## Delivered

### Finger-responsive icon morph
- App icon grows to 116% while its row is pressed.
- Icon lifts by 4dp, rotates subtly, gains a soft elevation, and morphs its clipping radius toward a circular shape.
- Spring-based animation returns the icon to its resting shape when the press ends.
- Existing row click, long-press menu, haptics, and favorite actions remain intact.

### Wallpaper parallax
- Home now renders the current Android system wallpaper as a full-screen underlay.
- A dark plum/lavender gradient remains above the wallpaper for readable launcher content.
- A non-consuming pointer observer moves the wallpaper by a very small amount toward the touch location and springs it back on release.
- The observer does not consume touch events, so list scrolling and child click handlers remain available.
- A slight image overscan prevents exposed edges during translation. If wallpaper access fails, a dark fallback background is used.

### Interactive widget depth
- Widget cards respond to drag position with a restrained 3D tilt (maximum approximately 4 degrees).
- Spring interpolation smooths the tilt and returns the card to neutral when the drag ends.
- Camera distance and shadow elevation create a subtle depth cue.
- Existing Android RemoteViews remain hosted by Android's AppWidgetHost; their provider-owned buttons and interactions are not replaced or intercepted by a click handler.

## Scope and verification
- No new permissions or external dependencies.
- Existing navigation, widget allocation/configuration, and app-launch paths are retained.
- Source structure, delimiters, and ZIP integrity are checked.
- Android Gradle build and device-level touch testing are not claimed unless executed in an Android SDK environment.
