# Fix Log — Activity / PictureInPictureProvider

## Error from GitHub Actions
`compileDebugKotlin` failed with:
- `MISSING_DEPENDENCY_SUPERCLASS`
- `Cannot access androidx.core.app.PictureInPictureProvider`
- affected `MainActivity.kt`

## Root cause
The project used `androidx.activity:activity-compose:1.13.0`. Activity 1.13.0 adds a Picture-in-Picture UI-state provider interface to `ComponentActivity`, but the project deliberately pins AndroidX Core to 1.17.0 to remain compatible with `compileSdk 36`. This combination leaves the Activity superclass API expecting a Core type that is not available on the pinned classpath.

## Change
- Downgraded `androidx.activity:activity-compose` from `1.13.0` to `1.12.4` in `app/build.gradle.kts`.
- Updated the version catalog `activityCompose` to `1.12.4`.
- Kept `compileSdk 36`, `targetSdk 35`, AndroidX Core 1.17.0, Lifecycle 2.9.4, and Gradle 9.9.3.

Activity 1.13.0 release notes identify the newly added PiP provider interface; 1.12.4 is the prior stable release line and avoids that new superclass surface.

## Validation
- Checked that both the app dependency and version catalog use 1.12.4.
- Checked the archive structure and ZIP CRC integrity.
- A remote GitHub Actions build has not been run here; rerun CI to confirm compilation and tests.
