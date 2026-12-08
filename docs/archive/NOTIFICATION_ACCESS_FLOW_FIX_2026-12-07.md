> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Notification Access Flow Fix — 2026-12-07

## Changes

- Replaced the single repeated permission-help dialog with a two-step flow: App Info / Restricted Settings, then Android Notification Access settings.
- Re-checks `NotificationManagerCompat.getEnabledListenerPackages()` after each system settings activity returns.
- Does not treat opening a settings page as permission granted.
- Keeps optional features disabled while access is missing.
- Remembers which optional feature requested access (Home Screen Notifications, Media Player, or Notification Summary) and enables only that feature after the listener access is actually detected.
- Clears the pending request and reports a short message if the user returns without enabling access.
- Retains Android's security boundary: the launcher never attempts to grant or bypass Notification Listener access.

## Validation

- Reviewed the changed Kotlin section and all three feature-toggle call sites.
- Kotlin parser check completed without syntax diagnostics.
- Full Android Gradle build was not run in this environment because Gradle is not installed and the project archive does not include a Gradle Wrapper.
