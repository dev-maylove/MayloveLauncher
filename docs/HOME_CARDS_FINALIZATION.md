# Home Cards finalization

This change set improves Home Cards behavior without removing existing cards or changing the launcher framework.

## Changes
- Calendar Preview now shows loading, permission-required, empty-agenda, and event states instead of silently disappearing when no event is found. Calendar launch failures show user feedback.
- Weather Forecast opens a browser forecast search and reports when no browser can handle the action. It continues to avoid location permission.
- Notification Summary now opens the latest notification when one is available instead of launching whichever app has the highest count. Empty state is visible.
- Media controls expose accessible labels, use 48dp touch targets, and disable Previous/Next/Play controls when the active media session does not advertise the corresponding action.
- Notification swipe dismissal uses a density-aware 72dp threshold and remembers drag state per notification key.
- Usage Breaker message follows the selected Indonesian/English language.

## Validation
- `python3 scripts/detect-errors.py`: 0 errors and 0 warnings across 62 Kotlin files.
- Gradle compilation/unit tests could not be run in this environment because the Gradle distribution host (`services.gradle.org`) could not be resolved (DNS/network restriction).
- Device-level behavior still requires testing on Android 10–16, especially vendor media sessions, calendar providers, notification listener behavior, and gesture interactions.
