> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Alphabet Index — Half Screen Height

## Change
- Alphabet rail on the Home screen now uses `fillMaxHeight(0.5f)`.
- Alphabet rail on the All Apps screen now uses `fillMaxHeight(0.5f)`.
- Both rails remain vertically centered on the left edge.
- Large top/bottom padding was removed and replaced with compact 8dp inner spacing so the alphabet remains usable in the shorter rail.

## Behavior retained
- Tap a letter to jump to that section.
- Drag vertically to scrub through letters.
- Active-letter animation, haptic feedback, and the letter bubble remain unchanged.

## Validation
- Source diff checked and ZIP integrity validated.
- Android Gradle build/device test was not run in this environment.
