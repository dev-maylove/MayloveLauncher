# MaYLove Launcher 1.2.2 — Build Fix

## Fixed from CI logs
- `AllAppsScreen.kt`: `AnimatedVisibility` was called from a `BoxScope`, but the resolved Compose overload requires a `ColumnScope`.
- Hosted the drawer animation inside a full-size `Column` and gave `AnimatedVisibility` a full-size modifier. This preserves the fade, scale, and slide entrance animation while providing the correct receiver scope.

## Build tooling
- GitHub Actions now installs Gradle 9.9.3, the latest stable Gradle release at the time of this update.
- Android Gradle Plugin and Kotlin plugin versions were left unchanged to avoid an unrelated toolchain migration.

## Verification
- Source-level patch and ZIP integrity checked.
- A fresh Android build and unit-test run could not be executed in this environment because Gradle/Android SDK are not installed.
