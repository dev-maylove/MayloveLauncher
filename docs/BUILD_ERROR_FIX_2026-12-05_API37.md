# Build fix — Android SDK platform package

## Root cause
The GitHub Actions logs show both jobs fail during SDK package installation:
`Failed to find package 'platforms;android-37'`.

The app also declared `compileSdk = 37`, so changing only the workflow would not be sufficient.

## Changes
- Set `compileSdk` to Android API 36.
- Install `platforms;android-36` in both the Unit tests and Build debug APK jobs.
- Keep Build Tools `36.0.0` and Platform Tools installation.
- Keep the existing Gradle, AGP, Kotlin, JDK, and Compose versions unchanged; this failure occurs before Gradle starts.

Android's official SDK platform release notes currently identify Android 16 / API 36 as the stable platform. API 37 is not available in the stable SDK repository used by this workflow.

## Validation
- Static check: no remaining `android-37` or `compileSdk = 37` references in build configuration.
- ZIP integrity checked after packaging.
- GitHub Actions and APK compilation must still be run remotely to confirm the full build.
