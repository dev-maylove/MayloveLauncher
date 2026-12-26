# Productivity Menu / Submenu Audit

Baseline: `MayloveLauncher-interaction-audited.zip`  
Follow-up: 18 December 2026

| Menu / control | Actual destination or effect | Required access | Finding / action |
|---|---|---|---|
| Notification Access | Android Notification Listener settings (or restricted-settings guide) | Notification Access | Kept as the single explicit permission-management entry. |
| Home Screen Notifications | App notification counts/previews in Home and app badges | Notification Access | Kept; turning this off also turns off Notification Summary because Summary consumes this feed. |
| Calendar Preview | Next calendar event card in Home | `READ_CALENDAR` | Kept; automatically turns off if permission is revoked. |
| Open Calendar | Installed calendar application | None | Kept; distinct from enabling the preview card. |
| Weather Forecast | Weather card in Home, opens forecast search when tapped | None | Kept. Removed duplicate `Open weather` row because it opened the exact same search URL. |
| Media Player | Now Playing card and playback controls | Notification Access | Kept; distinct from notification counts. |
| Music Apps | Music-app shortcut chips when no active session is playing | Installed music app | Kept; distinct from the Now Playing card. |
| Usage Breaker | Daily usage reminder after the threshold | Usage Access | Kept; automatically turns off if Usage Access is revoked. |
| Notification Summary | Total notification count and shortcut to the app with most notifications | Notification Access + Home Screen Notifications feed | Fixed: enabling Summary also enables its parent feed; disabling parent feed disables Summary. |
| Hide Apps | Hidden Apps management subpage | None | Kept; unique in-app destination. |
| Suggest Often-Used Apps | Up to three frequently used app suggestions | Usage Access preferred; launcher recent-history fallback | Kept; fallback remains available if Usage Access is absent. |
| Sort App List by Usage | Sort app list using usage duration | Usage Access | Kept; distinct behavior from suggestions. |
| Smart Search | Web search row in App Drawer search results | None | Kept; unique behavior. |
| MaYlove Button | Opens App Drawer | None | Kept; unique Home shortcut. |
| Quick Lock | Double-tap Home to lock screen | Device Admin | Kept; status is reconciled when Activity starts / page resumes. |
| Manage Widgets | Android AppWidgetHost management page | Widget provider/bind approval as needed | Kept; unique widget destination. |
| Show Battery Percentage | Battery percentage beside Home date/time | Battery sticky broadcast | Kept; unique display setting. |
| Allow Home Screen Rotation | Allows Home orientation changes | None | Kept; Activity requested orientation follows setting. |
| Allow Haptic Feedback | Enables/disables selection haptics | Device haptic support | Kept; unique interaction preference. |

## Shared permission screens are not duplicate feature pages

Three notification features use one Android Notification Access grant; three usage-related features use one Android Usage Access grant. This is intentional Android permission reuse. Their in-launcher effects remain different, so they were not deleted as duplicate menus.

## Verification still required

The table is based on source-code call paths. Tap-through behavior, OEM Settings routing, and permission revocation must still be verified on Android 10–16 devices. The build and tests could not be run in the audit environment because the Gradle 9.9.4 distribution was not cached and DNS could not resolve `services.gradle.org`.
