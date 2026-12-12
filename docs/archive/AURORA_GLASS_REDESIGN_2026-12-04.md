> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Maylove Aurora Glass redesign — 2026-12-04

## Design direction

A consistent dark plum/AMOLED foundation with lavender, soft pink and cyan accents. Existing wallpaper visibility and launcher navigation are retained.

## Changes in this pass

- Home surface: subtle plum-to-ink vertical overlay so white clock and favorite labels remain legible without fully hiding the wallpaper.
- App drawer: unified deep-plum gradient background and a translucent multitone search field.
- Settings: coordinated plum gradient background and lifted purple card palette.
- Material theme: centralized Aurora palette with pink primary, lavender secondary and cyan tertiary accents.
- App rows: retain the spring press-scale feedback and icon accessibility labels from the prior audit patch.
- Navigation, alphabet rail sizing, app actions, favorites, widget handling and settings routes are intentionally left intact.

## Validation

- Source edits and imports reviewed.
- ZIP integrity checked after packaging.
- Gradle build could not be run in this environment because Gradle/Android SDK are not installed. Run `./gradlew assembleDebug` in Android Studio or CI before installing on-device.

## Follow-up polish

Test on multiple screen sizes and wallpapers; tune gradient alpha, status/navigation bar contrast, and reduced-motion behavior based on device testing.
