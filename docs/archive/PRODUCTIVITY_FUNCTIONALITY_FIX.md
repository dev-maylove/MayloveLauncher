> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Productivity Menu Functionality Update

Date: 2026-12-04

## Changes

The Productivity screen previously rendered several controls as disabled switches or placeholder rows. Those controls appeared interactive but did not execute a feature. They have been changed into actionable navigation rows or permission entry points.

| Menu item | Action now wired | Limitation |
|---|---|---|
| Home Screen Notifications | Opens Android Notification Listener access settings | User must grant access; notification display remains dependent on the existing listener/count implementation |
| Calendar Agenda | Launches a calendar app using Android's calendar category, with a calendar URI fallback | Requires a calendar app installed |
| Calendar Preview | Launches the calendar app | This opens the calendar; it does not embed an agenda preview in the launcher |
| Weather Forecast | Opens a web weather search in the browser | Requires a browser/internet connection |
| Media Player | Launches an installed music/media app | Requires a compatible app |
| Music Apps | Launches an installed music app | Android chooses the compatible app |
| Usage Breaker | Opens Android Usage Access settings | Launcher does not yet enforce app timers or break reminders |
| Notification Summary | Opens Notification Listener access settings | No separate summary dashboard is implemented yet |
| Hide Apps | Opens Android's app-management settings | This does not hide apps from this launcher's app drawer |
| Folders & Pop-Ups | Opens Android app-notification settings | Launcher folder/pop-up management is not implemented yet |
| Suggest Often-Used Apps | Opens Usage Access settings | Usage-statistics-based suggestions are not implemented yet |
| Sort App List by Usage | Opens Usage Access settings | Usage-based sorting is not implemented yet |
| Smart Search | Opens a web search page | Search is handled by the browser, not an in-launcher universal search UI |
| MaYlove Button | Invokes Android's Assist action, with Settings fallback | Depends on the device's configured assistant |
| Quick Lock | Opens Android Security settings | Launcher does not directly lock the device |
| Show Battery Percentage | Opens Android Display settings | Device/OS controls the actual battery percentage indicator |
| Allow Home Screen Rotation | Opens Android Display settings | Launcher-specific orientation control is not implemented yet |
| Allow Haptic Feedback | Opens Android Sound settings | Launcher-specific haptic preference is not wired to all gestures yet |
| Manage Widgets | Retains existing launcher widget-management navigation | Uses existing widget host implementation |

## Design decision

A nonfunctional toggle was not left enabled merely to make it look active. Items that are not implemented inside the launcher now open the closest relevant Android app or system settings page, and their subtitles describe what the action actually does. This avoids falsely persisting an ON state for behavior that the launcher does not perform.

## Verification

- Source-level inspection completed.
- Confirmed Productivity rows no longer use disabled switches for placeholder actions.
- Gradle/Android SDK build and device-level verification were not available in this environment; compile and runtime success are not claimed.
