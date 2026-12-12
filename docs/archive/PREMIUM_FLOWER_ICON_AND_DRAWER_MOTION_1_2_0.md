> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# MaYLove Launcher 1.2.0 — Flower Identity & Premium Drawer Motion

## App identity
- Replaced the former abstract heart/ribbon launcher artwork with a dedicated six-petal crystal flower emblem.
- The artwork is transparent PNG and centered within the adaptive icon safe area so Android's adaptive mask does not clip the petals.
- Kept both standard and round adaptive launcher icons wired to the same foreground asset.
- Updated the adaptive icon background to deep indigo for contrast with the cyan/violet/magenta petals.

## App drawer entrance
- Added a short delayed entrance reveal to the flower app drawer: fade, scale-up from 90%, and a restrained upward settle.
- Kept the existing LoveShapeDrawer per-petal bloom, stagger, ripple, and haptic behavior intact; the new reveal layers with that animation instead of replacing it.
- Search mode remains a standard list and is not subjected to the flower reveal.

## Validation
- ZIP archive integrity and source resource references checked.
- Android compilation/tests were not run because this source environment has no Gradle wrapper executable or Android SDK installation.
