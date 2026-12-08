# Notification Access and Android Restricted Settings

MaYlove Launcher uses Android's `NotificationListenerService` only for optional notification dots, notification counts, and the optional media card. The app does not request notification-listener access at install time and cannot grant this special access itself.

## Enable access

1. Open Settings > Productivity > Notification Access in MaYlove Launcher.
2. If Android reports **App was denied access**, open the app's App Info page from the in-app guide.
3. On Android versions that show it, open the App Info overflow menu (⋮) and choose **Allow restricted settings**.
4. Return to MaYlove Launcher, open Notification Access again, and enable **MaYlove Launcher notifications** in Android settings.
5. Return to the launcher. The in-app flow checks access again when each system settings screen closes.
6. If you enabled a feature (notification dots, Media Player, or Notification Summary) before granting access, that requested feature is enabled automatically after the listener permission is detected.

The exact labels and menu placement vary by Android version and device manufacturer. Restricted Settings is an Android security control; the launcher must not attempt to bypass it.

## In-app permission flow

The Productivity page uses a two-step guide:

- **Step 1 — App Info:** opens Android App Info so the user can explicitly allow Restricted Settings when Android presents that option.
- **Step 2 — Notification Access:** opens Android's notification-listener settings so the user can enable the launcher service.
- After returning, the launcher re-checks the system's enabled-listener package list. It does not assume that opening Settings means access was granted.
- If access remains off, the requested optional feature stays off and the launcher displays a short status message. The user can retry from Productivity > Notification Access.

## If access is still unavailable

- Confirm that the app was installed from a source you trust.
- Reopen App Info and check whether **Allow restricted settings** is available and enabled.
- Reopen Android's Notification Access settings and verify the launcher switch is enabled.
- If the device administrator or manufacturer policy blocks the setting, contact the device administrator or manufacturer.

## Privacy

The notification listener counts active notifications by package for launcher indicators. Notification text is not read or stored by the count feature. Media metadata is used only for the optional media card while that feature is enabled.
