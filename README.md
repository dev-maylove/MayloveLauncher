<div align="center">

# MaYlove Launcher

### A more personal way to experience Android.

A thoughtfully designed Android home experience shaped by expressive visuals, fluid interactions, and practical everyday tools.

**Organic · Liquid · Glass-inspired**

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![API](https://img.shields.io/badge/min%20SDK-26-informational?style=flat-square)](https://developer.android.com/)
[![Version](https://img.shields.io/badge/version-1.3.2-8B7CF6?style=flat-square)]()

</div>

---

## About

**MaYlove Launcher** is an Android home-screen application built to make everyday navigation feel more expressive, organized, and personal.

Its visual direction combines organic shapes, liquid-inspired motion, and glass-like surfaces with practical launcher capabilities: app discovery, favorites, themes, wallpapers, widgets, notification indicators, and productivity tools.

The project aims to balance visual character with usability, responsiveness, and respect for user choice.

## Design direction

| Principle | Experience |
|---|---|
| **Organic** | Soft forms and a more natural visual composition. |
| **Liquid** | Fluid transitions and responsive interaction details. |
| **Glass-inspired** | Layered surfaces, transparency, gradients, and visual depth. |
| **Practical** | Everyday launcher tools remain easy to discover and use. |

## Features

### Home experience
- Customizable home screen with wallpaper and visual overlays.
- Clock, date, and localized greetings.
- Optional notification indicators and notification summary.
- Optional media player card and next-event calendar preview.
- Frequently used app suggestions and Usage Breaker information.
- Configurable MaYlove Button for opening the app drawer.

### App discovery and organization
- Flower-inspired app drawer presentation.
- Favorites displayed as flower-style tiles.
- Edit mode with drag-and-drop favorite ordering.
- Alphabet index available from Home and All Apps.
- App search and contextual actions.
- Favorite, hide, app information, and uninstall actions.
- Two-finger pinch gesture for favorite-tile zoom.

### Personalization
- Ready-made themes and a custom theme editor.
- Accent color, gradients, and dimming controls.
- Save, share, and import themes as text.
- Procedural wallpaper categories that can be applied as system wallpaper.
- Display controls for alignment, icon style, text scale, haptics, Home rotation, and battery percentage.

### Productivity
Available tools are exposed through **Settings → Productivity**, with optional Android permissions where required.

- Home Screen Notifications.
- Calendar Preview.
- Media Player and music-app selection.
- Usage Breaker.
- Notification Summary.
- Suggest Apps / Sort by Usage.
- Hide Apps.
- Smart Search.
- MaYlove Button.
- Quick Lock.
- Backup & Restore using JSON.
- Android widget hosting and management.

### Widgets
The launcher supports Android's widget-host flow, including widget selection, binding, configuration, display, and removal.

Open **Settings → Productivity → Manage Widgets** to manage supported widgets.

### Language
The launcher interface supports:
- English
- Bahasa Indonesia

Change the language from **Settings → Advanced → Language → App Language**. On first launch, the app follows the device language when it is Indonesian; otherwise, it defaults to English.

---

## Privacy and permissions

MaYlove Launcher is designed around local storage for launcher preferences. The supplied Android manifest does **not** declare the Android `INTERNET` permission, and the current project configuration does not integrate analytics or advertising services.

Some features rely on optional Android permissions or special access. They are used only for their related functionality and can be managed through Android settings.

| Permission / access | Purpose |
|---|---|
| `REQUEST_DELETE_PACKAGES` | Opens the system uninstall confirmation flow. |
| `WRITE_SETTINGS` | Supports the system settings functionality selected by the user. |
| `SET_WALLPAPER` | Applies launcher wallpapers as the device wallpaper. |
| `READ_CALENDAR` | Reads the next calendar event for Calendar Preview. |
| `PACKAGE_USAGE_STATS` | Supports usage-based suggestions, sorting, and Usage Breaker. |
| Notification access | Supports notification indicators/counts and the optional media feature. |
| Device administrator | Used by Quick Lock only for the screen-lock action. |

The launcher uses targeted package-visibility queries rather than declaring `QUERY_ALL_PACKAGES`.

**Important:** Optional access must be enabled by the user. Revoking access can disable the related feature. Review the in-app Privacy Policy for the detailed data and permission explanations. Privacy statements describe the supplied project configuration and must be reviewed again if network access, SDKs, or data-processing behavior changes in a future release.

## Technology

The project is an Android application using:

| Component | Project configuration |
|---|---|
| Language | Kotlin 2.5.0 |
| UI toolkit | Jetpack Compose |
| Compose BOM | 2026.06.01 |
| Android Gradle Plugin | 9.5.3 |
| Gradle (CI) | 9.9.4 |
| JDK | 17 |
| Compile SDK | 36 |
| Target SDK | 35 |
| Minimum SDK | 26 |
| Application ID | `com.maylove.launcher` |
| Version | `1.3.2` (`versionCode` 12) |

Core libraries include AndroidX Core, Activity Compose, Lifecycle, Jetpack Compose UI, Animation, Material 3, and Material Icons Extended. The project also uses JUnit for local unit tests.

Dependency versions are defined in the Gradle build files and `gradle/libs.versions.toml`. The exact resolved transitive dependency graph can vary with dependency resolution; consult the build output when preparing a release.

## Getting started

### Requirements

- Android Studio compatible with the project's Android Gradle Plugin.
- JDK 17.
- Android SDK Platform 36.
- Android device or emulator running Android 8.0 (API 26) or later.

### Clone the repository

```bash
git clone https://github.com/dev-maylove/MayloveLauncher.git
cd MayloveLauncher
```

### Open in Android Studio

1. Open the project directory in Android Studio.
2. Allow Gradle project sync to complete.
3. Ensure Android SDK Platform 36 is installed.
4. Select an Android 8.0+ device or emulator.
5. Run the `app` configuration.
6. Press the device Home button and choose **MaYlove Launcher** as the default Home app.

### Build from the command line

The supplied source archive does not include the Gradle Wrapper scripts or wrapper directory. Use a locally installed Gradle 9.9.4 installation, or generate and verify a wrapper for the project's Gradle version before relying on `./gradlew`.

Run unit tests:

```bash
gradle --no-daemon --stacktrace :app:testDebugUnitTest
```

Build the debug APK:

```bash
gradle --no-daemon --stacktrace :app:assembleDebug
```

Expected APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Continuous integration

The repository includes a GitHub Actions workflow at `.github/workflows/android.yml`.

The workflow:
- Runs on pushes and pull requests targeting `main` or `master`, and supports manual dispatch.
- Uses JDK 17.
- Installs Android SDK Platform 36 and Build Tools 36.0.0.
- Uses Gradle 9.9.4.
- Runs `:app:testDebugUnitTest`.
- Builds the debug APK with `:app:assembleDebug`.
- Uploads the APK as the `maylove-launcher-debug` artifact for 14 days.

Check the Actions tab in the GitHub repository for the latest workflow result and build artifact.

## Project layout

```text
MayloveLauncher/
├── .github/
│   └── workflows/
│       └── android.yml
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/maylove/launcher/
│   │   │   │   ├── apps/
│   │   │   │   ├── backup/
│   │   │   │   ├── launcher/
│   │   │   │   ├── media/
│   │   │   │   ├── notifications/
│   │   │   │   ├── settings/
│   │   │   │   ├── system/
│   │   │   │   ├── ui/
│   │   │   │   ├── usage/
│   │   │   │   ├── widgets/
│   │   │   │   └── MainActivity.kt
│   │   │   ├── res/
│   │   │   └── AndroidManifest.xml
│   │   └── test/
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── gradle/
│   └── libs.versions.toml
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
└── README.md
```

## Testing

Run the local JVM unit-test suite:

```bash
gradle --no-daemon --stacktrace :app:testDebugUnitTest
```

The project contains unit tests covering app-list modeling, backup schema behavior, flower layout, localization, theme specifications, and widget storage.

A successful unit-test run does not replace device testing. Before distributing a release, test the launcher on supported Android versions and verify optional permission flows, default-launcher behavior, widgets, backup/restore, notifications, and Quick Lock on physical devices.

## Known implementation notes

- The supplied archive does not contain Gradle Wrapper scripts or wrapper configuration.
- The GitHub Actions workflow provisions Gradle directly; it does not depend on a checked-in wrapper.
- Custom up/down/left swipe gestures and long-press Settings are not implemented in the supplied project snapshot.
- Weather Forecast opens a forecast in the browser; it does not provide an in-home weather card.
- App folders are not implemented in the supplied project snapshot.
- Quick Lock behavior can vary by device and Android implementation. The device administrator capability is limited to the screen-lock action.
- The project snapshot has JVM unit tests but does not include UI/instrumentation tests.
- A successful compile and runtime verification on a physical device should be completed before release.

These notes describe the supplied source archive and should be updated as implementation changes.

## Open-source acknowledgements and licensing

MaYlove Launcher includes Android and Kotlin ecosystem components, including AndroidX, Jetpack Compose, Kotlin, and `kotlinx.coroutines`.

Third-party dependencies remain subject to the license terms applicable to their exact artifacts and versions. The in-app **Open Source Licenses & Notices** screen provides the project's current attribution information and Apache License 2.0 reference.

The supplied archive does not include a root-level `LICENSE` file or a generated, complete license report for all resolved transitive dependencies. Before publishing or redistributing a release, generate and review a license report for the exact resolved dependency graph, include every required third-party notice, and clearly document the license governing MaYlove Launcher’s own source code and assets.

Third-party licenses do not automatically grant rights to MaYlove Launcher branding, original artwork, design, or proprietary project materials.

## Contributing

Thoughtful contributions and constructive feedback are welcome.

1. Fork the repository.
2. Create a focused feature branch.
3. Keep changes consistent with the existing architecture and visual direction.
4. Run the relevant unit tests and debug build.
5. Test user-facing behavior, including permission and failure paths.
6. Open a pull request describing the change and its validation.

Please avoid introducing unnecessary permissions, analytics, or network dependencies. Changes affecting privacy, permissions, licensing, or user data should include corresponding documentation updates.

## Support and project

**Repository:** [github.com/dev-maylove/MayloveLauncher](https://github.com/dev-maylove/MayloveLauncher)

For support or development inquiries, use the official contact channel published with the project's official distribution. No unverified email address is listed here.

---

<div align="center">

**MaYlove Launcher**

*Beyond the ordinary. Designed to feel different.*

</div>
